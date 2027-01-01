package com.muzrc.myservis.ui.onboarding

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muzrc.myservis.ui.components.CollapsibleTonalCard
import com.muzrc.myservis.ui.components.GradientActionButton
import com.muzrc.myservis.ui.components.InfoHelpIconButton
import com.muzrc.myservis.ui.components.ModernOutlinedButton
import com.muzrc.myservis.ui.components.StatusPillBadge
import com.muzrc.myservis.ui.components.TonalDarkCard
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import com.muzrc.myservis.ui.theme.AccentPrimary
import com.muzrc.myservis.ui.theme.SemanticSuccess
import com.muzrc.myservis.ui.theme.SemanticWarning

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val runtimePermsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshTick++ }

    val notifGranted = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    val cameraGranted = remember(refreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    val exactAlarmGranted = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        } else true
    }

    val installGranted = remember(refreshTick) {
        context.packageManager.canRequestPackageInstalls()
    }

    val batteryIgnored = remember(refreshTick) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    val grantedCount = listOf(
        notifGranted,
        cameraGranted,
        exactAlarmGranted,
        installGranted,
        batteryIgnored
    ).count { it }
    val allGranted = grantedCount == 5

    // Auto-collapse permissions bar when all 5/5 are already granted
    var permsExpanded by remember(allGranted) { mutableStateOf(!allGranted) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Welcome Tonal Header Card
            TonalDarkCard(
                accentColor = if (allGranted) SemanticSuccess else AccentPrimary,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp),
                verticalSpacing = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        AccentPrimary.copy(alpha = 0.22f),
                                        SemanticSuccess.copy(alpha = 0.16f)
                                    )
                                )
                            )
                            .border(1.dp, AccentPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = AccentPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.welcomeTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPillBadge(
                            text = "${strings.permissionsRatioBadge(grantedCount, 5)} ${if (allGranted) strings.badgeReady else strings.badgePending}",
                            accentColor = if (allGranted) SemanticSuccess else SemanticWarning
                        )
                    }
                }
                Text(
                    text = strings.welcomeDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Grouped Permissions Card (auto-collapses into 1 bar when 5/5)
            CollapsibleTonalCard(
                title = strings.permissionsSummaryTitle,
                badgeText = strings.permissionsRatioBadge(grantedCount, 5),
                badgeColor = if (allGranted) SemanticSuccess else AccentPrimary,
                accentColor = if (allGranted) SemanticSuccess else null,
                expanded = permsExpanded,
                onToggleExpand = { permsExpanded = !permsExpanded }
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

                PermissionRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.permNotifTitle,
                    desc = strings.permNotifDesc,
                    granted = notifGranted,
                    allowLabel = strings.allow,
                    grantedDesc = strings.grantedDesc,
                    onRequest = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            runtimePermsLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                        }
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                PermissionRowItem(
                    icon = Icons.Rounded.CameraAlt,
                    title = strings.permCameraTitle,
                    desc = strings.permCameraDesc,
                    granted = cameraGranted,
                    allowLabel = strings.allow,
                    grantedDesc = strings.grantedDesc,
                    onRequest = {
                        runtimePermsLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                PermissionRowItem(
                    icon = Icons.Rounded.Alarm,
                    title = strings.permExactAlarmTitle,
                    desc = strings.permExactAlarmDesc,
                    granted = exactAlarmGranted,
                    allowLabel = strings.allow,
                    grantedDesc = strings.grantedDesc,
                    helpTitle = strings.helpExactAlarmTitle,
                    helpBody = strings.helpExactAlarmBody,
                    onRequest = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        }
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                PermissionRowItem(
                    icon = Icons.Rounded.SystemUpdate,
                    title = strings.permInstallTitle,
                    desc = strings.permInstallDesc,
                    granted = installGranted,
                    allowLabel = strings.allow,
                    grantedDesc = strings.grantedDesc,
                    onRequest = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                PermissionRowItem(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = strings.permBatteryTitle,
                    desc = strings.permBatteryDesc,
                    granted = batteryIgnored,
                    allowLabel = strings.allow,
                    grantedDesc = strings.grantedDesc,
                    helpTitle = strings.helpBackgroundUpdateTitle,
                    helpBody = strings.helpBackgroundUpdateBody,
                    onRequest = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }
                    }
                )
            }

            if (!notifGranted || !cameraGranted) {
                ModernOutlinedButton(
                    text = strings.requestNotifCameraBtn,
                    onClick = {
                        val perms = buildList {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            add(Manifest.permission.CAMERA)
                        }.toTypedArray()
                        runtimePermsLauncher.launch(perms)
                    },
                    contentColor = AccentPrimary,
                    borderColor = AccentPrimary.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            GradientActionButton(
                text = strings.startUsingAppBtn,
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PermissionRowItem(
    icon: ImageVector,
    title: String,
    desc: String,
    granted: Boolean,
    allowLabel: String,
    grantedDesc: String,
    helpTitle: String? = null,
    helpBody: String? = null,
    onRequest: () -> Unit
) {
    val accent = if (granted) SemanticSuccess else AccentPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!helpTitle.isNullOrBlank() && !helpBody.isNullOrBlank()) {
                    InfoHelpIconButton(title = helpTitle, body = helpBody)
                }
            }
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = grantedDesc,
                tint = SemanticSuccess,
                modifier = Modifier.size(24.dp)
            )
        } else {
            ModernOutlinedButton(
                text = allowLabel,
                onClick = onRequest,
                contentColor = AccentPrimary,
                borderColor = AccentPrimary.copy(alpha = 0.5f)
            )
        }
    }
}
