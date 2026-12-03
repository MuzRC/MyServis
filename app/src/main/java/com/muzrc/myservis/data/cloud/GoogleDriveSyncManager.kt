package com.muzrc.myservis.data.cloud

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.gson.JsonParser
import com.muzrc.myservis.data.export.BackupPayload
import com.muzrc.myservis.data.export.ExportManager
import com.muzrc.myservis.data.local.ServiceRecordEntity
import com.muzrc.myservis.data.local.VehicleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GoogleDriveSyncManager(private val context: Context) {
    private val appDataScope = Scope("[https://www.googleapis.com/auth/drive.appdata](https://www.googleapis.com/auth/drive.appdata)")
    private val oauthScopeString = "oauth2:[https://www.googleapis.com/auth/drive.appdata](https://www.googleapis.com/auth/drive.appdata)"
    private val backupFileName = "myservis_backup.json"

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    fun getSignInIntent(): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(appDataScope)
            .build()
        return GoogleSignIn.getClient(context, gso).signInIntent
    }

    fun getSignedInAccount(): GoogleSignInAccount? {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return null
        return if (GoogleSignIn.hasPermissions(account, appDataScope)) account else null
    }

    fun signOut(onDone: () -> Unit) {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(appDataScope)
            .build()
        GoogleSignIn.getClient(context, gso).signOut().addOnCompleteListener { onDone() }
    }

    suspend fun uploadBackup(
        vehicles: List<VehicleEntity>,
        records: List<ServiceRecordEntity>
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val token = fetchAccessToken()
            val json = ExportManager.toBackupJson(vehicles, records)
            val existingId = findBackupFileId(token)

            if (existingId != null) {
                val req = Request.Builder()
                    .url("[https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media](https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media)")
                    .header("Authorization", "Bearer $token")
                    .patch(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Gagal kemas kini Drive: HTTP ${resp.code}")
                }
            } else {
                val boundary = "myservis_boundary_${System.currentTimeMillis()}"
                val metadata = """{"name":"$backupFileName","parents":["appDataFolder"]}"""
                val multipartBody = buildString {
                    append("--$boundary\r\n")
                    append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                    append(metadata)
                    append("\r\n--$boundary\r\n")
                    append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                    append(json)
                    append("\r\n--$boundary--")
                }
                val req = Request.Builder()
                    .url("[https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart](https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart)")
                    .header("Authorization", "Bearer $token")
                    .post(multipartBody.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Gagal muat naik ke Drive: HTTP ${resp.code}")
                }
            }
            System.currentTimeMillis()
        }
    }

    suspend fun downloadBackup(): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val token = fetchAccessToken()
            val fileId = findBackupFileId(token)
                ?: error("Tiada fail backup MyServis ditemui di Google Drive.")

            val req = Request.Builder()
                .url("[https://www.googleapis.com/drive/v3/files/$fileId?alt=media](https://www.googleapis.com/drive/v3/files/$fileId?alt=media)")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("Gagal muat turun backup: HTTP ${resp.code}")
                ExportManager.fromBackupJson(body).getOrThrow()
            }
        }
    }

    private fun fetchAccessToken(): String {
        val account = getSignedInAccount()?.account
            ?: error("Sila log masuk akaun Google dahulu.")
        return GoogleAuthUtil.getToken(context, account, oauthScopeString)
    }

    private fun findBackupFileId(token: String): String? {
        val url = "[https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D'$backupFileName'%20and%20trashed%3Dfalse&fields=files(id,name,modifiedTime](https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D'$backupFileName'%20and%20trashed%3Dfalse&fields=files(id,name,modifiedTime))"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Gagal semak Drive: HTTP ${resp.code}")
            val files = JsonParser.parseString(body).asJsonObject.getAsJsonArray("files")
            return files?.firstOrNull()?.asJsonObject?.get("id")?.asString
        }
    }
}
