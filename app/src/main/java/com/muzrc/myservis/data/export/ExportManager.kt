package com.muzrc.myservis.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.google.gson.GsonBuilder
import com.muzrc.myservis.data.local.ServiceCategory
import com.muzrc.myservis.data.local.ServiceRecordEntity
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.i18n.AppStrings
import com.muzrc.myservis.ui.i18n.AppStringsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPayload(
    val app: String = "MyServis",
    val version: Int = 2,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val vehicles: List<VehicleEntity> = emptyList(),
    val records: List<ServiceRecordEntity> = emptyList()
)

object ExportManager {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun toBackupJson(vehicles: List<VehicleEntity>, records: List<ServiceRecordEntity>): String {
        return gson.toJson(BackupPayload(vehicles = vehicles, records = records))
    }

    fun fromBackupJson(json: String, context: Context? = null): Result<BackupPayload> = runCatching {
        val s = if (context != null) AppStringsProvider.forContext(context) else AppStrings.en
        val payload = gson.fromJson(json, BackupPayload::class.java)
            ?: error(s.backupInvalidError)
        require(payload.app == "MyServis" || payload.vehicles.isNotEmpty() || payload.records.isNotEmpty()) {
            s.backupWrongAppError
        }
        payload
    }

    suspend fun exportJsonFile(
        context: Context,
        vehicles: List<VehicleEntity>,
        records: List<ServiceRecordEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val file = File(dir, "MyServis_Backup_${System.currentTimeMillis()}.json")
            file.writeText(toBackupJson(vehicles, records), Charsets.UTF_8)
            file
        }
    }

    suspend fun exportCsvFile(
        context: Context,
        vehicles: List<VehicleEntity>,
        records: List<ServiceRecordEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val s = AppStringsProvider.forContext(context)
            val lang = s.language
            val dateFmt = SimpleDateFormat("dd/MM/yyyy", s.dateLocale)
            val vehicleMap = vehicles.associateBy { it.id }
            val sb = StringBuilder("\uFEFF")
            sb.appendLine(s.csvHeader)
            for (r in records) {
                val v = vehicleMap[r.vehicleId]
                val nextDate = r.nextServiceDateMillis?.let { dateFmt.format(Date(it)) } ?: ""
                val nextOdo = r.nextServiceOdometerKm?.toString() ?: ""
                sb.appendLine(
                    listOf(
                        v?.name ?: "-",
                        v?.plateNumber ?: "-",
                        dateFmt.format(Date(r.serviceDateMillis)),
                        r.title,
                        ServiceCategory.fromNameOrLabel(r.category).localizedLabel(lang),
                        r.odometerKm.toString(),
                        String.format(Locale.US, "%.2f", r.costRm),
                        String.format(Locale.US, "%.2f", r.partsCostRm),
                        String.format(Locale.US, "%.2f", r.laborCostRm),
                        r.workshopName,
                        nextDate,
                        nextOdo,
                        r.notes.replace("\n", " ")
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val prefix = if (s.isMs) "MyServis_Rekod" else "MyServis_Records"
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.csv")
            file.writeText(sb.toString(), Charsets.UTF_8)
            file
        }
    }

    suspend fun exportVehiclePdfReport(
        context: Context,
        vehicle: VehicleEntity,
        records: List<ServiceRecordEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val s = AppStringsProvider.forContext(context)
            val lang = s.language
            val dateFmt = SimpleDateFormat("dd/MM/yyyy", s.dateLocale)

            val pdf = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 36f

            val titlePaint = Paint().apply {
                color = Color.parseColor("#0E4D92")
                textSize = 18f
                isFakeBoldText = true
            }
            val subPaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 11f
            }
            val headerPaint = Paint().apply {
                color = Color.WHITE
                textSize = 10f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.BLACK
                textSize = 9.5f
            }
            val bgHeaderPaint = Paint().apply {
                color = Color.parseColor("#0E4D92")
            }
            val linePaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            val sorted = records.sortedByDescending { it.serviceDateMillis }
            val totalCost = sorted.sumOf { it.costRm }
            val totalParts = sorted.sumOf { it.partsCostRm }
            val totalLabor = sorted.sumOf { it.laborCostRm }
            val minOdo = sorted.minOfOrNull { it.odometerKm } ?: vehicle.currentOdometer
            val maxOdo = maxOf(vehicle.currentOdometer, sorted.maxOfOrNull { it.odometerKm } ?: 0)
            val dist = (maxOdo - minOdo).coerceAtLeast(0)
            val costPerKm = if (dist > 0) totalCost / dist else 0.0

            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas
            var y = 46f

            fun drawHeader() {
                canvas.drawText(s.pdfReportTitle, margin, y, titlePaint)
                y += 18f
                canvas.drawText(
                    s.pdfVehicleMeta(
                        vehicle.name,
                        vehicle.plateNumber,
                        s.vehicleTypeLabel(vehicle.vehicleType),
                        vehicle.currentOdometer
                    ),
                    margin, y, subPaint
                )
                val regAgeInfo = vehicle.computeAgeInfo()
                if (vehicle.registrationDateMillis != null && regAgeInfo != null) {
                    y += 14f
                    canvas.drawText(
                        s.pdfRegistrationMeta(
                            dateFmt.format(Date(vehicle.registrationDateMillis)),
                            s.vehicleAgeText(regAgeInfo.years, regAgeInfo.months),
                            s.vehicleAgeCategoryLabel(regAgeInfo.category)
                        ),
                        margin, y, subPaint
                    )
                }
                y += 15f
                canvas.drawText(
                    s.pdfSummaryMeta(sorted.size, totalCost, costPerKm, dateFmt.format(Date())),
                    margin, y, subPaint
                )
                if (totalParts > 0.0 || totalLabor > 0.0) {
                    y += 14f
                    canvas.drawText(
                        s.pdfPartsLaborSummary(totalParts, totalLabor),
                        margin, y, subPaint
                    )
                }
                y += 16f
                canvas.drawRect(margin, y, pageWidth - margin, y + 20f, bgHeaderPaint)
                canvas.drawText(s.pdfColDate, margin + 4f, y + 14f, headerPaint)
                canvas.drawText(s.pdfColServiceWorkshop, margin + 70f, y + 14f, headerPaint)
                canvas.drawText(s.pdfColCategory, margin + 275f, y + 14f, headerPaint)
                canvas.drawText(s.pdfColOdometer, margin + 370f, y + 14f, headerPaint)
                canvas.drawText(s.pdfColCost, margin + 450f, y + 14f, headerPaint)
                y += 30f
            }

            drawHeader()

            for (r in sorted) {
                if (y > pageHeight - 60f) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 46f
                    drawHeader()
                }
                canvas.drawText(dateFmt.format(Date(r.serviceDateMillis)), margin + 4f, y, bodyPaint)
                canvas.drawText(r.title.take(36), margin + 70f, y, bodyPaint)
                canvas.drawText(
                    ServiceCategory.fromNameOrLabel(r.category).localizedLabel(lang).take(15),
                    margin + 275f, y, bodyPaint
                )
                canvas.drawText("${r.odometerKm} km", margin + 370f, y, bodyPaint)
                canvas.drawText(String.format(Locale.US, "%.2f", r.costRm), margin + 450f, y, bodyPaint)
                y += 12f
                val costSplit = if (r.partsCostRm > 0.0 || r.laborCostRm > 0.0) {
                    String.format(
                        Locale.US,
                        "%s: RM %.2f | %s: RM %.2f",
                        s.pdfPartsShort, r.partsCostRm, s.pdfLaborShort, r.laborCostRm
                    )
                } else null
                val detail = listOfNotNull(
                    costSplit,
                    r.workshopName.takeIf { it.isNotBlank() }?.let { "${s.pdfWorkshopPrefix}: $it" },
                    r.notes.takeIf { it.isNotBlank() }?.replace("\n", " ")?.take(70)
                ).joinToString(" | ")
                if (detail.isNotBlank()) {
                    canvas.drawText(detail.take(88), margin + 70f, y, subPaint)
                    y += 12f
                }
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 12f
            }

            pdf.finishPage(page)
            val safePlate = vehicle.plateNumber.replace(Regex("[^A-Za-z0-9]"), "_")
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val prefix = if (s.isMs) "Laporan_MyServis" else "MyServis_Report"
            val file = File(dir, "${prefix}_${safePlate}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()
            file
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
