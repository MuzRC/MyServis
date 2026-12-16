package com.muzrc.myservis.data.remote

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class GeminiModelInfo(
    val id: String,
    val displayName: String
)

data class ExtractedReceiptData(
    val title: String = "",
    val category: String = "MINYAK_ENJIN",
    val serviceDate: String = "",
    val costRm: Double = 0.0,
    val partsCostRm: Double = 0.0,
    val laborCostRm: Double = 0.0,
    val odometerKm: Int = 0,
    val workshopName: String = "",
    val notes: String = "",
    val nextServiceDate: String = "",
    val nextServiceOdometerKm: Int = 0
)

class GeminiApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testKeyAndFetchModels(apiKey: String): Result<List<GeminiModelInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanKey = apiKey.trim()
                require(cleanKey.isNotEmpty()) { "Sila masukkan API Key Google AI Studio dahulu." }

                val url = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100&key=$cleanKey"
                val request = Request.Builder().url(url).get().build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val errMsg = extractApiError(body) ?: "HTTP ${response.code}"
                        error("API Key gagal disahkan: $errMsg")
                    }

                    val root = JsonParser.parseString(body).asJsonObject
                    val modelsArray = root.getAsJsonArray("models")
                        ?: error("Tiada senarai model ditemui.")

                    val result = mutableListOf<GeminiModelInfo>()
                    for (elem in modelsArray) {
                        val obj = elem.asJsonObject
                        val rawName = obj.get("name")?.asString ?: continue
                        val displayName = obj.get("displayName")?.asString ?: rawName
                        val methods = obj.getAsJsonArray("supportedGenerationMethods")
                            ?.mapNotNull { runCatching { it.asString }.getOrNull() }
                            .orEmpty()

                        if ("generateContent" in methods) {
                            val id = rawName.removePrefix("models/")
                            if (id.contains("gemini", ignoreCase = true)) {
                                result.add(GeminiModelInfo(id = id, displayName = displayName))
                            }
                        }
                    }

                    if (result.isEmpty()) error("Tiada model Gemini yang menyokong imbasan ditemui.")

                    result.sortedWith(
                        compareByDescending<GeminiModelInfo> { it.id.contains("flash", true) }
                            .thenByDescending { it.id }
                    )
                }
            }
        }

    suspend fun extractReceiptFromImage(
        apiKey: String,
        modelId: String,
        imageBytes: ByteArray,
        mimeType: String = "image/jpeg"
    ): Result<ExtractedReceiptData> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            val cleanModel = modelId.trim().removePrefix("models/")
            require(cleanKey.isNotEmpty()) { "API Key Google AI Studio belum ditetapkan di Tetapan." }
            require(cleanModel.isNotEmpty()) { "Sila uji API Key & pilih model Gemini di Tetapan dahulu." }

            val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)

            val prompt = """
                Anda ialah pengekstrak data resit servis kenderaan di Malaysia.
                Analisis gambar resit ini dan pulangkan HANYA objek JSON sah tanpa markdown atau teks tambahan.
                Format JSON wajib:
                {
                  "title": "Tajuk ringkas servis (contoh: Servis Minyak Enjin & Oil Filter)",
                  "category": "Salah satu sahaja: MINYAK_ENJIN, GEARBOX, TIMING_BELT, BATERI, TAYAR, BREK, SERVIS_MAJOR, PEMBAIKAN, LAIN_LAIN",
                  "serviceDate": "Tarikh resit dalam format YYYY-MM-DD (kosong jika tiada)",
                  "costRm": 0.0,
                  "partsCostRm": 0.0,
                  "laborCostRm": 0.0,
                  "odometerKm": 0,
                  "workshopName": "Nama bengkel / pusat servis",
                  "notes": "Senarai ringkas alat ganti / kerja yang dilakukan",
                  "nextServiceDate": "Tarikh servis seterusnya YYYY-MM-DD jika tertera di resit (kosong jika tiada)",
                  "nextServiceOdometerKm": 0
                }
                Peraturan penting:
                - costRm ialah jumlah keseluruhan akhir dibayar dalam RM (nombor).
                - Jika resit memaparkan pecahan alat ganti dan upah/workmanship/labour, masukkan jumlah alat ganti dalam partsCostRm dan jumlah upah dalam laborCostRm. Jika tidak dinyatakan secara berasingan, letak 0.0.
                - odometerKm dan nextServiceOdometerKm ialah integer.
            """.trimIndent()

            val payload = JsonObject().apply {
                add("contents", gson.toJsonTree(listOf(
                    mapOf(
                        "parts" to listOf(
                            mapOf("text" to prompt),
                            mapOf(
                                "inline_data" to mapOf(
                                    "mime_type" to mimeType,
                                    "data" to base64Image
                                )
                            )
                        )
                    )
                )))
                add("generationConfig", gson.toJsonTree(mapOf(
                    "temperature" to 0.1,
                    "responseMimeType" to "application/json"
                )))
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$cleanKey"
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = extractApiError(body) ?: "HTTP ${response.code}"
                    error("Gagal ekstrak resit: $errMsg")
                }

                val root = JsonParser.parseString(body).asJsonObject
                val text = root.getAsJsonArray("candidates")
                    ?.firstOrNull()?.asJsonObject
                    ?.getAsJsonObject("content")
                    ?.getAsJsonArray("parts")
                    ?.firstOrNull()?.asJsonObject
                    ?.get("text")?.asString
                    ?: error("Tiada jawapan daripada model AI.")

                val cleaned = text.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                gson.fromJson(cleaned, ExtractedReceiptData::class.java)
                    ?: error("Format data AI tidak dapat dibaca.")
            }
        }
    }

    private fun extractApiError(body: String): String? {
        return runCatching {
            JsonParser.parseString(body).asJsonObject
                .getAsJsonObject("error")
                ?.get("message")?.asString
        }.getOrNull()
    }
}
