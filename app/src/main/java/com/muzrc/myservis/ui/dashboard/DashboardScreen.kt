package com.muzrc.myservis.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.muzrc.myservis.data.local.VehicleAgeCategory
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.data.prefs.AppLanguage
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.MonthlySpend
import com.muzrc.myservis.ui.components.CollapsibleTonalCard
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.components.GradientActionButton
import com.muzrc.myservis.ui.components.InfoHelpIconButton
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.SectionHeader
import com.muzrc.myservis.ui.components.StatusPillBadge
import com.muzrc.myservis.ui.components.TonalDarkCard
import com.muzrc.myservis.ui.i18n.AppStrings
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import com.muzrc.myservis.ui.theme.AccentPrimary
import com.muzrc.myservis.ui.theme.ClassicViolet
import com.muzrc.myservis.ui.theme.SemanticDanger
import com.muzrc.myservis.ui.theme.SemanticSuccess
import com.muzrc.myservis.ui.theme.SemanticWarning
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
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            TonalDarkCard(
                accentColor = AccentPrimary,
                contentPadding = PaddingValues(22.dp),
                verticalSpacing = 14.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(AccentPrimary.copy(alpha = 0.14f))
                            .border(1.dp, AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = AccentPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = strings.vehicleEmptyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.vehicleEmptyDescHome,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    GradientActionButton(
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

    // Status calculations for glanceable badges & progressive disclosure
    val daysLeft = nextReminderRecord?.nextServiceDateMillis?.let { FormatUtils.daysUntil(it) }
    val kmLeft = nextReminderRecord?.nextServiceOdometerKm?.let { it - activeVehicle.currentOdometer }
    val isOverdue = (daysLeft != null && daysLeft < 0) || (kmLeft != null && kmLeft <= 0)
    val isDueSoon = !isOverdue && ((daysLeft != null && daysLeft <= 14) || (kmLeft != null && kmLeft <= 500))

    val heroAccent = when {
        isOverdue -> SemanticDanger
        isDueSoon -> SemanticWarning
        nextReminderRecord != null -> AccentPrimary
        else -> MaterialTheme.colorScheme.primary
    }

    val heroBadgeText = when {
        nextReminderRecord == null -> strings.badgeNoSchedule
        isOverdue -> strings.badgeOverdue
        isDueSoon -> strings.badgeDueSoon
        else -> strings.badgeActive
    }

    val docAlerts = remember(activeVehicle, lang, strings) {
        buildList {
            activeVehicle.roadtaxExpiryMillis?.let { exp ->
                val d = FormatUtils.daysUntil(exp)
                if (d <= 30) add(strings.docAlertItem(strings.roadtaxWord, d, FormatUtils.formatShortDate(exp, lang)))
            }
            activeVehicle.insuranceExpiryMillis?.let { exp ->
                val d = FormatUtils.daysUntil(exp)
                if (d <= 30) add(strings.docAlertItem(strings.insuranceWord, d, FormatUtils.formatShortDate(exp, lang)))
            }
        }
    }
    val docsCompleteAndSafe = activeVehicle.currentOdometer > 0 &&
        activeVehicle.roadtaxExpiryMillis != null &&
        activeVehicle.insuranceExpiryMillis != null &&
        docAlerts.isEmpty()

    val hasUrgentHealth = healthList.any { it.lastDateMillis != null && it.healthFraction <= 0.35f }
    val trackedHealthCount = healthList.count { it.lastDateMillis != null }

    // Progressive disclosure states keyed by activeVehicle.id
    var serviceInfoExpanded by remember(activeVehicle.id, docsCompleteAndSafe) {
        mutableStateOf(!docsCompleteAndSafe)
    }
    var healthExpanded by remember(activeVehicle.id, hasUrgentHealth) {
        mutableStateOf(hasUrgentHealth || trackedHealthCount > 0)
    }
    var analyticsExpanded by remember(activeVehicle.id) {
        mutableStateOf(vehicleRecords.isNotEmpty())
    }
    var manageExpanded by remember(activeVehicle.id) {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. HERO STATUS CARD (Glanceable + Thumb-Friendly Primary Actions)
        TonalDarkCard(
            accentColor = heroAccent,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(16.dp),
            verticalSpacing = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val vehicleAgeInfo = remember(activeVehicle.registrationDateMillis) {
                    activeVehicle.computeAgeInfo()
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = activeVehicle.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeVehicle.plateNumber} • ${strings.vehicleTypeLabel(activeVehicle.vehicleType)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (vehicleAgeInfo != null) {
                        val ageColor = vehicleAgeAccentColor(vehicleAgeInfo.category)
                        Row(
                            modifier = Modifier.padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.vehicleAgeText(vehicleAgeInfo.years, vehicleAgeInfo.months),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ageColor,
                                maxLines = 1,
                                softWrap = false
                            )
                            StatusPillBadge(
                                text = strings.vehicleAgeCategoryLabel(vehicleAgeInfo.category),
                                accentColor = ageColor
                            )
                        }
                    }
                }
                Spacer(Modifier.size(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentPrimary.copy(alpha = 0.14f))
                        .border(1.dp, AccentPrimary.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                        .clickable { showOdoDialog = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = AccentPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = FormatUtils.formatKm(activeVehicle.currentOdometer),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.edit,
                        tint = AccentPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            // Next Service Status Inner Tonal Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            nextReminderRecord == null -> strings.noActiveSchedule
                            isOverdue -> strings.overdueWarning
                            isDueSoon -> strings.dueSoonWarning
                            else -> strings.nextServiceScheduled
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverdue || isDueSoon) heroAccent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.size(8.dp))
                    StatusPillBadge(
                        text = heroBadgeText,
                        accentColor = if (nextReminderRecord == null) MaterialTheme.colorScheme.onSurfaceVariant else heroAccent,
                        pulsing = isOverdue || isDueSoon
                    )
                }

                if (nextReminderRecord != null) {
                    val datePart = nextReminderRecord.nextServiceDateMillis?.let {
                        "${FormatUtils.formatDate(it, lang)} (${strings.daysStatus(daysLeft!!)})"
                    } ?: "-"
                    val kmPart = nextReminderRecord.nextServiceOdometerKm?.let {
                        "${FormatUtils.formatKm(it)} (${strings.kmStatus(kmLeft!!)})"
                    } ?: "-"

                    InfoDetailRow(label = strings.datePrefix, value = datePart)
                    InfoDetailRow(label = strings.targetOdoPrefix, value = kmPart)
                }
            }

            // Urgent Document Alert Strip (Roadtax / Insurance <= 30 days)
            if (docAlerts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SemanticWarning.copy(alpha = 0.14f))
                        .border(1.dp, SemanticWarning.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { onEditVehicleServiceInfo(activeVehicle) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = SemanticWarning,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = docAlerts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticWarning,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Thumb-Friendly Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GradientActionButton(
                    text = strings.addServiceBtn,
                    icon = Icons.Rounded.Add,
                    onClick = { onAddRecordForVehicle(activeVehicle.id) },
                    modifier = Modifier.weight(1f)
                )
                ModernOutlinedButton(
                    text = strings.infoAndDocsBtn,
                    icon = Icons.Rounded.Tune,
                    onClick = { onEditVehicleServiceInfo(activeVehicle) },
                    contentColor = AccentPrimary,
                    borderColor = AccentPrimary.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. COMPACT COST SUMMARY ROW (Year / All-Time / Cost per km with '?')
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                label = strings.costYearLabel(thisYear),
                value = FormatUtils.formatRm(yearCost),
                accentColor = AccentPrimary,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = strings.totalAllLabel,
                value = FormatUtils.formatRm(totalCost),
                accentColor = SemanticSuccess,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = strings.costPerKmLabel,
                value = String.format(Locale.US, "RM %.2f", costPerKm),
                accentColor = null,
                helpTitle = strings.helpCostPerKmTitle,
                helpBody = strings.helpCostPerKmBody,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. PARTS VS LABOR SPEND CARD
        TonalDarkCard(
            accentColor = if (splitTotalCost > 0.0) AccentPrimary else null,
            contentPadding = PaddingValues(15.dp),
            verticalSpacing = 10.dp
        ) {
            SectionHeader(
                title = strings.partsVsLaborTitle,
                trailing = {
                    InfoHelpIconButton(
                        title = strings.helpPartsVsLaborTitle,
                        body = strings.helpPartsVsLaborBody
                    )
                }
            )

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
                    accentColor = AccentPrimary,
                    modifier = Modifier.weight(1f)
                )
                CostSplitBox(
                    label = strings.laborLabel,
                    amount = FormatUtils.formatRm(totalLaborCost),
                    percentText = if (splitTotalCost > 0.0) "$laborPct%" else null,
                    accentColor = SemanticSuccess,
                    modifier = Modifier.weight(1f)
                )
            }

            if (splitTotalCost > 0.0) {
                val partsRatio = (totalPartsCost / splitTotalCost).toFloat().coerceIn(0f, 1f)
                val laborRatio = (1f - partsRatio).coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (partsRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(partsRatio)
                                .fillMaxHeight()
                                .background(AccentPrimary)
                        )
                    }
                    if (laborRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(laborRatio)
                                .fillMaxHeight()
                                .background(SemanticSuccess)
                        )
                    }
                }
            } else {
                Text(
                    text = strings.partsLaborEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (unsplitLegacyCost > 0.005) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                InfoDetailRow(
                    label = strings.unsplitLegacyLabel,
                    value = FormatUtils.formatRm(unsplitLegacyCost),
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4. SERVICE INFO & DOCUMENTS (Auto-collapses when complete & no alerts)
        val docBadgeColor = when {
            docAlerts.isNotEmpty() -> SemanticWarning
            docsCompleteAndSafe -> SemanticSuccess
            else -> AccentPrimary
        }
        val docBadgeText = when {
            docAlerts.isNotEmpty() -> strings.badgeDueSoon
            docsCompleteAndSafe -> strings.badgeComplete
            else -> strings.badgePending
        }
        CollapsibleTonalCard(
            title = strings.serviceInfoSectionTitle,
            subtitle = strings.intervalValue(
                activeVehicle.defaultIntervalMonths,
                FormatUtils.formatKm(activeVehicle.defaultIntervalKm)
            ),
            badgeText = docBadgeText,
            badgeColor = docBadgeColor,
            badgePulsing = docAlerts.isNotEmpty(),
            accentColor = if (docAlerts.isNotEmpty()) SemanticWarning else null,
            expanded = serviceInfoExpanded,
            onToggleExpand = { serviceInfoExpanded = !serviceInfoExpanded }
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            val regAgeInfo = remember(activeVehicle.registrationDateMillis) {
                activeVehicle.computeAgeInfo()
            }
            InfoDetailRow(
                label = strings.registrationDateRow,
                value = if (activeVehicle.registrationDateMillis != null && regAgeInfo != null) {
                    "${FormatUtils.formatDate(activeVehicle.registrationDateMillis, lang)} (${strings.vehicleAgeText(regAgeInfo.years, regAgeInfo.months)})"
                } else {
                    strings.notSet
                },
                valueColor = if (regAgeInfo != null) {
                    vehicleAgeAccentColor(regAgeInfo.category)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            InfoDetailRow(
                label = strings.currentOdometerLabel.replace(" (km)", ""),
                value = FormatUtils.formatKm(activeVehicle.currentOdometer)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            InfoDetailRow(
                label = strings.defaultIntervalLabel,
                value = strings.intervalValue(
                    activeVehicle.defaultIntervalMonths,
                    FormatUtils.formatKm(activeVehicle.defaultIntervalKm)
                )
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            InfoDetailRow(
                label = strings.roadtaxExpiryRow,
                value = formatExpiryLabel(activeVehicle.roadtaxExpiryMillis, strings, lang),
                valueColor = expiryStatusColor(activeVehicle.roadtaxExpiryMillis)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            InfoDetailRow(
                label = strings.insuranceExpiryRow,
                value = formatExpiryLabel(activeVehicle.insuranceExpiryMillis, strings, lang),
                valueColor = expiryStatusColor(activeVehicle.insuranceExpiryMillis)
            )
            ModernOutlinedButton(
                text = strings.update,
                icon = Icons.Rounded.Edit,
                onClick = { onEditVehicleServiceInfo(activeVehicle) },
                contentColor = AccentPrimary,
                borderColor = AccentPrimary.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 5. COMPONENT HEALTH (Collapsible with '?' Tooltip)
        CollapsibleTonalCard(
            title = strings.componentHealthTitle,
            badgeText = if (hasUrgentHealth) {
                strings.badgeDueSoon
            } else {
                strings.permissionsRatioBadge(trackedHealthCount, healthList.size)
            },
            badgeColor = if (hasUrgentHealth) SemanticWarning else SemanticSuccess,
            badgePulsing = hasUrgentHealth,
            accentColor = if (hasUrgentHealth) SemanticWarning else null,
            helpTitle = strings.helpComponentHealthTitle,
            helpBody = strings.helpComponentHealthBody,
            expanded = healthExpanded,
            onToggleExpand = { healthExpanded = !healthExpanded }
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            healthList.forEach { item ->
                val barColor = when {
                    item.lastDateMillis == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                    item.healthFraction <= 0.2f -> SemanticDanger
                    item.healthFraction <= 0.45f -> SemanticWarning
                    else -> SemanticSuccess
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = item.statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.lastDateMillis != null && item.healthFraction <= 0.2f) {
                                SemanticDanger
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
                        height = 7.dp
                    )
                }
            }
        }

        // 6. GROUPED ANALYTICS & TRENDS CARD (6-Month Chart + Category Breakdown)
        CollapsibleTonalCard(
            title = strings.analyticsTitle,
            subtitle = strings.last6MonthsSpendTitle,
            badgeText = FormatUtils.formatRm(totalCost),
            badgeColor = AccentPrimary,
            expanded = analyticsExpanded,
            onToggleExpand = { analyticsExpanded = !analyticsExpanded }
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            Text(
                text = strings.last6MonthsSpendTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MonthlyBarChart(data = monthlySpend)

            if (categoryBreakdown.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                Text(
                    text = strings.costByCategoryTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                categoryBreakdown.forEach { (cat, amount) ->
                    val ratio = if (totalCost > 0) (amount / totalCost).toFloat().coerceIn(0f, 1f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cat.localizedLabel(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = FormatUtils.formatRm(amount),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = AccentPrimary
                            )
                        }
                        ModernProgressBar(
                            progress = ratio,
                            fillColor = AccentPrimary,
                            height = 6.dp
                        )
                    }
                }
            }
        }

        // 7. MANAGE VEHICLE & PDF REPORTS (Auto-collapsed compact bar)
        CollapsibleTonalCard(
            title = strings.manageVehicleTitle,
            subtitle = strings.totalServiceRecords(vehicleRecords.size, FormatUtils.formatRm(totalCost)),
            expanded = manageExpanded,
            onToggleExpand = { manageExpanded = !manageExpanded }
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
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
                contentColor = AccentPrimary,
                borderColor = AccentPrimary.copy(alpha = 0.45f),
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
                    contentColor = SemanticDanger,
                    borderColor = SemanticDanger.copy(alpha = 0.50f),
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
            containerColor = MaterialTheme.colorScheme.surface,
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
                    Text(strings.save, color = AccentPrimary, fontWeight = FontWeight.Bold)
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
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text(strings.deleteVehicleTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteVehicleMessage(activeVehicle.name, activeVehicle.plateNumber)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteVehicle(activeVehicle)
                    showDeleteDialog = false
                }) {
                    Text(strings.delete, color = SemanticDanger, fontWeight = FontWeight.Bold)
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
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.11f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    )
                ),
                shape
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(accentColor.copy(alpha = 0.42f), MaterialTheme.colorScheme.outline))
                ),
                shape
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        .size(7.dp)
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
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    lang: AppLanguage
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
        d < 0 -> SemanticDanger
        d <= 30 -> SemanticWarning
        else -> MaterialTheme.colorScheme.onSurface
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    accentColor: Color?,
    modifier: Modifier = Modifier,
    helpTitle: String? = null,
    helpBody: String? = null
) {
    TonalDarkCard(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(11.dp),
        verticalSpacing = 5.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!helpTitle.isNullOrBlank() && !helpBody.isNullOrBlank()) {
                InfoHelpIconButton(title = helpTitle, body = helpBody)
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonthlyBarChart(data: List<MonthlySpend>) {
    val maxVal = (data.maxOfOrNull { it.totalRm } ?: 0.0).coerceAtLeast(10.0)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val barBrush = remember {
        Brush.verticalGradient(colors = listOf(AccentPrimary, SemanticSuccess))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
        ) {
            val count = data.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.42f).coerceAtMost(36f)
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
                        brush = barBrush,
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
                        text = if (item.totalRm > 0) "${item.totalRm.toInt()}" else "0",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.totalRm > 0) AccentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun vehicleAgeAccentColor(category: VehicleAgeCategory): Color = when (category) {
    VehicleAgeCategory.NEW -> SemanticSuccess
    VehicleAgeCategory.MID_AGE -> AccentPrimary
    VehicleAgeCategory.OLDER -> SemanticWarning
    VehicleAgeCategory.CLASSIC -> ClassicViolet
}
