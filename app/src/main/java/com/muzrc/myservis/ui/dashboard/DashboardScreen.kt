package com.muzrc.myservis.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muzrc.myservis.data.local.ServiceCategory
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.MonthlySpend
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.components.ModernCard
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.ModernPrimaryButton
import com.muzrc.myservis.ui.components.SectionHeader
import com.muzrc.myservis.ui.i18n.AppStrings
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import com.muzrc.myservis.ui.theme.BrandBlue
import com.muzrc.myservis.ui.theme.BrandTeal
import com.muzrc.myservis.ui.theme.DangerRed
import com.muzrc.myservis.ui.theme.HeroOverdueEnd
import com.muzrc.myservis.ui.theme.HeroOverdueStart
import com.muzrc.myservis.ui.theme.OkGreen
import com.muzrc.myservis.ui.theme.WarnAmber
import java.util.Calendar
import java.util.Locale

@Composable
fun DashboardScreen(
    vm: MainViewModel,
    onAddRecordForVehicle: (Long) -> Unit,
    onAddVehicle: () -> Unit,
    onEditVehicleBasic: (VehicleEntity) -> Unit,
    onEditVehicleServiceInfo: (VehicleEntity) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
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
            ModernCard(contentPadding = PaddingValues(24.dp), verticalSpacing = 12) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Icon(
                            Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(16.dp)
                                .size(40.dp)
                        )
                    }
                    Text(
                        strings.vehicleEmptyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        strings.vehicleEmptyDescHome,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    ModernPrimaryButton(
                        text = strings.addVehicleButton,
                        icon = Icons.Rounded.Add,
                        onClick = onAddVehicle,
                        modifier = Modifier.fillMaxWidth()
                    )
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
    val totalPartsCost = remember(vehicleRecords) { vehicleRecords.sumOf { it.partsCostRm } }
    val totalLaborCost = remember(vehicleRecords) { vehicleRecords.sumOf { it.laborCostRm } }
    val splitTotalCost = totalPartsCost + totalLaborCost
    val unsplitLegacyCost = (totalCost - splitTotalCost).coerceAtLeast(0.0)

    val costPerKm = remember(vehicleRecords, activeVehicle.currentOdometer) {
        if (vehicleRecords.isEmpty()) 0.0
        else {
            val minOdo = vehicleRecords.minOf { it.odometerKm }
            val maxOdo = maxOf(activeVehicle.currentOdometer, vehicleRecords.maxOf { it.odometerKm })
            val dist = (maxOdo - minOdo).coerceAtLeast(0)
            if (dist > 0) totalCost / dist else 0.0
        }
    }

    val healthList = remember(activeVehicle, vehicleRecords, lang) {
        vm.computeComponentHealth(activeVehicle, vehicleRecords, lang)
    }

    val monthlySpend = remember(vehicleRecords, lang) {
        vm.computeLast6MonthsSpend(vehicleRecords, lang)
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HERO CARD
        val daysLeft = nextReminderRecord?.nextServiceDateMillis?.let { FormatUtils.daysUntil(it) }
        val kmLeft = nextReminderRecord?.nextServiceOdometerKm?.let { it - activeVehicle.currentOdometer }
        val isOverdue = (daysLeft != null && daysLeft < 0) || (kmLeft != null && kmLeft <= 0)
        val isDueSoon = !isOverdue && ((daysLeft != null && daysLeft <= 14) || (kmLeft != null && kmLeft <= 500))

        Surface(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                if (isOverdue) HeroOverdueStart else BrandBlue,
                                if (isOverdue) HeroOverdueEnd else BrandTeal
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeVehicle.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeVehicle.plateNumber} • ${strings.vehicleTypeLabel(activeVehicle.vehicleType)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { showOdoDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Text(
                                    text = FormatUtils.formatKm(activeVehicle.currentOdometer),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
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
                                nextReminderRecord == null -> strings.noActiveSchedule
                                isOverdue -> strings.overdueWarning
                                isDueSoon -> strings.dueSoonWarning
                                else -> strings.nextServiceScheduled
                            }
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverdue || isDueSoon) Color(0xFFFDE68A) else Color.White
                            )
                            if (nextReminderRecord != null) {
                                val datePart = nextReminderRecord.nextServiceDateMillis?.let {
                                    "${FormatUtils.formatDate(it, lang)} (${strings.daysStatus(daysLeft!!)})"
                                } ?: "-"
                                val kmPart = nextReminderRecord.nextServiceOdometerKm?.let {
                                    "${FormatUtils.formatKm(it)} (${strings.kmStatus(kmLeft!!)})"
                                } ?: "-"
                                Text(
                                    "${strings.datePrefix}: $datePart",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                                Text(
                                    "${strings.targetOdoPrefix}: $kmPart",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }

                    // Peringatan Roadtax & Insurans jika hampir tamat
                    val docAlerts = buildList {
                        activeVehicle.roadtaxExpiryMillis?.let { exp ->
                            val d = FormatUtils.daysUntil(exp)
                            if (d <= 30) add(strings.docAlertItem(strings.roadtaxWord, d, FormatUtils.formatShortDate(exp, lang)))
                        }
                        activeVehicle.insuranceExpiryMillis?.let { exp ->
                            val d = FormatUtils.daysUntil(exp)
                            if (d <= 30) add(strings.docAlertItem(strings.insuranceWord, d, FormatUtils.formatShortDate(exp, lang)))
                        }
                    }
                    if (docAlerts.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFFDE047).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModernPrimaryButton(
                            text = strings.addServiceBtn,
                            icon = Icons.Rounded.Add,
                            onClick = { onAddRecordForVehicle(activeVehicle.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = if (isOverdue) HeroOverdueStart else BrandBlue
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        ModernOutlinedButton(
                            text = strings.infoAndDocsBtn,
                            icon = Icons.Rounded.Tune,
                            onClick = { onEditVehicleServiceInfo(activeVehicle) },
                            contentColor = Color.White,
                            borderColor = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // INFO SERVIS & DOKUMEN KENDERAAN
        ModernCard(verticalSpacing = 10) {
            SectionHeader(
                title = strings.serviceInfoSectionTitle,
                trailing = {
                    TextButton(
                        onClick = { onEditVehicleServiceInfo(activeVehicle) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(strings.update, maxLines = 1, softWrap = false)
                    }
                }
            )

            InfoDetailRow(
                label = strings.currentOdometerLabel.replace(" (km)", ""),
                value = FormatUtils.formatKm(activeVehicle.currentOdometer)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            InfoDetailRow(
                label = strings.defaultIntervalLabel,
                value = strings.intervalValue(activeVehicle.defaultIntervalMonths, FormatUtils.formatKm(activeVehicle.defaultIntervalKm))
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            InfoDetailRow(
                label = strings.roadtaxExpiryRow,
                value = formatExpiryLabel(activeVehicle.roadtaxExpiryMillis, strings, lang),
                valueColor = expiryStatusColor(activeVehicle.roadtaxExpiryMillis)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            InfoDetailRow(
                label = strings.insuranceExpiryRow,
                value = formatExpiryLabel(activeVehicle.insuranceExpiryMillis, strings, lang),
                valueColor = expiryStatusColor(activeVehicle.insuranceExpiryMillis)
            )
        }

        // RINGKASAN KOS & RM/KM
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(strings.costYearLabel(thisYear), FormatUtils.formatRm(yearCost), Modifier.weight(1f))
            StatCard(strings.totalAllLabel, FormatUtils.formatRm(totalCost), Modifier.weight(1f))
            StatCard(strings.costPerKmLabel, String.format(Locale.US, "RM %.2f", costPerKm), Modifier.weight(1f))
        }

        // PECAHAN HARGA PART VS KOS UPAH
        ModernCard(verticalSpacing = 11) {
            SectionHeader(title = strings.partsVsLaborTitle)

            val partsPct = if (splitTotalCost > 0.0) {
                ((totalPartsCost / splitTotalCost) * 100.0).toInt().coerceIn(0, 100)
            } else 0
            val laborPct = if (splitTotalCost > 0.0) (100 - partsPct) else 0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CostSplitBox(
                    label = strings.partsLabel,
                    amount = FormatUtils.formatRm(totalPartsCost),
                    percentText = if (splitTotalCost > 0.0) "$partsPct%" else null,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                CostSplitBox(
                    label = strings.laborLabel,
                    amount = FormatUtils.formatRm(totalLaborCost),
                    percentText = if (splitTotalCost > 0.0) "$laborPct%" else null,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (splitTotalCost > 0.0) {
                val partsRatio = (totalPartsCost / splitTotalCost).toFloat().coerceIn(0f, 1f)
                val laborRatio = (1f - partsRatio).coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (partsRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(partsRatio)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    if (laborRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(laborRatio)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
            } else {
                Text(
                    strings.partsLaborEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (unsplitLegacyCost > 0.005) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                InfoDetailRow(
                    label = strings.unsplitLegacyLabel,
                    value = FormatUtils.formatRm(unsplitLegacyCost),
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // GRAF PERBELANJAAN 6 BULAN
        ModernCard(verticalSpacing = 12) {
            SectionHeader(title = strings.last6MonthsSpendTitle)
            MonthlyBarChart(data = monthlySpend)
        }

        // PENJEJAK JANGKA HAYAT KOMPONEN (Health Bar)
        ModernCard(verticalSpacing = 12) {
            SectionHeader(title = strings.componentHealthTitle)
            healthList.forEach { item ->
                val barColor = when {
                    item.lastDateMillis == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                    item.healthFraction <= 0.2f -> DangerRed
                    item.healthFraction <= 0.45f -> WarnAmber
                    else -> OkGreen
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.category.localizedLabel(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.lastDateMillis != null && item.healthFraction <= 0.2f) {
                                DangerRed
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ModernProgressBar(
                        progress = if (item.lastDateMillis == null) 0f else item.healthFraction,
                        fillColor = barColor,
                        height = 8.dp
                    )
                }
            }
        }

        // PECAHAN KOS MENGIKUT KATEGORI
        if (categoryBreakdown.isNotEmpty()) {
            ModernCard(verticalSpacing = 10) {
                SectionHeader(title = strings.costByCategoryTitle)
                categoryBreakdown.forEach { (cat, amount) ->
                    val ratio = if (totalCost > 0) (amount / totalCost).toFloat().coerceIn(0f, 1f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.localizedLabel(lang), style = MaterialTheme.typography.bodyMedium)
                            Text(FormatUtils.formatRm(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        ModernProgressBar(
                            progress = ratio,
                            fillColor = MaterialTheme.colorScheme.primary,
                            height = 6.dp
                        )
                    }
                }
            }
        }

        // URUS KENDERAAN & EKSPORT PDF
        ModernCard(verticalSpacing = 12) {
            SectionHeader(title = strings.manageVehicleTitle)
            Text(
                strings.totalServiceRecords(vehicleRecords.size, FormatUtils.formatRm(totalCost)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ModernOutlinedButton(
                text = strings.exportPdfBtn,
                icon = Icons.Rounded.PictureAsPdf,
                onClick = {
                    vm.exportVehiclePdf(activeVehicle) { pdfFile ->
                        FormatUtils.shareFile(
                            context,
                            pdfFile,
                            "application/pdf",
                            strings.sharePdfTitle(activeVehicle.plateNumber)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernOutlinedButton(
                    text = strings.editBasicInfoBtn,
                    icon = Icons.Rounded.Edit,
                    onClick = { onEditVehicleBasic(activeVehicle) },
                    modifier = Modifier.weight(1f)
                )
                ModernOutlinedButton(
                    text = strings.delete,
                    icon = Icons.Rounded.Delete,
                    onClick = { showDeleteDialog = true },
                    contentColor = MaterialTheme.colorScheme.error,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                )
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
            shape = RoundedCornerShape(20.dp),
            title = { Text(strings.updateOdoDialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = odoInput,
                    onValueChange = { odoInput = it.filter(Char::isDigit) },
                    label = { Text(strings.updateOdoInputLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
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
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOdoDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text(strings.deleteVehicleTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteVehicleMessage(activeVehicle.name, activeVehicle.plateNumber)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteVehicle(activeVehicle)
                    showDeleteDialog = false
                }) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun CostSplitBox(
    label: String,
    amount: String,
    percentText: String?,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (percentText != null) {
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModernProgressBar(
    progress: Float,
    fillColor: Color,
    height: Dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(fillColor)
            )
        }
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
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatExpiryLabel(
    millis: Long?,
    strings: AppStrings,
    lang: com.muzrc.myservis.data.prefs.AppLanguage
): String {
    if (millis == null) return strings.notSet
    val d = FormatUtils.daysUntil(millis)
    val dateStr = FormatUtils.formatDate(millis, lang)
    return strings.expiryLabel(dateStr, d)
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
    ModernCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalSpacing = 4
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonthlyBarChart(data: List<MonthlySpend>) {
    val maxVal = (data.maxOfOrNull { it.totalRm } ?: 0.0).coerceAtLeast(10.0)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            val count = data.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.44f).coerceAtMost(38f)
            data.forEachIndexed { idx, item ->
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                val h = ((item.totalRm / maxVal) * size.height).toFloat().coerceIn(0f, size.height)
                if (h > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(12f, 12f)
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
