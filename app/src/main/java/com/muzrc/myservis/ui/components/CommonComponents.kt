package com.muzrc.myservis.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import com.muzrc.myservis.BuildConfig
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {
    private val displayDateFmt = SimpleDateFormat("dd MMM yyyy", Locale("ms", "MY"))
    private val shortDateFmt = SimpleDateFormat("dd/MM/yyyy", Locale("ms", "MY"))
    private val isoDateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val numberFmt = NumberFormat.getIntegerInstance(Locale.US)

    fun formatDate(millis: Long?): String =
        if (millis == null || millis <= 0L) "-" else displayDateFmt.format(Date(millis))

    fun formatShortDate(millis: Long?): String =
        if (millis == null || millis <= 0L) "-" else shortDateFmt.format(Date(millis))

    fun formatRm(amount: Double): String = String.format(Locale.US, "RM %.2f", amount)

    fun formatKm(km: Int): String = "${numberFmt.format(km)} km"

    fun parseIsoDate(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching { isoDateFmt.parse(iso.trim())?.time }.getOrNull()
    }

    fun addMonths(baseMillis: Long, months: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = baseMillis
            add(Calendar.MONTH, months)
        }.timeInMillis
    }

    fun daysUntil(targetMillis: Long): Long {
        val diff = targetMillis - System.currentTimeMillis()
        return if (diff >= 0) {
            TimeUnit.MILLISECONDS.toDays(diff + TimeUnit.HOURS.toMillis(12))
        } else {
            -TimeUnit.MILLISECONDS.toDays((-diff) + TimeUnit.HOURS.toMillis(12))
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    selectedMillis: Long?,
    onDateSelected: (Long?) -> Unit,
    allowClear: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = if (selectedMillis != null) FormatUtils.formatDate(selectedMillis) else "",
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        placeholder = { Text("Pilih tarikh") },
        trailingIcon = {
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = "Pilih tarikh",
                modifier = Modifier.clickable { showPicker = true }
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
    )

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = selectedMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onDateSelected(state.selectedDateMillis)
                    showPicker = false
                }) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                if (allowClear && selectedMillis != null) {
                    TextButton(onClick = {
                        onDateSelected(null)
                        showPicker = false
                    }) {
                        Text("Kosongkan")
                    }
                }
                TextButton(onClick = { showPicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
