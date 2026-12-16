package com.muzrc.myservis.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.myservis.BuildConfig
import com.muzrc.myservis.data.prefs.AppLanguage
import com.muzrc.myservis.data.prefs.ThemeMode
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.components.ModernCard
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.ModernPrimaryButton
import com.muzrc.myservis.ui.components.SectionHeader
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import com.muzrc.myservis.updater.ApkDownloadService
import com.muzrc.myservis.updater.DownloadState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val themeMode by vm.themeMode.collectAsState()
    val appLanguage by vm.appLanguage.collectAsState()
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. SUIS DWIBAHASA (DEFAULT ENGLISH)
        ModernCard(verticalSpacing = 10) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    strings.languageSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                strings.languageSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = appLanguage == AppLanguage.EN,
                    onClick = { vm.setAppLanguage(AppLanguage.EN) },
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            strings.languageEnglish,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = appLanguage == AppLanguage.MS,
                    onClick = { vm.setAppLanguage(AppLanguage.MS) },
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            strings.languageMalay,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. PENAMPILAN & TEMA
        ModernCard(verticalSpacing = 10) {
            SectionHeader(title = strings.appearanceSectionTitle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    ThemeMode.SYSTEM to strings.themeSystem,
                    ThemeMode.LIGHT to strings.themeLight,
                    ThemeMode.DARK to strings.themeDark
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { vm.setThemeMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        label = {
                            Text(
                                label,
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

        // 3. GOOGLE AI STUDIO (DINAMIK)
        ModernCard(verticalSpacing = 11) {
            SectionHeader(title = strings.aiStudioSectionTitle)
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text(strings.apiKeyLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = strings.toggleKeyDesc
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { vm.testApiKeyAndFetchModels(apiKeyInput) },
                enabled = !isTestingKey && apiKeyInput.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
            ) {
                if (isTestingKey) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        strings.testingApiKey,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        strings.testApiKeyBtn,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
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
                        } ?: selectedModelId.ifBlank { strings.selectAiModelPlaceholder },
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text(strings.selectedModelLabel(availableModels.size)) },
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
                                        Text(
                                            m.id,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
                    strings.aiStudioHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4. GOOGLE DRIVE SYNC (OPSYENAL - appDataFolder)
        ModernCard(verticalSpacing = 11) {
            SectionHeader(title = strings.driveSectionTitle)
            Text(
                strings.driveDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (driveEmail == null) {
                ModernOutlinedButton(
                    text = strings.connectDriveBtn,
                    onClick = { driveSignInLauncher.launch(vm.driveManager.getSignInIntent()) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            strings.connectedPrefix(driveEmail!!),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (lastSync > 0L) {
                            Text(
                                strings.lastSyncPrefix(FormatUtils.formatDate(lastSync, lang)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = { vm.signOutDrive() }) {
                        Text(strings.signOut, maxLines = 1, softWrap = false)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.autoSyncLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.size(8.dp))
                    Switch(checked = driveAutoSync, onCheckedChange = { vm.setDriveAutoSync(it) })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModernPrimaryButton(
                        text = strings.backup,
                        icon = Icons.Rounded.CloudUpload,
                        enabled = !isSyncingDrive,
                        onClick = { vm.uploadBackupToDrive() },
                        modifier = Modifier.weight(1f)
                    )
                    ModernOutlinedButton(
                        text = strings.restore,
                        icon = Icons.Rounded.CloudDownload,
                        enabled = !isSyncingDrive,
                        onClick = { vm.restoreBackupFromDrive() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. EKSPORT & BACKUP LOKAL (JSON / CSV)
        ModernCard(verticalSpacing = 11) {
            SectionHeader(title = strings.localBackupSectionTitle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernOutlinedButton(
                    text = strings.exportJsonBtn,
                    icon = Icons.Rounded.FileUpload,
                    onClick = {
                        vm.exportAllJson { f ->
                            FormatUtils.shareFile(context, f, "application/json", strings.shareJsonTitle)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ModernOutlinedButton(
                    text = strings.importJsonBtn,
                    icon = Icons.Rounded.FileDownload,
                    onClick = { importJsonLauncher.launch("application/json") },
                    modifier = Modifier.weight(1f)
                )
            }
            ModernOutlinedButton(
                text = strings.exportCsvBtn,
                icon = Icons.Rounded.Download,
                onClick = {
                    vm.exportAllCsv { f ->
                        FormatUtils.shareFile(context, f, "text/csv", strings.shareCsvTitle)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 6. KEMAS KINI MANUAL GITHUB (FOREGROUND SERVICE)
        ModernCard(verticalSpacing = 11) {
            SectionHeader(title = strings.appUpdateSectionTitle)
            Text(
                strings.currentVersionInfo(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { vm.checkForAppUpdate() },
                enabled = !isCheckingUpdate,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
            ) {
                if (isCheckingUpdate) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        strings.checkingGithub,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        strings.checkUpdateBtn,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            updateInfo?.let { info ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    if (info.isUpdateAvailable) strings.newVersionAvailable(info.versionName)
                    else strings.latestVersionLabel(info.versionName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(info.releaseNotes, style = MaterialTheme.typography.bodySmall)

                if (info.isUpdateAvailable) {
                    ModernPrimaryButton(
                        text = strings.downloadInstallBtn,
                        enabled = downloadState !is DownloadState.Downloading,
                        onClick = { vm.startApkDownload(info) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            when (val st = downloadState) {
                is DownloadState.Downloading -> {
                    Text(
                        strings.downloadingProgress(st.progress),
                        style = MaterialTheme.typography.labelMedium
                    )
                    val frac = (st.progress / 100f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (frac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
                is DownloadState.Completed -> {
                    ModernOutlinedButton(
                        text = strings.openApkInstallerBtn,
                        onClick = {
                            val f = File(st.apkPath)
                            if (f.exists()) {
                                runCatching { context.startActivity(ApkDownloadService.createInstallIntent(context, f)) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is DownloadState.Error -> {
                    Text(
                        strings.downloadErrorPrefix(st.message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                else -> {}
            }
        }

        // 7. KEBENARAN & PERINGATAN
        ModernCard(verticalSpacing = 11) {
            SectionHeader(title = strings.permissionsSectionTitle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernOutlinedButton(
                    text = strings.permissionsBtn,
                    icon = Icons.Rounded.Security,
                    onClick = { vm.reopenOnboarding() },
                    modifier = Modifier.weight(1f)
                )
                ModernOutlinedButton(
                    text = strings.checkNotifBtn,
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = { vm.testReminderNow() },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
