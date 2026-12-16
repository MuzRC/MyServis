package com.muzrc.myservis.ui.records

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.muzrc.myservis.BuildConfig
import com.muzrc.myservis.data.local.BeltSubCategory
import com.muzrc.myservis.data.local.ServiceCategory
import com.muzrc.myservis.data.local.ServiceRecordEntity
import com.muzrc.myservis.data.local.ServiceTemplates
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.data.prefs.AppLanguage
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.DatePickerField
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.components.ModernCard
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.ModernPrimaryButton
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private enum class CalcTarget {
    PARTS,
    LABOR,
    TOTAL
}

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

private fun formatDecimalInput(value: Double): String {
    if (value <= 0.0) return ""
    val rounded = (value * 100.0).roundToLong() / 100.0
    return if (abs(rounded - rounded.toLong().toDouble()) < 0.0001) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded)
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !hasDot -> {
                sb.append('.')
                hasDot = true
            }
        }
    }
    return sb.toString()
}

private fun detectBeltsFromNotes(notes: String): Set<BeltSubCategory> {
    if (notes.isBlank()) return emptySet()
    val tokens = notes.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
    return BeltSubCategory.entries.filter { belt ->
        tokens.any { tok ->
            tok.equals(belt.labelMs, ignoreCase = true) || tok.equals(belt.labelEn, ignoreCase = true)
        }
    }.toSet()
}

private fun toggleBeltInNotes(
    currentNotes: String,
    belt: BeltSubCategory,
    isAdding: Boolean,
    lang: AppLanguage
): String {
    val tokens = currentNotes.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toMutableList()

    if (isAdding) {
        val exists = tokens.any {
            it.equals(belt.labelMs, ignoreCase = true) || it.equals(belt.labelEn, ignoreCase = true)
        }
        if (!exists) {
            tokens.add(belt.localizedLabel(lang))
        }
    } else {
        tokens.removeAll {
            it.equals(belt.labelMs, ignoreCase = true) || it.equals(belt.labelEn, ignoreCase = true)
        }
    }
    return tokens.joinToString(", ")
}

private fun evaluateMathExpression(rawExpression: String): Double? {
    val cleaned = rawExpression
        .replace(" ", "")
        .replace("×", "*")
        .replace("÷", "/")
        .trimEnd('+', '-', '*', '/', '.')
    if (cleaned.isEmpty()) return null

    var index = 0
    val len = cleaned.length

    fun parseNumber(): Double? {
        val start = index
        var hasDot = false
        while (index < len && (cleaned[index].isDigit() || (cleaned[index] == '.' && !hasDot))) {
            if (cleaned[index] == '.') hasDot = true
            index++
        }
        if (start == index) return null
        return cleaned.substring(start, index).toDoubleOrNull()
    }

    fun parseFactor(): Double? {
        if (index >= len) return null
        return when (cleaned[index]) {
            '+' -> {
                index++
                parseFactor()
            }
            '-' -> {
                index++
                parseFactor()?.let { -it }
            }
            else -> parseNumber()
        }
    }

    fun parseTerm(): Double? {
        var left = parseFactor() ?: return null
        while (index < len && (cleaned[index] == '*' || cleaned[index] == '/')) {
            val op = cleaned[index++]
            val right = parseFactor() ?: return null
            left = if (op == '*') {
                left * right
            } else {
                if (abs(right) < 1e-9) return null
                left / right
            }
        }
        return left
    }

    fun parseExpr(): Double? {
        var left = parseTerm() ?: return null
        while (index < len && (cleaned[index] == '+' || cleaned[index] == '-')) {
            val op = cleaned[index++]
            val right = parseTerm() ?: return null
            left = if (op == '+') left + right else left - right
        }
        return left
    }

    val value = parseExpr() ?: return null
    if (index != len || value.isNaN() || value.isInfinite()) return null
    return (value * 100.0).roundToLong() / 100.0
}

@Composable
fun RecordsScreen(
    vm: MainViewModel,
    onAddVehicle: () -> Unit,
    onOpenNewRecord: (Long?) -> Unit,
    onEditRecord: (ServiceRecordEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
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
                        strings.vehicleEmptyDescRecords,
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
            val cat = ServiceCategory.fromNameOrLabel(r.category)
            val matchQuery = q.isEmpty() ||
                r.title.contains(q, true) ||
                r.workshopName.contains(q, true) ||
                r.notes.contains(q, true) ||
                cat.label.contains(q, true) ||
                cat.labelEn.contains(q, true)
            matchYear && matchQuery
        }
    }

    val filteredTotal = remember(filtered) { filtered.sumOf { it.costRm } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onOpenNewRecord(activeVehicle.id) },
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addServiceBtn)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        strings.searchRecordsPlaceholder,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.clear)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(strings.allYears, maxLines = 1, softWrap = false) }
                    )
                    availableYears.forEach { yr ->
                        FilterChip(
                            selected = filterYear == yr,
                            onClick = { filterYear = if (filterYear == yr) null else yr },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text("$yr", maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    strings.recordsCountHeader(activeVehicle.name, filtered.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    strings.totalPrefix(FormatUtils.formatRm(filteredTotal)),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        strings.noRecordsForVehicle(activeVehicle.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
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
                    item { Spacer(Modifier.height(78.dp)) }
                }
            }
        }
    }

    if (deleteCandidate != null) {
        val target = deleteCandidate!!
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text(strings.deleteRecordTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteRecordMessage(target.title)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteServiceRecord(target)
                    deleteCandidate = null
                }) { Text(strings.delete, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(strings.cancel) }
            }
        )
    }

    if (previewImagePath != null) {
        Dialog(
            onDismissRequest = { previewImagePath = null },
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
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.savedReceiptTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { previewImagePath = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                        }
                    }
                    AsyncImage(
                        model = File(previewImagePath!!),
                        contentDescription = strings.savedReceiptTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(480.dp)
                            .clip(RoundedCornerShape(14.dp))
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
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val catLabel = ServiceCategory.fromNameOrLabel(record.category).localizedLabel(lang)

    ModernCard(contentPadding = PaddingValues(14.dp), verticalSpacing = 8) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    record.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$vehicleLabel • ${FormatUtils.formatDate(record.serviceDateMillis, lang)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.size(8.dp))
            Text(
                FormatUtils.formatRm(record.costRm),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )
        }

        if (record.partsCostRm > 0.0 || record.laborCostRm > 0.0) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.partsLaborInline(
                        FormatUtils.formatRm(record.partsCostRm),
                        FormatUtils.formatRm(record.laborCostRm)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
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
                    catLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            if (record.odometerKm > 0) {
                Text(
                    FormatUtils.formatKm(record.odometerKm),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (record.workshopName.isNotBlank()) {
                Text(
                    "• ${record.workshopName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (record.notes.isNotBlank()) {
            Text(
                record.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (record.nextServiceDateMillis != null || record.nextServiceOdometerKm != null) {
            val nextInfo = buildList {
                record.nextServiceDateMillis?.let { add(FormatUtils.formatShortDate(it, lang)) }
                record.nextServiceOdometerKm?.let { add(FormatUtils.formatKm(it)) }
            }.joinToString(" / ")
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    strings.nextServicePrefix(nextInfo),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!record.receiptImagePath.isNullOrBlank() && File(record.receiptImagePath).exists()) {
                TextButton(
                    onClick = onViewReceipt,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.viewReceiptBtn, maxLines = 1, softWrap = false)
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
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
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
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
    var partsCostText by remember(editingRecord?.id) {
        mutableStateOf(formatDecimalInput(editingRecord?.partsCostRm ?: 0.0))
    }
    var laborCostText by remember(editingRecord?.id) {
        mutableStateOf(formatDecimalInput(editingRecord?.laborCostRm ?: 0.0))
    }
    var costText by remember(editingRecord?.id) {
        mutableStateOf(formatDecimalInput(editingRecord?.costRm ?: 0.0))
    }
    var workshop by remember(editingRecord?.id) { mutableStateOf(editingRecord?.workshopName ?: "") }
    var notes by remember(editingRecord?.id) { mutableStateOf(editingRecord?.notes ?: "") }
    var selectedBelts by remember(editingRecord?.id) {
        mutableStateOf(detectBeltsFromNotes(editingRecord?.notes ?: ""))
    }
    var receiptPath by remember(editingRecord?.id) { mutableStateOf(editingRecord?.receiptImagePath) }

    var calcTarget by remember { mutableStateOf<CalcTarget?>(null) }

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

    fun syncTotalFromPartsLabor(newParts: String, newLabor: String) {
        val p = newParts.toDoubleOrNull() ?: 0.0
        val l = newLabor.toDoubleOrNull() ?: 0.0
        val sum = p + l
        costText = if (sum > 0.0) formatDecimalInput(sum) else ""
    }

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
                    if (data.partsCostRm > 0.0 || data.laborCostRm > 0.0) {
                        partsCostText = formatDecimalInput(data.partsCostRm)
                        laborCostText = formatDecimalInput(data.laborCostRm)
                        val resolvedTotal = if (data.costRm > 0.0) data.costRm else (data.partsCostRm + data.laborCostRm)
                        costText = formatDecimalInput(resolvedTotal)
                    } else if (data.costRm > 0.0) {
                        costText = formatDecimalInput(data.costRm)
                    }
                    if (data.odometerKm > 0) odometerText = data.odometerKm.toString()
                    if (data.workshopName.isNotBlank()) workshop = data.workshopName
                    if (data.notes.isNotBlank()) {
                        notes = data.notes
                        if (extractedCat == ServiceCategory.TIMING_BELT) {
                            selectedBelts = detectBeltsFromNotes(data.notes)
                        }
                    }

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
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editingRecord == null) strings.newRecordTitle else strings.editRecordTitle,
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

                // Butang Imbas Resit AI
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                strings.aiReceiptExtractorTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (isScanningAi) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(strings.analyzingReceipt, style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModernOutlinedButton(
                                    text = strings.cameraAiBtn,
                                    icon = Icons.Rounded.CameraAlt,
                                    onClick = {
                                        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                        val f = File(dir, "cam_${System.currentTimeMillis()}.jpg")
                                        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", f)
                                        tempCameraUri = uri
                                        cameraAiLauncher.launch(uri)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                ModernOutlinedButton(
                                    text = strings.galleryAiBtn,
                                    icon = Icons.Rounded.PhotoLibrary,
                                    onClick = { galleryAiLauncher.launch("image/*") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (!receiptPath.isNullOrBlank()) {
                            Text(
                                strings.receiptAttachedMsg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Templat Servis Pantas (termasuk Timing Belt)
                Text(
                    strings.quickTemplatesLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ServiceTemplates.list.forEach { tpl ->
                        AssistChip(
                            onClick = {
                                title = tpl.localizedTitle(lang)
                                category = tpl.category
                                if (tpl.category == ServiceCategory.TIMING_BELT) {
                                    if (selectedBelts.isEmpty()) {
                                        selectedBelts = setOf(BeltSubCategory.TIMING_BELT)
                                        if (notes.isBlank()) {
                                            notes = BeltSubCategory.TIMING_BELT.localizedLabel(lang)
                                        }
                                    }
                                } else if (notes.isBlank()) {
                                    notes = tpl.localizedNotes(lang)
                                }
                                applyCategorySchedule(tpl.category, selectedVehicle)
                            },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text(tpl.localizedName(lang), maxLines = 1, softWrap = false) }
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
                        shape = RoundedCornerShape(14.dp),
                        label = { Text(strings.vehicleFieldLabel) },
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
                    label = { Text(strings.serviceTitleLabel) },
                    placeholder = { Text(strings.serviceTitlePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Kategori
                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category.localizedLabel(lang),
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text(strings.categoryFieldLabel) },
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
                                text = { Text(cat.localizedLabel(lang)) },
                                onClick = {
                                    category = cat
                                    categoryMenuExpanded = false
                                    applyCategorySchedule(cat, selectedVehicle)
                                }
                            )
                        }
                    }
                }

                // Sub-Kategori Belting (apabila Timing Belt & Belting dipilih)
                if (category == ServiceCategory.TIMING_BELT) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    strings.beltSubCategoriesTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    strings.beltSubCategoriesHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val beltRows = remember { BeltSubCategory.entries.chunked(2) }
                            beltRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { belt ->
                                        val isPicked = belt in selectedBelts
                                        Surface(
                                            onClick = {
                                                val adding = !isPicked
                                                selectedBelts = if (adding) {
                                                    selectedBelts + belt
                                                } else {
                                                    selectedBelts - belt
                                                }
                                                notes = toggleBeltInNotes(notes, belt, adding, lang)
                                            },
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (isPicked) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                width = if (isPicked) 1.4.dp else 1.dp,
                                                color = if (isPicked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 9.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                if (isPicked) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                                Text(
                                                    text = belt.localizedLabel(lang),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isPicked) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Tarikh Servis (sokong rekod lampau / backdated)
                DatePickerField(
                    label = strings.serviceDateLabel,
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

                // Pecahan Harga Part & Kos Upah (dengan butang Kalkulator)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = partsCostText,
                        onValueChange = {
                            val clean = sanitizeDecimalInput(it)
                            partsCostText = clean
                            syncTotalFromPartsLabor(clean, laborCostText)
                        },
                        label = {
                            Text(
                                strings.partsCostRmLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.Calculate,
                                contentDescription = strings.openCalculatorDesc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { calcTarget = CalcTarget.PARTS }
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = laborCostText,
                        onValueChange = {
                            val clean = sanitizeDecimalInput(it)
                            laborCostText = clean
                            syncTotalFromPartsLabor(partsCostText, clean)
                        },
                        label = {
                            Text(
                                strings.laborCostRmLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.Calculate,
                                contentDescription = strings.openCalculatorDesc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { calcTarget = CalcTarget.LABOR }
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Jumlah Kos (auto-kira daripada Part + Upah, atau isi terus dengan Kalkulator) & Odometer
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = sanitizeDecimalInput(it) },
                        label = {
                            Text(
                                strings.costRmLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.Calculate,
                                contentDescription = strings.openCalculatorDesc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { calcTarget = CalcTarget.TOTAL }
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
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
                        label = {
                            Text(
                                strings.odometerKmLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = workshop,
                    onValueChange = { workshop = it },
                    label = { Text(strings.workshopLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                        if (category == ServiceCategory.TIMING_BELT) {
                            selectedBelts = detectBeltsFromNotes(it)
                        }
                    },
                    label = { Text(strings.notesLabel) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Suis Jadual Peringatan Seterusnya
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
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
                                strings.scheduleNextTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                strings.scheduleNextSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.size(8.dp))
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
                        label = strings.nextServiceDateLabel,
                        selectedMillis = nextDateMillis,
                        onDateSelected = { nextDateMillis = it },
                        allowClear = true
                    )

                    if (categoryUsesMileage || nextOdoText.isNotBlank()) {
                        OutlinedTextField(
                            value = nextOdoText,
                            onValueChange = { nextOdoText = it.filter(Char::isDigit) },
                            label = { Text(strings.nextMileageLabel) },
                            placeholder = { Text(strings.nextMileagePlaceholder) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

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
                            val cleanTitle = title.trim().ifBlank { category.localizedLabel(lang) }
                            val partsVal = (partsCostText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val laborVal = (laborCostText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val explicitTotal = (costText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val finalTotal = if (explicitTotal > 0.0) explicitTotal else (partsVal + laborVal)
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
                                costRm = finalTotal,
                                partsCostRm = partsVal,
                                laborCostRm = laborVal,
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
                    )
                }
            }
        }
    }

    val activeCalcTarget = calcTarget
    if (activeCalcTarget != null) {
        val targetLabel = when (activeCalcTarget) {
            CalcTarget.PARTS -> strings.partsCostRmLabel
            CalcTarget.LABOR -> strings.laborCostRmLabel
            CalcTarget.TOTAL -> strings.totalCostAutoLabel
        }
        val initialExpr = when (activeCalcTarget) {
            CalcTarget.PARTS -> partsCostText
            CalcTarget.LABOR -> laborCostText
            CalcTarget.TOTAL -> costText
        }
        CalculatorDialog(
            targetLabel = targetLabel,
            initialExpression = initialExpr,
            onDismiss = { calcTarget = null },
            onConfirm = { resultValue ->
                val formatted = formatDecimalInput(resultValue)
                when (activeCalcTarget) {
                    CalcTarget.PARTS -> {
                        partsCostText = formatted
                        syncTotalFromPartsLabor(formatted, laborCostText)
                    }
                    CalcTarget.LABOR -> {
                        laborCostText = formatted
                        syncTotalFromPartsLabor(partsCostText, formatted)
                    }
                    CalcTarget.TOTAL -> {
                        costText = formatted
                    }
                }
                calcTarget = null
            }
        )
    }
}

@Composable
private fun CalculatorDialog(
    targetLabel: String,
    initialExpression: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val strings = LocalAppStrings.current
    var expression by remember { mutableStateOf(initialExpression) }
    val evaluated = remember(expression) { evaluateMathExpression(expression) }

    fun appendToken(token: String) {
        val ops = setOf('+', '-', '×', '÷')
        if (token.length == 1 && token[0] in ops) {
            val opChar = token[0]
            if (expression.isEmpty()) {
                if (opChar == '-') expression = "-"
                return
            }
            val last = expression.last()
            expression = if (last in ops) {
                expression.dropLast(1) + opChar
            } else {
                expression + opChar
            }
            return
        }
        if (token == ".") {
            val lastSegment = expression.takeLastWhile { it !in ops }
            if ('.' in lastSegment) return
            expression += if (lastSegment.isEmpty()) "0." else "."
            return
        }
        expression += token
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
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            strings.calculatorTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            targetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                // Paparan hasil kiraan
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = expression.ifBlank { "0" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = evaluated?.let { FormatUtils.formatRm(it) } ?: "RM 0.00",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Pad kekunci kalkulator
                val keyRows = listOf(
                    listOf("C", "DEL", "÷", "×"),
                    listOf("7", "8", "9", "-"),
                    listOf("4", "5", "6", "+"),
                    listOf("1", "2", "3", "="),
                    listOf("0", "00", ".")
                )

                keyRows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            val isOperator = key in setOf("+", "-", "×", "÷")
                            val isEquals = key == "="
                            val isClear = key == "C" || key == "DEL"
                            val keyWeight = if (key == "0" && rowKeys.size == 3) 2f else 1f

                            val bgColor = when {
                                isEquals -> MaterialTheme.colorScheme.primary
                                isOperator -> MaterialTheme.colorScheme.primaryContainer
                                isClear -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            }
                            val fgColor = when {
                                isEquals -> MaterialTheme.colorScheme.onPrimary
                                isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
                                isClear -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Surface(
                                onClick = {
                                    when (key) {
                                        "C" -> expression = ""
                                        "DEL" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                        "=" -> evaluated?.let { expression = formatDecimalInput(it).ifBlank { "0" } }
                                        else -> appendToken(key)
                                    }
                                },
                                shape = RoundedCornerShape(13.dp),
                                color = bgColor,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(keyWeight)
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(
                                            Icons.Rounded.Backspace,
                                            contentDescription = strings.clear,
                                            tint = fgColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = fgColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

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
                        text = strings.useTotalBtn,
                        enabled = evaluated != null && evaluated >= 0.0,
                        onClick = {
                            evaluated?.takeIf { it >= 0.0 }?.let { onConfirm(it) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
