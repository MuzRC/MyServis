package com.muzrc.myservis.ui.vehicles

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.DatePickerField
import com.muzrc.myservis.ui.components.FormatUtils

@Composable
fun VehiclesScreen(
    vm: MainViewModel,
    onEditVehicle: (VehicleEntity?) -> Unit
) {
    val context = LocalContext.current
    val vehicles by vm.vehicles.collectAsState()
    val records by vm.allRecords.collectAsState()
    var deleteCandidate by remember { mutableStateOf<VehicleEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { onEditVehicle(null) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Kenderaan")
            }
        }
    ) { innerPadding ->
        if (vehicles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Tekan butang + untuk menambah kereta atau motosikal anda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(vehicles, key = { it.id }) { v ->
                    val vRecords = records.filter { it.vehicleId == v.id }
                    val vTotal = vRecords.sumOf { it.costRm }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(v.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${v.plateNumber} • ${v.vehicleType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { onEditVehicle(v) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { deleteCandidate = v }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Padam", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            Text(
                                "Odometer: ${FormatUtils.formatKm(v.currentOdometer)} • Selang: ${v.defaultIntervalMonths} bln / ${FormatUtils.formatKm(v.defaultIntervalKm)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Jumlah Servis: ${vRecords.size} rekod (${FormatUtils.formatRm(vTotal)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Roadtax: ${FormatUtils.formatDate(v.roadtaxExpiryMillis)} • Insurans: ${FormatUtils.formatDate(v.insuranceExpiryMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = {
                                    vm.exportVehiclePdf(v) { pdfFile ->
                                        FormatUtils.shareFile(
                                            context,
                                            pdfFile,
                                            "application/pdf",
                                            "Kongsi Laporan Servis PDF (${v.plateNumber})"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Eksport Laporan Sejarah Servis (PDF)")
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Padam Kenderaan?") },
            text = { Text("Semua rekod servis untuk '${deleteCandidate?.name}' juga akan dipadam.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate?.let { vm.deleteVehicle(it) }
                    deleteCandidate = null
                }) { Text("Padam", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun VehicleFormDialog(
    vm: MainViewModel,
    editingVehicle: VehicleEntity?,
    notificationBanner: String? = null,
    clearNotifId: Int? = null,
    onDismiss: () -> Unit
) {
    var name by remember(editingVehicle?.id) { mutableStateOf(editingVehicle?.name ?: "") }
    var plate by remember(editingVehicle?.id) { mutableStateOf(editingVehicle?.plateNumber ?: "") }
    var type by remember(editingVehicle?.id) { mutableStateOf(editingVehicle?.vehicleType ?: "Kereta") }

    val categoryRows = remember {
        listOf(
            listOf("Kereta", "Motosikal"),
            listOf("MPV/SUV", "4x4")
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editingVehicle == null) "Tambah Kenderaan" else "Edit Kenderaan",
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

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama / Model Kenderaan *") },
                    placeholder = { Text("Contoh: Proton Saga MC3") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase() },
                    label = { Text("Nombor Plat *") },
                    placeholder = { Text("Contoh: SAB1234A") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Kategori Kenderaan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    categoryRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { category ->
                                FilterChip(
                                    selected = type == category,
                                    onClick = { type = category },
                                    label = {
                                        Text(
                                            text = category,
                                            maxLines = 1,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            if (name.isBlank() || plate.isBlank()) return@Button
                            val entity = VehicleEntity(
                                id = editingVehicle?.id ?: 0L,
                                name = name.trim(),
                                plateNumber = plate.trim().uppercase(),
                                vehicleType = type,
                                currentOdometer = editingVehicle?.currentOdometer ?: 0,
                                defaultIntervalMonths = editingVehicle?.defaultIntervalMonths ?: 6,
                                defaultIntervalKm = editingVehicle?.defaultIntervalKm ?: 10000,
                                roadtaxExpiryMillis = editingVehicle?.roadtaxExpiryMillis,
                                insuranceExpiryMillis = editingVehicle?.insuranceExpiryMillis,
                                roadtaxSnoozedUntilMillis = editingVehicle?.roadtaxSnoozedUntilMillis,
                                insuranceSnoozedUntilMillis = editingVehicle?.insuranceSnoozedUntilMillis,
                                createdAt = editingVehicle?.createdAt ?: System.currentTimeMillis()
                            )
                            vm.saveVehicle(entity, clearNotifId = clearNotifId, selectAfterSave = true)
                            onDismiss()
                        },
                        enabled = name.isNotBlank() && plate.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleServiceInfoDialog(
    vm: MainViewModel,
    vehicle: VehicleEntity,
    notificationBanner: String? = null,
    clearNotifId: Int? = null,
    onDismiss: () -> Unit
) {
    var odometer by remember(vehicle.id, vehicle.currentOdometer) {
        mutableStateOf(vehicle.currentOdometer.takeIf { it > 0 }?.toString() ?: "")
    }
    var intervalMonths by remember(vehicle.id, vehicle.defaultIntervalMonths) {
        mutableStateOf(vehicle.defaultIntervalMonths.toString())
    }
    var intervalKm by remember(vehicle.id, vehicle.defaultIntervalKm) {
        mutableStateOf(vehicle.defaultIntervalKm.toString())
    }
    var roadtaxMillis by remember(vehicle.id, vehicle.roadtaxExpiryMillis) {
        mutableStateOf(vehicle.roadtaxExpiryMillis)
    }
    var insuranceMillis by remember(vehicle.id, vehicle.insuranceExpiryMillis) {
        mutableStateOf(vehicle.insuranceExpiryMillis)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Info Servis & Dokumen",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${vehicle.name} (${vehicle.plateNumber})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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

                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it.filter(Char::isDigit) },
                    label = { Text("Odometer Semasa (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = intervalMonths,
                        onValueChange = { intervalMonths = it.filter(Char::isDigit) },
                        label = { Text("Selang (Bulan)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = intervalKm,
                        onValueChange = { intervalKm = it.filter(Char::isDigit) },
                        label = { Text("Selang (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    "Peringatan Dokumen (Notifikasi 2 Minggu Sebelum):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                DatePickerField(
                    label = "Tarikh Tamat Roadtax",
                    selectedMillis = roadtaxMillis,
                    onDateSelected = { roadtaxMillis = it },
                    allowClear = true
                )

                DatePickerField(
                    label = "Tarikh Tamat Insurans",
                    selectedMillis = insuranceMillis,
                    onDateSelected = { insuranceMillis = it },
                    allowClear = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val updated = vehicle.copy(
                                currentOdometer = odometer.toIntOrNull() ?: 0,
                                defaultIntervalMonths = (intervalMonths.toIntOrNull() ?: 6).coerceAtLeast(1),
                                defaultIntervalKm = (intervalKm.toIntOrNull() ?: 10000).coerceAtLeast(500),
                                roadtaxExpiryMillis = roadtaxMillis,
                                insuranceExpiryMillis = insuranceMillis,
                                roadtaxSnoozedUntilMillis = if (roadtaxMillis != vehicle.roadtaxExpiryMillis || clearNotifId != null) null else vehicle.roadtaxSnoozedUntilMillis,
                                insuranceSnoozedUntilMillis = if (insuranceMillis != vehicle.insuranceExpiryMillis || clearNotifId != null) null else vehicle.insuranceSnoozedUntilMillis
                            )
                            vm.saveVehicle(updated, clearNotifId = clearNotifId)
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
