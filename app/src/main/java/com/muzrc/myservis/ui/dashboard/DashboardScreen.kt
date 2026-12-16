package com.muzrc.myservis.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.muzrc.myservis.data.local.ServiceCategory
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.MonthlySpend
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.theme.BrandBlue
import com.muzrc.myservis.ui.theme.BrandTeal
import com.muzrc.myservis.ui.theme.DangerRed
import com.muzrc.myservis.ui.theme.OkGreen
import com.muzrc.myservis.ui.theme.WarnAmber
import java.util.Calendar

@Composable
fun DashboardScreen(
    vm: MainViewModel,
    onAddRecordForVehicle: (Long) -> Unit,
    onAddVehicle: () -> Unit,
    onEditVehicleBasic: (VehicleEntity) -> Unit,
    onEditVehicleServiceInfo: (VehicleEntity) -> Unit
) {
    val context = LocalContext.current
    val vehicles by vm.vehicles.collectAsState()
    val allRecords by vm.allRecords.collectAsState()
    val selectedId by vm.selectedVehicleId.collectAsState()

    val activeVehicle: VehicleEntity? = remember(vehicles, selectedId) {
        vehicles.firstOrNull { it.id == selectedId } ?: vehicles.firstOrNull()
    }

    var showOdoDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (activeVehicle == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        "Belum Ada Kenderaan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Masukkan nama model, nombor plat dan kategori kenderaan pertama anda untuk mula merekod servis.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onAddVehicle, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Tambah Kenderaan")
                    }
                }
            }
        }
        return
    }

    val vehicleRecords = remember(allRecords, activeVehicle.id) {
        allRecords.filter { it.vehicleId == activeVehicle.id }
    }

    val nextReminderRecord = remember(vehicleRecords) {
        vehicleRecords
            .filter { !it.reminderCompleted && (it.nextServiceDateMillis != null || it.nextServiceOdometerKm != null) }
            .minByOrNull { it.nextServiceDateMillis ?: Long.MAX_VALUE }
    }

    val thisYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val yearCost = remember(vehicleRecords) {
        vehicleRecords.filter {
            Calendar.getInstance().apply { timeInMillis = it.serviceDateMillis }.get(Calendar.YEAR) == thisYear
        }.sumOf { it.costRm }
    }
    val totalCost = remember(vehicleRecords) { vehicleRecords.sumOf { it.costRm } }

    val costPerKm = remember(vehicleRecords, activeVehicle.currentOdometer) {
        if (vehicleRecords.isEmpty()) 0.0
        else {
            val minOdo = vehicleRecords.minOf { it.odometerKm }
            val maxOdo = maxOf(activeVehicle.currentOdometer, vehicleRecords.maxOf { it.odometerKm })
            val dist = (maxOdo - minOdo).coerceAtLeast(0)
            if (dist > 0) totalCost / dist else 0.0
        }
    }

    val healthList = remember(activeVehicle, vehicleRecords) {
        vm.computeComponentHealth(activeVehicle, vehicleRecords)
    }

    val monthlySpend = remember(vehicleRecords) {
        vm.computeLast6MonthsSpend(vehicleRecords)
    }

    val categoryBreakdown = remember(vehicleRecords) {
        vehicleRecords.groupBy { ServiceCategory.fromNameOrLabel(it.category) }
            .mapValues { (_, list) -> list.sumOf { it.costRm } }
            .entries.sortedByDescending { it.value }
            .take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KAD MUKA UTAMA (Hero Card)
        val daysLeft = nextReminderRecord?.nextServiceDateMillis?.let { FormatUtils.daysUntil(it) }
        val kmLeft = nextReminderRecord?.nextServiceOdometerKm?.let { it - activeVehicle.currentOdometer }
        val isOverdue = (daysLeft != null && daysLeft < 0) || (kmLeft != null && kmLeft <= 0)
        val isDueSoon = !isOverdue && ((daysLeft != null && daysLeft <= 14) || (kmLeft != null && kmLeft <= 500))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            if (isOverdue) Color(0xFF991B1B) else BrandBlue,
                            if (isOverdue) DangerRed else BrandTeal
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activeVehicle.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "${activeVehicle.plateNumber} • ${activeVehicle.vehicleType}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        onClick = { showOdoDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                FormatUtils.formatKm(activeVehicle.currentOdometer),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Odo", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                // Status Servis Seterusnya
                Surface(
                    color = Color.Black.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val badgeLabel = when {
                            nextReminderRecord == null -> "Tiada jadual servis aktif"
                            isOverdue -> "AMARAN: SERVIS MELEBIHI JANGKAMASA!"
                            isDueSoon -> "HAMPIR TIBA: Servis dalam masa terdekat"
                            else -> "Servis Seterusnya Dijadualkan"
                        }
                        Text(
                            badgeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOverdue || isDueSoon) Color(0xFFFDE68A) else Color.White
                        )
                        if (nextReminderRecord != null) {
                            val datePart = nextReminderRecord.nextServiceDateMillis?.let {
                                "${FormatUtils.formatDate(it)} (${if (daysLeft!! < 0) "lewat ${-daysLeft} hari" else "$daysLeft hari lagi"})"
                            } ?: "-"
                            val kmPart = nextReminderRecord.nextServiceOdometerKm?.let {
                                "${FormatUtils.formatKm(it)} (${if (kmLeft!! <= 0) "melebihi ${-kmLeft} km" else "baki $kmLeft km"})"
                            } ?: "-"
                            Text("Tarikh: $datePart", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text("Sasaran Odo: $kmPart", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                    }
                }

                // Peringatan Roadtax & Insurans jika hampir tamat
                val docAlerts = buildList {
                    activeVehicle.roadtaxExpiryMillis?.let { exp ->
                        val d = FormatUtils.daysUntil(exp)
                        if (d <= 30) add("Roadtax: ${if (d < 0) "TAMAT ${-d} hari lepas" else "$d hari lagi (${FormatUtils.formatShortDate(exp)})"}")
                    }
                    activeVehicle.insuranceExpiryMillis?.let { exp ->
                        val d = FormatUtils.daysUntil(exp)
                        if (d <= 30) add("Insurans: ${if (d < 0) "TAMAT ${-d} hari lepas" else "$d hari lagi (${FormatUtils.formatShortDate(exp)})"}")
                    }
                }
                if (docAlerts.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(16.dp))
                        Text(
                            docAlerts.joinToString(" | "),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFEF08A)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAddRecordForVehicle(activeVehicle.id) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Tambah Servis")
                    }
                    OutlinedButton(
                        onClick = { onEditVehicleServiceInfo(activeVehicle) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Info & Dokumen", color = Color.White)
                    }
                }
            }
        }

        // INFO SERVIS & DOKUMEN KENDERAAN
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Info Servis & Dokumen",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onEditVehicleServiceInfo(activeVehicle) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Kemaskini")
                    }
                }

                InfoDetailRow(
                    label = "Odometer Semasa",
                    value = FormatUtils.formatKm(activeVehicle.currentOdometer)
                )
                InfoDetailRow(
                    label = "Selang Servis Lalai",
                    value = "${activeVehicle.defaultIntervalMonths} bulan / ${FormatUtils.formatKm(activeVehicle.defaultIntervalKm)}"
                )
                InfoDetailRow(
                    label = "Tamat Roadtax",
                    value = formatExpiryLabel(activeVehicle.roadtaxExpiryMillis),
                    valueColor = expiryStatusColor(activeVehicle.roadtaxExpiryMillis)
                )
                InfoDetailRow(
                    label = "Tamat Insurans",
                    value = formatExpiryLabel(activeVehicle.insuranceExpiryMillis),
                    valueColor = expiryStatusColor(activeVehicle.insuranceExpiryMillis)
                )
            }
        }

        // RINGKASAN KOS & RM/KM
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard("Kos $thisYear", FormatUtils.formatRm(yearCost), Modifier.weight(1f))
            StatCard("Jumlah Semua", FormatUtils.formatRm(totalCost), Modifier.weight(1f))
            StatCard("Kos / km", String.format("RM %.2f", costPerKm), Modifier.weight(1f))
        }

        // GRAF PERBELANJAAN 6 BULAN
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Perbelanjaan 6 Bulan Terkini", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                MonthlyBarChart(data = monthlySpend)
            }
        }

        // PENJEJAK JANGKA HAYAT KOMPONEN (Health Bar)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Jangka Hayat Komponen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                healthList.forEach { item ->
                    val barColor = when {
                        item.lastDateMillis == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        item.healthFraction <= 0.2f -> DangerRed
                        item.healthFraction <= 0.45f -> WarnAmber
                        else -> OkGreen
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.category.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                item.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.lastDateMillis != null && item.healthFraction <= 0.2f) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (item.lastDateMillis == null) 0f else item.healthFraction },
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
        }

        // PECAHAN KOS MENGIKUT KATEGORI
        if (categoryBreakdown.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pecahan Kos Mengikut Kategori", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    categoryBreakdown.forEach { (cat, amount) ->
                        val ratio = if (totalCost > 0) (amount / totalCost).toFloat().coerceIn(0f, 1f) else 0f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.label, style = MaterialTheme.typography.bodyMedium)
                            Text(FormatUtils.formatRm(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // URUS KENDERAAN & EKSPORT PDF
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Urus Kenderaan & Laporan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Jumlah Rekod Servis: ${vehicleRecords.size} rekod (${FormatUtils.formatRm(totalCost)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        vm.exportVehiclePdf(activeVehicle) { pdfFile ->
                            FormatUtils.shareFile(
                                context,
                                pdfFile,
                                "application/pdf",
                                "Kongsi Laporan Servis PDF (${activeVehicle.plateNumber})"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Eksport Laporan Sejarah Servis (PDF)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onEditVehicleBasic(activeVehicle) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Edit Info Asas")
                    }
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("Padam", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    if (showOdoDialog) {
        var odoInput by remember(activeVehicle.id, activeVehicle.currentOdometer) {
            mutableStateOf(activeVehicle.currentOdometer.toString())
        }
        AlertDialog(
            onDismissRequest = { showOdoDialog = false },
            title = { Text("Kemas Kini Odometer") },
            text = {
                OutlinedTextField(
                    value = odoInput,
                    onValueChange = { odoInput = it.filter(Char::isDigit) },
                    label = { Text("Bacaan Odometer Semasa (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = odoInput.toIntOrNull()
                    if (value != null && value >= 0) {
                        vm.updateVehicleOdometer(activeVehicle.id, value)
                        showOdoDialog = false
                    }
                }) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOdoDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Padam Kenderaan?") },
            text = { Text("Semua rekod servis untuk '${activeVehicle.name} (${activeVehicle.plateNumber})' juga akan dipadam secara kekal.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteVehicle(activeVehicle)
                    showDeleteDialog = false
                }) {
                    Text("Padam", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun InfoDetailRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

private fun formatExpiryLabel(millis: Long?): String {
    if (millis == null) return "Belum ditetapkan"
    val d = FormatUtils.daysUntil(millis)
    val dateStr = FormatUtils.formatDate(millis)
    return when {
        d < 0 -> "$dateStr (Tamat ${-d} hari lepas)"
        d <= 30 -> "$dateStr ($d hari lagi)"
        else -> dateStr
    }
}

@Composable
private fun expiryStatusColor(millis: Long?): Color {
    if (millis == null) return MaterialTheme.colorScheme.onSurfaceVariant
    val d = FormatUtils.daysUntil(millis)
    return when {
        d < 0 -> DangerRed
        d <= 30 -> WarnAmber
        else -> MaterialTheme.colorScheme.onSurface
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MonthlyBarChart(data: List<MonthlySpend>) {
    val maxVal = (data.maxOfOrNull { it.totalRm } ?: 0.0).coerceAtLeast(10.0)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val count = data.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = slotWidth * 0.48f
            data.forEachIndexed { idx, item ->
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val h = ((item.totalRm / maxVal) * size.height).toFloat().coerceIn(0f, size.height)
                if (h > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            data.forEach { item ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (item.totalRm > 0) "${item.totalRm.toInt()}" else "0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(item.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
