package com.muzrc.myservis.ui.settings

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muzrc.myservis.BuildConfig
import com.muzrc.myservis.data.prefs.AppLanguage
import com.muzrc.myservis.data.prefs.ThemeMode
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.components.CollapsibleTonalCard
import com.muzrc.myservis.ui.components.FormatUtils
import com.muzrc.myservis.ui.components.GradientActionButton
import com.muzrc.myservis.ui.components.InfoHelpIconButton
import com.muzrc.myservis.ui.components.MinimalSwitchRow
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.SegmentedPillRow
import com.muzrc.myservis.ui.components.StatusPillBadge
import com.muzrc.myservis.ui.components.TonalDarkCard
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import com.muzrc.myservis.ui.theme.AccentPrimary
import com.muzrc.myservis.ui.theme.SemanticDanger
import com.muzrc.myservis.ui.theme.SemanticSuccess
import com.muzrc.myservis.ui.theme.SemanticWarning
import com.muzrc.myservis.updater.ApkDownloadService
import com.muzrc.myservis.updater.DownloadState
import java.io.File

private enum class BackupSectionTab {
    LOCAL,
    CLOUD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
    val pendingAutoInstallPath by ApkDownloadService.pendingAutoInstallPath.collectAsState()

    var apiKeyInput by remember { mutableStateOf(vm.prefs.geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var backupTab by remember { mutableStateOf(BackupSectionTab.LOCAL) }
    var permRefreshTick by remember { mutableIntStateOf(0) }

    val aiConfigured = apiKeyInput.isNotBlank() && selectedModelId.isNotBlank()
    var aiExpanded by remember(aiConfigured) { mutableStateOf(!aiConfigured) }

    // Refresh permission badge & safely consume pending auto-install on resume (avoids install freeze)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pendingAutoInstallPath, permRefreshTick) {
        val path = pendingAutoInstallPath ?: return@LaunchedEffect
        val apkFile = File(path)
        if (apkFile.exists() && context.packageManager.canRequestPackageInstalls()) {
            if (ApkDownloadService.consumePendingAutoInstall(path)) {
                ApkDownloadService.launchInstallerSafely(context, apkFile)
            }
        }
    }

    val grantedPermissionsCount = remember(permRefreshTick) {
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val cameraOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val alarmOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        } else true
        val installOk = context.packageManager.canRequestPackageInstalls()
        val batteryOk = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(context.packageName)
        listOf(notifOk, cameraOk, alarmOk, installOk, batteryOk).count { it }
    }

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. GROUPED LANGUAGE & APPEARANCE CARD
        TonalDarkCard(
            accentColor = AccentPrimary,
            contentPadding = PaddingValues(15.dp),
            verticalSpacing = 12.dp
        ) {
            // Language selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = AccentPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = strings.languageSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPillBadge(
                        text = if (appLanguage == AppLanguage.EN) "EN" else "BM",
                        accentColor = AccentPrimary
                    )
                }

                SegmentedPillRow(
                    options = listOf(AppLanguage.EN, AppLanguage.MS),
                    selectedOption = appLanguage,
                    labelFor = { item ->
                        if (item == AppLanguage.EN) strings.languageEnglish else strings.languageMalay
                    },
                    onOptionSelected = { vm.setAppLanguage(it) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.appearanceSectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SegmentedPillRow(
                    options = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK),
                    selectedOption = themeMode,
                    labelFor = { mode ->
                        when (mode) {
                            ThemeMode.SYSTEM -> strings.themeSystem
                            ThemeMode.LIGHT -> strings.themeLight
                            ThemeMode.DARK -> strings.themeDark
                        }
                    },
                    onOptionSelected = { vm.setThemeMode(it) }
                )
            }
        }

        // 2. GOOGLE AI STUDIO (BYOK - Auto-collapses when configured)
        CollapsibleTonalCard(
            title = strings.aiStudioSectionTitle,
            subtitle = if (aiConfigured) {
                availableModels.firstOrNull { it.id == selectedModelId }?.displayName ?: selectedModelId
            } else {
                strings.aiStudioHint
            },
            badgeText = if (aiConfigured) strings.badgeReady else strings.badgePending,
            badgeColor = if (aiConfigured) SemanticSuccess else SemanticWarning,
            accentColor = if (aiConfigured) SemanticSuccess else null,
            helpTitle = strings.helpByokTitle,
            helpBody = strings.helpByokBody,
            expanded = aiExpanded,
            onToggleExpand = { aiExpanded = !aiExpanded }
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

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
                            contentDescription = strings.toggleKeyDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            GradientActionButton(
                text = if (isTestingKey) strings.testingApiKey else strings.testApiKeyBtn,
                icon = Icons.Rounded.AutoAwesome,
                enabled = !isTestingKey && apiKeyInput.isNotBlank(),
                loading = isTestingKey,
                onClick = { vm.testApiKeyAndFetchModels(apiKeyInput) },
                modifier = Modifier.fillMaxWidth()
            )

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
            }
        }

        // 3. GROUPED BACKUP & EXPORT CARD (Local JSON/CSV | Google Drive Cloud)
        TonalDarkCard(
            accentColor = if (driveEmail != null) SemanticSuccess else null,
            contentPadding = PaddingValues(15.dp),
            verticalSpacing = 12.dp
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
                    Text(
                        text = strings.localBackupSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    InfoHelpIconButton(
                        title = strings.helpDriveAppDataTitle,
                        body = strings.helpDriveAppDataBody
                    )
                }
                Spacer(Modifier.size(8.dp))
                StatusPillBadge(
                    text = if (driveEmail != null) strings.badgeConnected else strings.badgeLocalOnly,
                    accentColor = if (driveEmail != null) SemanticSuccess else AccentPrimary
                )
            }

            SegmentedPillRow(
                options = listOf(BackupSectionTab.LOCAL, BackupSectionTab.CLOUD),
                selectedOption = backupTab,
                labelFor = { tab ->
                    if (tab == BackupSectionTab.LOCAL) strings.backupTabLocal else strings.backupTabCloud
                },
                onOptionSelected = { backupTab = it }
            )

            AnimatedVisibility(
                visible = backupTab == BackupSectionTab.LOCAL,
                enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            contentColor = AccentPrimary,
                            borderColor = AccentPrimary.copy(alpha = 0.45f),
                            modifier = Modifier.weight(1f)
                        )
                        ModernOutlinedButton(
                            text = strings.importJsonBtn,
                            icon = Icons.Rounded.FileDownload,
                            onClick = { importJsonLauncher.launch("application/json") },
                            contentColor = AccentPrimary,
                            borderColor = AccentPrimary.copy(alpha = 0.45f),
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
            }

            AnimatedVisibility(
                visible = backupTab == BackupSectionTab.CLOUD,
                enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (driveEmail == null) {
                        Text(
                            text = strings.driveDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ModernOutlinedButton(
                            text = strings.connectDriveBtn,
                            icon = Icons.Rounded.CloudUpload,
                            onClick = { driveSignInLauncher.launch(vm.driveManager.getSignInIntent()) },
                            contentColor = AccentPrimary,
                            borderColor = AccentPrimary.copy(alpha = 0.48f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.connectedPrefix(driveEmail!!),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (lastSync > 0L) {
                                    Text(
                                        text = strings.lastSyncPrefix(FormatUtils.formatDate(lastSync, lang)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(onClick = { vm.signOutDrive() }) {
                                Text(strings.signOut, color = SemanticDanger, maxLines = 1, softWrap = false)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        MinimalSwitchRow(
                            title = strings.autoSyncLabel,
                            checked = driveAutoSync,
                            onCheckedChange = { vm.setDriveAutoSync(it) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GradientActionButton(
                                text = strings.backup,
                                icon = Icons.Rounded.CloudUpload,
                                enabled = !isSyncingDrive,
                                loading = isSyncingDrive,
                                onClick = { vm.uploadBackupToDrive() },
                                modifier = Modifier.weight(1f)
                            )
                            ModernOutlinedButton(
                                text = strings.restore,
                                icon = Icons.Rounded.CloudDownload,
                                enabled = !isSyncingDrive,
                                onClick = { vm.restoreBackupFromDrive() },
                                contentColor = AccentPrimary,
                                borderColor = AccentPrimary.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. MANUAL APP UPDATES (GitHub Foreground Service + Screen-Off Safe + Auto-Install)
        val isDownloading = downloadState is DownloadState.Downloading
        val hasUpdate = updateInfo?.isUpdateAvailable == true
        val updateCardAccent = when {
            downloadState is DownloadState.Error -> SemanticDanger
            isDownloading -> AccentPrimary
            hasUpdate -> SemanticWarning
            updateInfo != null -> SemanticSuccess
            else -> null
        }

        TonalDarkCard(
            accentColor = updateCardAccent,
            contentPadding = PaddingValues(15.dp),
            verticalSpacing = 11.dp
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
                    Text(
                        text = strings.appUpdateSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    InfoHelpIconButton(
                        title = strings.helpBackgroundUpdateTitle,
                        body = strings.helpBackgroundUpdateBody
                    )
                }
                Spacer(Modifier.size(8.dp))
                when {
                    isDownloading -> StatusPillBadge(
                        text = strings.badgeLiveDownload,
                        accentColor = AccentPrimary,
                        pulsing = true
                    )
                    hasUpdate -> StatusPillBadge(
                        text = strings.badgeUpdateReady,
                        accentColor = SemanticWarning,
                        pulsing = true
                    )
                    updateInfo != null -> StatusPillBadge(
                        text = strings.badgeUpToDate,
                        accentColor = SemanticSuccess
                    )
                }
            }

            Text(
                text = strings.currentVersionInfo(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!hasUpdate) {
                GradientActionButton(
                    text = if (isCheckingUpdate) strings.checkingGithub else strings.checkUpdateBtn,
                    icon = Icons.Rounded.SystemUpdate,
                    enabled = !isCheckingUpdate && !isDownloading,
                    loading = isCheckingUpdate,
                    onClick = { vm.checkForAppUpdate() },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                ModernOutlinedButton(
                    text = if (isCheckingUpdate) strings.checkingGithub else strings.checkUpdateBtn,
                    icon = Icons.Rounded.SystemUpdate,
                    enabled = !isCheckingUpdate && !isDownloading,
                    onClick = { vm.checkForAppUpdate() },
                    contentColor = AccentPrimary,
                    borderColor = AccentPrimary.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            updateInfo?.let { info ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (info.isUpdateAvailable) {
                            strings.newVersionAvailable(info.versionName)
                        } else {
                            strings.latestVersionLabel(info.versionName)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (info.isUpdateAvailable) SemanticWarning else SemanticSuccess
                    )
                    Text(
                        text = info.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (info.isUpdateAvailable) {
                    GradientActionButton(
                        text = strings.downloadInstallBtn,
                        icon = Icons.Rounded.Download,
                        enabled = !isDownloading,
                        loading = isDownloading,
                        onClick = { vm.startApkDownload(info) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            when (val st = downloadState) {
                is DownloadState.Downloading -> {
                    Text(
                        text = strings.downloadingProgress(st.progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    val frac = (st.progress / 100f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (frac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(AccentPrimary, SemanticSuccess))
                                    )
                            )
                        }
                    }
                }
                is DownloadState.Completed -> {
                    ModernOutlinedButton(
                        text = strings.openApkInstallerBtn,
                        icon = Icons.Rounded.SystemUpdate,
                        onClick = {
                            val f = File(st.apkPath)
                            ApkDownloadService.launchInstallerSafely(context, f)
                        },
                        contentColor = SemanticSuccess,
                        borderColor = SemanticSuccess.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is DownloadState.Error -> {
                    Text(
                        text = strings.downloadErrorPrefix(st.message),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticDanger
                    )
                }
                else -> {}
            }
        }

        // 5. PERMISSIONS & REMINDERS CARD (Glanceable x/5 Ratio Badge + '?' Help)
        val allPermsOk = grantedPermissionsCount == 5
        TonalDarkCard(
            accentColor = if (allPermsOk) SemanticSuccess else SemanticWarning,
            contentPadding = PaddingValues(15.dp),
            verticalSpacing = 11.dp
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
                    Text(
                        text = strings.permissionsSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    InfoHelpIconButton(
                        title = strings.helpExactAlarmTitle,
                        body = strings.helpExactAlarmBody
                    )
                }
                Spacer(Modifier.size(8.dp))
                StatusPillBadge(
                    text = strings.permissionsRatioBadge(grantedPermissionsCount, 5),
                    accentColor = if (allPermsOk) SemanticSuccess else SemanticWarning
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernOutlinedButton(
                    text = strings.permissionsBtn,
                    icon = Icons.Rounded.Security,
                    onClick = { vm.reopenOnboarding() },
                    contentColor = if (allPermsOk) SemanticSuccess else SemanticWarning,
                    borderColor = (if (allPermsOk) SemanticSuccess else SemanticWarning).copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f)
                )
                ModernOutlinedButton(
                    text = strings.checkNotifBtn,
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = { vm.testReminderNow() },
                    contentColor = AccentPrimary,
                    borderColor = AccentPrimary.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
