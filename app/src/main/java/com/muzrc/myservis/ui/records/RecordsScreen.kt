package com.muzrc.myservis.ui.records

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.muzrc.myservis.BuildConfig
import com.muzrc.myservis.data.local.ServiceCategory
import com.muzrc.myservis.data.local.ServiceRecordEntity
import com.muzrc.myservis.data.local.ServiceTemplates
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.DatePickerField
import com.muzrc.myservis.ui.components.FormatUtils
import java.io.File
import java.util.Calendar

private fun intervalMonthsFor(category: ServiceCategory, vehicle: VehicleEntity): Int {
    return if (category == ServiceCategory.MINYAK_ENJIN) {
        vehicle.defaultIntervalMonths
    } else {
        category.defaultMonthInterval
    }
}

private fun intervalKmFor(category: ServiceCategory, vehicle: VehicleEntity): Int {
    return if (category == ServiceCategory.MINYAK_ENJIN) {
        vehicle.defaultIntervalKm
    } else {
        category.defaultKmInterval
    }
}

private fun computeNextDateMillis(
    baseDateMillis: Long,
    category: ServiceCategory,
    vehicle: VehicleEntity
): Long? {
    val months = intervalMonthsFor(category, vehicle)
    return if (months > 0) FormatUtils.addMonths(baseDateMillis, months) else null
}

private fun computeNextOdometerText(
    odometerKm: Int?,
    category: ServiceCategory,
    vehicle: VehicleEntity
): String {
    val kmInterval = intervalKmFor(category, vehicle)
    if (kmInterval <= 0 || odometerKm == null || odometerKm <= 0) return ""
    return (odometerKm + kmInterval).toString()
}

@Composable
fun RecordsScreen(
    vm: MainViewModel,
    onAddVehicle: () -> Unit,
    onOpenNewRecord: (Long?) -> Unit,
    onEditRecord: (ServiceRecordEntity) -> Unit
) {
    val vehicles by vm.vehicles.collectAsState()
    val records by vm.allRecords.collectAsState()
    val selectedVehicleId by vm.selectedVehicleId.collectAsState()

    val activeVehicle = remember(vehicles, selectedVehicleId) {
        vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.firstOrNull()
    }

    var searchQuery by remember { mutableStateOf("") }
    var filterYear by remember { mutableStateOf<Int?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<ServiceRecordEntity?>(null) }

    LaunchedEffect(activeVehicle?.id) {
        filterYear = null
    }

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
                        "Tambah kenderaan dahulu untuk mula menyimpan rekod servis dan gambar resit.",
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

    val vehicleRecords = remember(records, activeVehicle.id) {
        records.filter { it.vehicleId == activeVehicle.id }
    }

    val availableYears = remember(vehicleRecords) {
        vehicleRecords.map {
            Calendar.getInstance().apply { timeInMillis = it.serviceDateMillis }.get(Calendar.YEAR)
        }.distinct().sortedDescending()
    }

    val filtered = remember(vehicleRecords, searchQuery, filterYear) {
        vehicleRecords.filter { r ->
            val matchYear = filterYear == null || Calendar.getInstance()
                .apply { timeInMillis = r.serviceDateMillis }.get(Calendar.YEAR) == filterYear
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                r.title.contains(q, true) ||
                r.workshopName.contains(q, true) ||
                r.notes.contains(q, true) ||
                ServiceCategory.fromNameOrLabel(r.category).label.contains(q, true)
            matchYear && matchQuery
        }
    }

    val filteredTotal = remember(filtered) { filtered.sumOf { it.costRm } }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { onOpenNewRecord(activeVehicle.id) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Rekod")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari bengkel, alat ganti, bateri, kategori...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kosongkan")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Tapisan tahun untuk kenderaan aktif
            if (availableYears.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterYear == null,
                        onClick = { filterYear = null },
                        label = { Text("Semua Tahun") }
                    )
                    availableYears.forEach { yr ->
                        FilterChip(
                            selected = filterYear == yr,
                            onClick = { filterYear = if (filterYear == yr) null else yr },
                            label = { Text("$yr") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${activeVehicle.name} • ${filtered.size} rekod",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Jumlah: ${FormatUtils.formatRm(filteredTotal)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Tiada rekod servis untuk ${activeVehicle.name}. Tekan + untuk mula atau masukkan rekod lampau.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { record ->
                        RecordItemCard(
                            record = record,
                            vehicleLabel = "${activeVehicle.name} (${activeVehicle.plateNumber})",
                            onEdit = { onEditRecord(record) },
                            onDelete = { deleteCandidate = record },
                            onViewReceipt = { record.receiptImagePath?.let { previewImagePath = it } }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Padam Rekod Servis?") },
            text = { Text("Rekod '${deleteCandidate?.title}' akan dipadam secara kekal.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate?.let { vm.deleteServiceRecord(it) }
                    deleteCandidate = null
                }) { Text("Padam", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }

    if (previewImagePath != null) {
        Dialog(
            onDismissRequest = { previewImagePath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gambar Resit Disimpan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { previewImagePath = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                        }
                    }
                    AsyncImage(
                        model = File(previewImagePath!!),
                        contentDescription = "Resit",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(480.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordItemCard(
    record: ServiceRecordEntity,
    vehicleLabel: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewReceipt: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "$vehicleLabel • ${FormatUtils.formatDate(record.serviceDateMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    FormatUtils.formatRm(record.costRm),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        ServiceCategory.fromNameOrLabel(record.category).label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (record.odometerKm > 0) {
                    Text(FormatUtils.formatKm(record.odometerKm), style = MaterialTheme.typography.labelMedium)
                }
                if (record.workshopName.isNotBlank()) {
                    Text("• ${record.workshopName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (record.notes.isNotBlank()) {
                Text(record.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (record.nextServiceDateMillis != null || record.nextServiceOdometerKm != null) {
                val nextInfo = buildList {
                    record.nextServiceDateMillis?.let { add(FormatUtils.formatShortDate(it)) }
                    record.nextServiceOdometerKm?.let { add(FormatUtils.formatKm(it)) }
                }.joinToString(" / ")
                Text(
                    "Servis seterusnya: $nextInfo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!record.receiptImagePath.isNullOrBlank() && File(record.receiptImagePath).exists()) {
                    TextButton(onClick = onViewReceipt) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Lihat Resit")
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Padam", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceRecordFormDialog(
    vm: MainViewModel,
    vehicles: List<VehicleEntity>,
    editingRecord: ServiceRecordEntity?,
    initialVehicleId: Long?,
    notificationBanner: String? = null,
    clearNotifId: Int? = null,
    completedSourceRecordId: Long? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isScanningAi by vm.isScanningAi.collectAsState()

    val defaultVehicle = remember(vehicles, editingRecord, initialVehicleId) {
        vehicles.firstOrNull { it.id == (editingRecord?.vehicleId ?: initialVehicleId) } ?: vehicles.first()
    }

    val initialCategory = remember(editingRecord?.id) {
        ServiceCategory.fromNameOrLabel(editingRecord?.category)
    }

    val initialOdoValue = remember(editingRecord?.id, defaultVehicle.id) {
        (editingRecord?.odometerKm ?: defaultVehicle.currentOdometer).takeIf { it > 0 }
    }

    var selectedVehicle by remember(defaultVehicle.id) { mutableStateOf(defaultVehicle) }
    var vehicleMenuExpanded by remember { mutableStateOf(false) }

    var title by remember(editingRecord?.id) { mutableStateOf(editingRecord?.title ?: "") }
    var category by remember(editingRecord?.id) { mutableStateOf(initialCategory) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    var serviceDateMillis by remember(editingRecord?.id) {
        mutableStateOf(editingRecord?.serviceDateMillis ?: System.currentTimeMillis())
    }
    var odometerText by remember(editingRecord?.id, defaultVehicle.id) {
        mutableStateOf(initialOdoValue?.toString() ?: "")
    }
    var costText by remember(editingRecord?.id) {
        mutableStateOf(editingRecord?.costRm?.takeIf { it > 0 }?.toString() ?: "")
    }
    var workshop by remember(editingRecord?.id) { mutableStateOf(editingRecord?.workshopName ?: "") }
    var notes by remember(editingRecord?.id) { mutableStateOf(editingRecord?.notes ?: "") }
    var receiptPath by remember(editingRecord?.id) { mutableStateOf(editingRecord?.receiptImagePath) }

    var scheduleNextReminder by remember(editingRecord?.id, defaultVehicle.id) {
        mutableStateOf(
            if (editingRecord != null) {
                editingRecord.nextServiceDateMillis != null || editingRecord.nextServiceOdometerKm != null
            } else {
                intervalMonthsFor(initialCategory, defaultVehicle) > 0 ||
                    intervalKmFor(initialCategory, defaultVehicle) > 0
            }
        )
    }

    var nextDateMillis by remember(editingRecord?.id, defaultVehicle.id) {
        mutableStateOf<Long?>(
            if (editingRecord != null) {
                editingRecord.nextServiceDateMillis
            } else {
                computeNextDateMillis(serviceDateMillis, initialCategory, defaultVehicle)
            }
        )
    }

    var nextOdoText by remember(editingRecord?.id, defaultVehicle.id) {
        mutableStateOf(
            if (editingRecord != null) {
                editingRecord.nextServiceOdometerKm?.takeIf { it > 0 }?.toString() ?: ""
            } else {
                computeNextOdometerText(initialOdoValue, initialCategory, defaultVehicle)
            }
        )
    }

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun applyCategorySchedule(newCat: ServiceCategory, vehicle: VehicleEntity) {
        val months = intervalMonthsFor(newCat, vehicle)
        val kmInt = intervalKmFor(newCat, vehicle)
        val hasDefaultSchedule = months > 0 || kmInt > 0
        scheduleNextReminder = hasDefaultSchedule
        nextDateMillis = if (hasDefaultSchedule) computeNextDateMillis(serviceDateMillis, newCat, vehicle) else null
        nextOdoText = if (hasDefaultSchedule) {
            computeNextOdometerText(odometerText.toIntOrNull(), newCat, vehicle)
        } else {
            ""
        }
    }

    fun handlePickedUri(uri: Uri, useAi: Boolean) {
        if (useAi) {
            vm.scanReceiptAndSaveImage(
                uri = uri,
                onImageSaved = { receiptPath = it },
                onExtracted = { data ->
                    if (data.title.isNotBlank()) title = data.title
                    val extractedCat = ServiceCategory.fromNameOrLabel(data.category)
                    category = extractedCat
                    FormatUtils.parseIsoDate(data.serviceDate)?.let { parsed ->
                        serviceDateMillis = parsed
                    }
                    if (data.costRm > 0) costText = String.format("%.2f", data.costRm)
                    if (data.odometerKm > 0) odometerText = data.odometerKm.toString()
                    if (data.workshopName.isNotBlank()) workshop = data.workshopName
                    if (data.notes.isNotBlank()) notes = data.notes

                    val extractedNextDate = FormatUtils.parseIsoDate(data.nextServiceDate)
                    nextDateMillis = extractedNextDate
                        ?: computeNextDateMillis(serviceDateMillis, extractedCat, selectedVehicle)
                    nextOdoText = when {
                        data.nextServiceOdometerKm > 0 -> data.nextServiceOdometerKm.toString()
                        else -> computeNextOdometerText(odometerText.toIntOrNull(), extractedCat, selectedVehicle)
                    }
                    scheduleNextReminder = nextDateMillis != null || nextOdoText.isNotBlank()
                }
            )
        } else {
            vm.saveReceiptOnly(uri) { receiptPath = it }
        }
    }

    val galleryAiLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) handlePickedUri(uri, true)
    }
    val cameraAiLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = tempCameraUri
        if (ok && uri != null) handlePickedUri(uri, true)
    }

    val categoryUsesMileage = intervalKmFor(category, selectedVehicle) > 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .clip(RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editingRecord == null) "Rekod Servis Baharu" else "Edit Rekod Servis",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                if (!notificationBanner.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            notificationBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Butang Imbas Resit AI
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Pengekstrak Resit AI (Google AI Studio)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        if (isScanningAi) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Menganalisis gambar resit...", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                        val f = File(dir, "cam_${System.currentTimeMillis()}.jpg")
                                        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", f)
                                        tempCameraUri = uri
                                        cameraAiLauncher.launch(uri)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Kamera AI")
                                }
                                OutlinedButton(
                                    onClick = { galleryAiLauncher.launch("image/*") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Galeri AI")
                                }
                            }
                        }
                        if (!receiptPath.isNullOrBlank()) {
                            Text("Gambar resit mampat dilampirkan.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Templat Servis Pantas
                Text("Templat Pantas:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ServiceTemplates.list.forEach { tpl ->
                        AssistChip(
                            onClick = {
                                title = tpl.defaultTitle
                                category = tpl.category
                                if (notes.isBlank()) notes = tpl.defaultNotes
                                applyCategorySchedule(tpl.category, selectedVehicle)
                            },
                            label = { Text(tpl.name) }
                        )
                    }
                }

                // Pilih Kenderaan
                ExposedDropdownMenuBox(
                    expanded = vehicleMenuExpanded,
                    onExpandedChange = { vehicleMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${selectedVehicle.name} (${selectedVehicle.plateNumber})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kenderaan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = vehicleMenuExpanded,
                        onDismissRequest = { vehicleMenuExpanded = false }
                    ) {
                        vehicles.forEach { v ->
                            DropdownMenuItem(
                                text = { Text("${v.name} (${v.plateNumber})") },
                                onClick = {
                                    selectedVehicle = v
                                    vehicleMenuExpanded = false
                                    if (editingRecord == null) {
                                        odometerText = v.currentOdometer.takeIf { it > 0 }?.toString() ?: ""
                                        if (scheduleNextReminder) {
                                            nextDateMillis = computeNextDateMillis(serviceDateMillis, category, v)
                                            nextOdoText = computeNextOdometerText(odometerText.toIntOrNull(), category, v)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tajuk Servis *") },
                    placeholder = { Text("Contoh: Servis Minyak Enjin 10,000 km") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Kategori
                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        ServiceCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.label) },
                                onClick = {
                                    category = cat
                                    categoryMenuExpanded = false
                                    applyCategorySchedule(cat, selectedVehicle)
                                }
                            )
                        }
                    }
                }

                // Tarikh Servis (sokong rekod lampau / backdated)
                DatePickerField(
                    label = "Tarikh Servis (Boleh pilih tarikh lalu)",
                    selectedMillis = serviceDateMillis,
                    onDateSelected = { picked ->
                        if (picked != null) {
                            serviceDateMillis = picked
                            if (scheduleNextReminder) {
                                computeNextDateMillis(picked, category, selectedVehicle)?.let {
                                    nextDateMillis = it
                                }
                            }
                        }
                    }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Kos (RM) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = odometerText,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit)
                            odometerText = clean
                            if (scheduleNextReminder) {
                                nextOdoText = computeNextOdometerText(clean.toIntOrNull(), category, selectedVehicle)
                            }
                        },
                        label = { Text("Odometer (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = workshop,
                    onValueChange = { workshop = it },
                    label = { Text("Nama Bengkel / Pusat Servis") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Nota / Senarai Alat Ganti") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Suis Jadual Peringatan Seterusnya
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Jadualkan Peringatan Seterusnya",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Notifikasi 2 minggu sebelum tarikh / mileage",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = scheduleNextReminder,
                            onCheckedChange = { enabled ->
                                scheduleNextReminder = enabled
                                if (enabled) {
                                    if (nextDateMillis == null) {
                                        nextDateMillis = computeNextDateMillis(serviceDateMillis, category, selectedVehicle)
                                    }
                                    if (nextOdoText.isBlank()) {
                                        nextOdoText = computeNextOdometerText(odometerText.toIntOrNull(), category, selectedVehicle)
                                    }
                                }
                            }
                        )
                    }
                }

                if (scheduleNextReminder) {
                    DatePickerField(
                        label = "Tarikh Servis Seterusnya",
                        selectedMillis = nextDateMillis,
                        onDateSelected = { nextDateMillis = it },
                        allowClear = true
                    )

                    if (categoryUsesMileage || nextOdoText.isNotBlank()) {
                        OutlinedTextField(
                            value = nextOdoText,
                            onValueChange = { nextOdoText = it.filter(Char::isDigit) },
                            label = { Text("Anggaran Mileage Seterusnya (km)") },
                            placeholder = { Text("Isi odometer di atas untuk kiraan automatik") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val cleanTitle = title.trim().ifBlank { category.label }
                            val finalNextDate = if (scheduleNextReminder) nextDateMillis else null
                            val finalNextOdo = if (scheduleNextReminder && (categoryUsesMileage || nextOdoText.isNotBlank())) {
                                nextOdoText.toIntOrNull()?.takeIf { it > 0 }
                            } else {
                                null
                            }
                            val record = ServiceRecordEntity(
                                id = editingRecord?.id ?: 0L,
                                vehicleId = selectedVehicle.id,
                                title = cleanTitle,
                                category = category.name,
                                serviceDateMillis = serviceDateMillis,
                                odometerKm = odometerText.toIntOrNull() ?: selectedVehicle.currentOdometer,
                                costRm = costText.toDoubleOrNull() ?: 0.0,
                                workshopName = workshop.trim(),
                                notes = notes.trim(),
                                receiptImagePath = receiptPath,
                                nextServiceDateMillis = finalNextDate,
                                nextServiceOdometerKm = finalNextOdo,
                                snoozedUntilMillis = null,
                                reminderCompleted = false
                            )
                            vm.saveServiceRecord(
                                record = record,
                                clearNotifId = clearNotifId,
                                completedSourceRecordId = completedSourceRecordId
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
