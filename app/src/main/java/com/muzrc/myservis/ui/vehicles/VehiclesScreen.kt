package com.muzrc.myservis.ui.vehicles

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.DatePickerField
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.components.ModernCard
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.ModernPrimaryButton
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import java.util.Locale

private fun canonicalVehicleType(raw: String?): String = when (raw?.trim()?.lowercase(Locale.US)) {
    "kereta", "car" -> "Kereta"
    "motosikal", "motorcycle" -> "Motosikal"
    "mpv/suv" -> "MPV/SUV"
    "4x4" -> "4x4"
    else -> "Kereta"
}

@Composable
fun VehiclesScreen(
    vm: MainViewModel,
    onEditVehicle: (VehicleEntity?) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val vehicles by vm.vehicles.collectAsState()
    val records by vm.allRecords.collectAsState()
    var deleteCandidate by remember { mutableStateOf<VehicleEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(onClick = { onEditVehicle(null) }) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addVehicleTitle)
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
                    strings.vehicleEmptyDescHome,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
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

                    ModernCard(verticalSpacing = 8) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(v.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${v.plateNumber} • ${strings.vehicleTypeLabel(v.vehicleType)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onEditVehicle(v) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { deleteCandidate = v }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        Text(
                            "${FormatUtils.formatKm(v.currentOdometer)} • ${strings.intervalValue(v.defaultIntervalMonths, FormatUtils.formatKm(v.defaultIntervalKm))}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            strings.totalServiceRecords(vRecords.size, FormatUtils.formatRm(vTotal)),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${strings.roadtaxWord}: ${FormatUtils.formatDate(v.roadtaxExpiryMillis, lang)} • ${strings.insuranceWord}: ${FormatUtils.formatDate(v.insuranceExpiryMillis, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        ModernOutlinedButton(
                            text = strings.exportPdfBtn,
                            icon = Icons.Rounded.PictureAsPdf,
                            onClick = {
                                vm.exportVehiclePdf(v) { pdfFile ->
                                    FormatUtils.shareFile(
                                        context,
                                        pdfFile,
                                        "application/pdf",
                                        strings.sharePdfTitle(v.plateNumber)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (deleteCandidate != null) {
        val target = deleteCandidate!!
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text(strings.deleteVehicleTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteVehicleMessage(target.name, target.plateNumber)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteVehicle(target)
                    deleteCandidate = null
                }) { Text(strings.delete, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(strings.cancel) }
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
    val strings = LocalAppStrings.current
    var name by remember(editingVehicle?.id) { mutableStateOf(editingVehicle?.name ?: "") }
    var plate by remember(editingVehicle?.id) { mutableStateOf(editingVehicle?.plateNumber ?: "") }
    var type by remember(editingVehicle?.id) { mutableStateOf(canonicalVehicleType(editingVehicle?.vehicleType)) }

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
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editingVehicle == null) strings.addVehicleTitle else strings.editVehicleTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                if (!notificationBanner.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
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
                    label = { Text(strings.vehicleNameLabel) },
                    placeholder = { Text(strings.vehicleNamePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase() },
                    label = { Text(strings.plateNumberLabel) },
                    placeholder = { Text(strings.plateNumberPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        strings.vehicleCategoryLabel,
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
                                    shape = RoundedCornerShape(12.dp),
                                    label = {
                                        Text(
                                            text = strings.vehicleTypeLabel(category),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModernOutlinedButton(
                        text = strings.cancel,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    ModernPrimaryButton(
                        text = strings.save,
                        enabled = name.isNotBlank() && plate.isNotBlank(),
                        onClick = {
                            if (name.isBlank() || plate.isBlank()) return@ModernPrimaryButton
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
                        modifier = Modifier.weight(1f)
                    )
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
    val strings = LocalAppStrings.current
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
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            strings.serviceInfoTitle,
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
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                if (!notificationBanner.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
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
                    label = { Text(strings.currentOdometerLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = intervalMonths,
                        onValueChange = { intervalMonths = it.filter(Char::isDigit) },
                        label = { Text(strings.intervalMonthsLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = intervalKm,
                        onValueChange = { intervalKm = it.filter(Char::isDigit) },
                        label = { Text(strings.intervalKmLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    strings.docRemindersTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                DatePickerField(
                    label = strings.roadtaxExpiryLabel,
                    selectedMillis = roadtaxMillis,
                    onDateSelected = { roadtaxMillis = it },
                    allowClear = true
                )

                DatePickerField(
                    label = strings.insuranceExpiryLabel,
                    selectedMillis = insuranceMillis,
                    onDateSelected = { insuranceMillis = it },
                    allowClear = true
                )

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModernOutlinedButton(
                        text = strings.cancel,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    ModernPrimaryButton(
                        text = strings.save,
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
                    )
                }
            }
        }
    }
}
