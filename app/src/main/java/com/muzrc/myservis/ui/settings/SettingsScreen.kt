package com.muzrc.myservis.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.muzrc.myservis.BuildConfig
import com.muzrc.myservis.data.prefs.ThemeMode
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.updater.ApkDownloadService
import com.muzrc.myservis.updater.DownloadState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val themeMode by vm.themeMode.collectAsState()
    val availableModels by vm.availableModels.collectAsState()
    val selectedModelId by vm.selectedModelId.collectAsState()
    val isTestingKey by vm.isTestingKey.collectAsState()

    val driveEmail by vm.driveAccountEmail.collectAsState()
    val driveAutoSync by vm.driveAutoSync.collectAsState()
    val isSyncingDrive by vm.isSyncingDrive.collectAsState()
    val lastSync by vm.lastDriveSyncMillis.collectAsState()

    val isCheckingUpdate by vm.isCheckingUpdate.collectAsState()
    val updateInfo by vm.updateInfo.collectAsState()
    val downloadState by ApkDownloadService.state.collectAsState()

    var apiKeyInput by remember { mutableStateOf(vm.prefs.geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }

    val driveSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.refreshDriveAccount()
        } else {
            vm.refreshDriveAccount()
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.importJsonBackup(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. TEMA
        SettingsSectionCard("Penampilan & Tema") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = themeMode == ThemeMode.SYSTEM,
                    onClick = { vm.setThemeMode(ThemeMode.SYSTEM) },
                    label = { Text("Sistem") }
                )
                FilterChip(
                    selected = themeMode == ThemeMode.LIGHT,
                    onClick = { vm.setThemeMode(ThemeMode.LIGHT) },
                    label = { Text("Cerah") }
                )
                FilterChip(
                    selected = themeMode == ThemeMode.DARK,
                    onClick = { vm.setThemeMode(ThemeMode.DARK) },
                    label = { Text("Gelap") }
                )
            }
        }

        // 2. GOOGLE AI STUDIO (DINAMIK)
        SettingsSectionCard("Google AI Studio (Pengekstrak Resit)") {
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("API Key Google AI Studio") },
                singleLine = true,
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Tunjuk Key"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { vm.testApiKeyAndFetchModels(apiKeyInput) },
                enabled = !isTestingKey && apiKeyInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isTestingKey) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                    Text("Menguji Key & Muat Turun Model...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Uji API Key & Muat Turun Senarai Model")
                }
            }

            if (availableModels.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = modelMenuExpanded,
                    onExpandedChange = { modelMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = availableModels.firstOrNull { it.id == selectedModelId }?.let {
                            "${it.displayName} (${it.id})"
                        } ?: selectedModelId.ifBlank { "Pilih model AI" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Model AI Dipilih (${availableModels.size} tersedia)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = modelMenuExpanded,
                        onDismissRequest = { modelMenuExpanded = false }
                    ) {
                        availableModels.forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(m.displayName, fontWeight = FontWeight.SemiBold)
                                        Text(m.id, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                },
                                onClick = {
                                    vm.selectGeminiModel(m.id)
                                    modelMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            } else {
                Text(
                    "Masukkan API Key & tekan butang di atas untuk memuat turun semua model Gemini yang tersedia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. GOOGLE DRIVE SYNC (OPSYENAL - appDataFolder)
        SettingsSectionCard("Sync Cloud Google Drive (Opsyenal)") {
            Text(
                "Fail backup disimpan dalam ruang khas aplikasi (appDataFolder) Google Drive anda. Fungsi ini pilihan — semua data tetap disimpan kekal di telefon.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (driveEmail == null) {
                OutlinedButton(
                    onClick = { driveSignInLauncher.launch(vm.driveManager.getSignInIntent()) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sambung Akaun Google Drive")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Disambung: $driveEmail", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (lastSync > 0L) {
                            Text("Sync terakhir: ${FormatUtils.formatDate(lastSync)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { vm.signOutDrive() }) { Text("Keluar") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Sync selepas setiap rekod", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = driveAutoSync, onCheckedChange = { vm.setDriveAutoSync(it) })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.uploadBackupToDrive() },
                        enabled = !isSyncingDrive,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Backup")
                    }
                    OutlinedButton(
                        onClick = { vm.restoreBackupFromDrive() },
                        enabled = !isSyncingDrive,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Pulih")
                    }
                }
            }
        }

        // 4. EKSPORT & BACKUP LOKAL (JSON / CSV)
        SettingsSectionCard("Backup & Eksport Lokal") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        vm.exportAllJson { f ->
                            FormatUtils.shareFile(context, f, "application/json", "Simpan Backup JSON MyServis")
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Eksport JSON")
                }
                OutlinedButton(
                    onClick = { importJsonLauncher.launch("application/json") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Import JSON")
                }
            }
            OutlinedButton(
                onClick = {
                    vm.exportAllCsv { f ->
                        FormatUtils.shareFile(context, f, "text/csv", "Eksport Rekod Servis (CSV / Excel)")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Eksport Semua Rekod ke CSV (Excel)")
            }
        }

        // 5. KEMAS KINI MANUAL GITHUB (FOREGROUND SERVICE)
        SettingsSectionCard("Kemas Kini Aplikasi (GitHub)") {
            Text(
                "Versi Semasa: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Repo: MuzRC/MyServis",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { vm.checkForAppUpdate() },
                enabled = !isCheckingUpdate,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isCheckingUpdate) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                    Text("Menyemak GitHub...")
                } else {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Semak Kemas Kini")
                }
            }

            updateInfo?.let { info ->
                HorizontalDivider()
                Text(
                    if (info.isUpdateAvailable) "Versi Baharu Tersedia: v${info.versionName}"
                    else "Versi Terkini: v${info.versionName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(info.releaseNotes, style = MaterialTheme.typography.bodySmall)

                if (info.isUpdateAvailable) {
                    Button(
                        onClick = { vm.startApkDownload(info) },
                        enabled = downloadState !is DownloadState.Downloading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Muat Turun & Pasang (Latar Belakang)")
                    }
                }
            }

            when (val st = downloadState) {
                is DownloadState.Downloading -> {
                    Text(
                        "Memuat turun... ${st.progress}% (boleh matikan skrin)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    LinearProgressIndicator(
                        progress = { st.progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is DownloadState.Completed -> {
                    OutlinedButton(
                        onClick = {
                            val f = File(st.apkPath)
                            if (f.exists()) {
                                runCatching { context.startActivity(ApkDownloadService.createInstallIntent(context, f)) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buka Pemasangan APK")
                    }
                }
                is DownloadState.Error -> {
                    Text("Ralat muat turun: ${st.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                else -> {}
            }
        }

        // 6. KEBENARAN & PERINGATAN
        SettingsSectionCard("Kebenaran & Peringatan") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { vm.reopenOnboarding() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Kebenaran")
                }
                OutlinedButton(
                    onClick = { vm.testReminderNow() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Semak Notif")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
