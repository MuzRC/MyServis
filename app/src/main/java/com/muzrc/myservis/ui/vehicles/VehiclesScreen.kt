package com.muzrc.myservis.ui.vehicles

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.muzrc.myservis.data.local.VehicleAgeCategory
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.CompactStepperRow
import com.muzrc.myservis.ui.components.DatePickerField
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.components.GradientActionButton
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.StatusPillBadge
import com.muzrc.myservis.ui.components.TonalDarkCard
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import com.muzrc.myservis.ui.theme.AccentPrimary
import com.muzrc.myservis.ui.theme.AmoledBlack
import com.muzrc.myservis.ui.theme.SemanticDanger
import androidx.compose.ui.graphics.Color
import com.muzrc.myservis.ui.theme.ClassicViolet
import com.muzrc.myservis.ui.theme.SemanticSuccess
import com.muzrc.myservis.ui.theme.SemanticWarning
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
            FloatingActionButton(
                onClick = { onEditVehicle(null) },
                containerColor = AccentPrimary,
                contentColor = AmoledBlack
            ) {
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
                    text = strings.vehicleEmptyDescHome,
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(vehicles, key = { it.id }) { v ->
                    val vRecords = records.filter { it.vehicleId == v.id }
                    val vTotal = vRecords.sumOf { it.costRm }

                    TonalDarkCard(
                        accentColor = AccentPrimary,
                        contentPadding = PaddingValues(15.dp),
                        verticalSpacing = 10.dp
                    ) {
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
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(AccentPrimary.copy(alpha = 0.14f))
                                        .border(1.dp, AccentPrimary.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = AccentPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = v.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = v.plateNumber,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AccentPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        StatusPillBadge(
                                            text = strings.vehicleTypeLabel(v.vehicleType),
                                            accentColor = SemanticSuccess
                                        )
                                    }
                                    val ageInfo = remember(v.registrationDateMillis) { v.computeAgeInfo() }
                                    if (ageInfo != null) {
                                        val ageColor = vehicleAgeColor(ageInfo.category)
                                        Row(
                                            modifier = Modifier.padding(top = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = strings.vehicleAgeText(ageInfo.years, ageInfo.months),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ageColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            StatusPillBadge(
                                                text = strings.vehicleAgeCategoryLabel(ageInfo.category),
                                                accentColor = ageColor
                                            )
                                        }
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = { onEditVehicle(v) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { deleteCandidate = v }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = SemanticDanger)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        Text(
                            text = "${FormatUtils.formatKm(v.currentOdometer)} • ${strings.intervalValue(v.defaultIntervalMonths, FormatUtils.formatKm(v.defaultIntervalKm))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.totalServiceRecords(vRecords.size, FormatUtils.formatRm(vTotal)),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticSuccess
                        )
                        Text(
                            text = "${strings.roadtaxWord}: ${FormatUtils.formatDate(v.roadtaxExpiryMillis, lang)} • ${strings.insuranceWord}: ${FormatUtils.formatDate(v.insuranceExpiryMillis, lang)}",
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
                            contentColor = AccentPrimary,
                            borderColor = AccentPrimary.copy(alpha = 0.45f),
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
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text(strings.deleteVehicleTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteVehicleMessage(target.name, target.plateNumber)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteVehicle(target)
                    deleteCandidate = null
                }) {
                    Text(strings.delete, color = SemanticDanger, fontWeight = FontWeight.Bold)
                }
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
    var registrationDateMillis by remember(editingVehicle?.id) { mutableStateOf(editingVehicle?.registrationDateMillis) }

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
        TonalDarkCard(
            accentColor = AccentPrimary,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(18.dp),
            verticalSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(0.94f)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingVehicle == null) strings.addVehicleTitle else strings.editVehicleTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!notificationBanner.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SemanticSuccess.copy(alpha = 0.14f))
                            .border(1.dp, SemanticSuccess.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = notificationBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = SemanticSuccess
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

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.vehicleCategoryLabel,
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
                                val selected = type == category
                                val bgColor by animateColorAsState(
                                    targetValue = if (selected) AccentPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                    animationSpec = tween(180),
                                    label = "cat_bg"
                                )
                                val borderColor by animateColorAsState(
                                    targetValue = if (selected) AccentPrimary else MaterialTheme.colorScheme.outline,
                                    animationSpec = tween(180),
                                    label = "cat_border"
                                )
                                val textColor by animateColorAsState(
                                    targetValue = if (selected) AccentPrimary else MaterialTheme.colorScheme.onSurface,
                                    animationSpec = tween(180),
                                    label = "cat_text"
                                )
                                val chipShape = RoundedCornerShape(12.dp)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(chipShape)
                                        .background(bgColor, chipShape)
                                        .border(BorderStroke(1.dp, borderColor), chipShape)
                                        .clickable { type = category }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.vehicleTypeLabel(category),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                DatePickerField(
                    label = strings.registrationDateLabel,
                    selectedMillis = registrationDateMillis,
                    onDateSelected = { registrationDateMillis = it },
                    allowClear = true
                )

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
                    GradientActionButton(
                        text = strings.save,
                        enabled = name.isNotBlank() && plate.isNotBlank(),
                        onClick = {
                            if (name.isBlank() || plate.isBlank()) return@GradientActionButton
                            val entity = VehicleEntity(
                                id = editingVehicle?.id ?: 0L,
                                name = name.trim(),
                                plateNumber = plate.trim().uppercase(),
                                vehicleType = type,
                                currentOdometer = editingVehicle?.currentOdometer ?: 0,
                                defaultIntervalMonths = editingVehicle?.defaultIntervalMonths ?: 6,
                                defaultIntervalKm = editingVehicle?.defaultIntervalKm ?: 10000,
                                registrationDateMillis = registrationDateMillis,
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
        mutableIntStateOf(vehicle.defaultIntervalMonths.coerceIn(1, 36))
    }
    var intervalKm by remember(vehicle.id, vehicle.defaultIntervalKm) {
        mutableIntStateOf(vehicle.defaultIntervalKm.coerceIn(1000, 100000))
    }
    var registrationDateMillis by remember(vehicle.id, vehicle.registrationDateMillis) {
        mutableStateOf(vehicle.registrationDateMillis)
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
        TonalDarkCard(
            accentColor = AccentPrimary,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(18.dp),
            verticalSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(0.94f)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.serviceInfoTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${vehicle.name} (${vehicle.plateNumber})",
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!notificationBanner.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SemanticSuccess.copy(alpha = 0.14f))
                            .border(1.dp, SemanticSuccess.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = notificationBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = SemanticSuccess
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

                // Compact inline steppers for service intervals
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactStepperRow(
                        label = strings.intervalMonthsLabel,
                        value = intervalMonths,
                        onValueChange = { intervalMonths = it },
                        minValue = 1,
                        maxValue = 36,
                        step = 1
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    CompactStepperRow(
                        label = strings.intervalKmLabel,
                        value = intervalKm,
                        onValueChange = { intervalKm = it },
                        minValue = 1000,
                        maxValue = 100000,
                        step = 1000,
                        valueFormatter = { FormatUtils.formatKm(it) }
                    )
                }

                DatePickerField(
                    label = strings.registrationDateLabel,
                    selectedMillis = registrationDateMillis,
                    onDateSelected = { registrationDateMillis = it },
                    allowClear = true
                )

                Text(
                    text = strings.docRemindersTitle,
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
                    GradientActionButton(
                        text = strings.save,
                        onClick = {
                            val updated = vehicle.copy(
                                currentOdometer = odometer.toIntOrNull() ?: 0,
                                defaultIntervalMonths = intervalMonths.coerceAtLeast(1),
                                defaultIntervalKm = intervalKm.coerceAtLeast(500),
                                registrationDateMillis = registrationDateMillis,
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

private fun vehicleAgeColor(category: VehicleAgeCategory): Color = when (category) {
    VehicleAgeCategory.NEW -> SemanticSuccess
    VehicleAgeCategory.MID_AGE -> AccentPrimary
    VehicleAgeCategory.OLDER -> SemanticWarning
    VehicleAgeCategory.CLASSIC -> ClassicViolet
}
