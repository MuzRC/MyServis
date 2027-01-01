package com.muzrc.myservis

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.myservis.data.local.ServiceRecordEntity
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.PendingNotificationAction
import com.muzrc.myservis.ui.dashboard.DashboardScreen
import com.muzrc.myservis.ui.i18n.LocalAppStrings
import com.muzrc.myservis.ui.onboarding.OnboardingScreen
import com.muzrc.myservis.ui.records.RecordsScreen
import com.muzrc.myservis.ui.records.ServiceRecordFormDialog
import com.muzrc.myservis.ui.settings.SettingsScreen
import com.muzrc.myservis.ui.theme.AccentPrimary
import com.muzrc.myservis.ui.theme.LocalIsDarkTheme
import com.muzrc.myservis.ui.theme.MyServisTheme
import com.muzrc.myservis.ui.theme.SemanticSuccess
import com.muzrc.myservis.ui.vehicles.VehicleFormDialog
import com.muzrc.myservis.ui.vehicles.VehicleServiceInfoDialog
import com.muzrc.myservis.worker.ReminderNotificationHelper

private data class NavTab(val title: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)

        setContent {
            val themeMode by vm.themeMode.collectAsState()
            val appLanguage by vm.appLanguage.collectAsState()
            val onboardingDone by vm.onboardingDone.collectAsState()

            MyServisTheme(themeMode = themeMode, appLanguage = appLanguage) {
                if (!onboardingDone) {
                    OnboardingScreen(onFinish = { vm.completeOnboarding() })
                } else {
                    MyServisMainShell(vm = vm)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(ReminderNotificationHelper.EXTRA_FROM_NOTIFICATION, false)) {
            val type = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TYPE) ?: ReminderNotificationHelper.TYPE_SERVICE
            val vehicleId = intent.getLongExtra(ReminderNotificationHelper.EXTRA_VEHICLE_ID, -1L)
            val recordId = intent.getLongExtra(ReminderNotificationHelper.EXTRA_RECORD_ID, -1L)
            val notifId = intent.getIntExtra(ReminderNotificationHelper.EXTRA_NOTIF_ID, -1)

            vm.setPendingNotificationAction(
                PendingNotificationAction(
                    type = type,
                    vehicleId = vehicleId,
                    recordId = recordId,
                    notifId = notifId
                )
            )
            intent.removeExtra(ReminderNotificationHelper.EXTRA_FROM_NOTIFICATION)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyServisMainShell(vm: MainViewModel) {
    val strings = LocalAppStrings.current
    val tabs = remember(strings) {
        listOf(
            NavTab(strings.tabHome, Icons.Rounded.Dashboard),
            NavTab(strings.tabRecords, Icons.Rounded.History),
            NavTab(strings.tabSettings, Icons.Rounded.Settings)
        )
    }

    var currentTab by remember { mutableIntStateOf(0) }
    val vehicles by vm.vehicles.collectAsState()
    val selectedVehicleId by vm.selectedVehicleId.collectAsState()
    val pendingNotif by vm.pendingNotifAction.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeVehicle = remember(vehicles, selectedVehicleId) {
        vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.firstOrNull()
    }

    LaunchedEffect(activeVehicle?.id, selectedVehicleId) {
        if (activeVehicle != null && activeVehicle.id != selectedVehicleId) {
            vm.selectVehicle(activeVehicle.id)
        }
    }

    // State borang Rekod Servis
    var showRecordForm by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<ServiceRecordEntity?>(null) }
    var recordFormVehicleId by remember { mutableStateOf<Long?>(null) }
    var recordFormBanner by remember { mutableStateOf<String?>(null) }
    var recordFormNotifId by remember { mutableStateOf<Int?>(null) }
    var recordFormSourceId by remember { mutableStateOf<Long?>(null) }

    // State borang Kenderaan (3 medan asas)
    var showVehicleForm by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }

    // State borang Info Servis & Dokumen (Odometer, Selang, Roadtax, Insurans)
    var showServiceInfoForm by remember { mutableStateOf(false) }
    var serviceInfoVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var serviceInfoBanner by remember { mutableStateOf<String?>(null) }
    var serviceInfoNotifId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Buka borang automatik apabila pengguna tekan "Sudah / Done" pada notifikasi
    LaunchedEffect(pendingNotif, vehicles, strings) {
        val action = pendingNotif ?: return@LaunchedEffect
        if (vehicles.isEmpty()) return@LaunchedEffect

        when (action.type) {
            ReminderNotificationHelper.TYPE_SERVICE -> {
                currentTab = 0
                editingRecord = null
                recordFormVehicleId = action.vehicleId
                recordFormBanner = strings.notifBannerService
                recordFormNotifId = action.notifId
                recordFormSourceId = action.recordId
                showRecordForm = true
            }
            ReminderNotificationHelper.TYPE_ROADTAX, ReminderNotificationHelper.TYPE_INSURANCE -> {
                val targetVehicle = vehicles.firstOrNull { it.id == action.vehicleId }
                if (targetVehicle != null) {
                    val label = if (action.type == ReminderNotificationHelper.TYPE_ROADTAX) {
                        strings.roadtaxWord
                    } else {
                        strings.insuranceWord
                    }
                    currentTab = 0
                    serviceInfoVehicle = targetVehicle
                    serviceInfoBanner = strings.notifBannerDoc(label)
                    serviceInfoNotifId = action.notifId
                    showServiceInfoForm = true
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(AccentPrimary, SemanticSuccess)
                                        )
                                    )
                            )
                            Text(
                                text = when (currentTab) {
                                    0 -> strings.topBarHome
                                    1 -> strings.topBarRecords
                                    else -> strings.topBarSettings
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
                if ((currentTab == 0 || currentTab == 1) && vehicles.isNotEmpty()) {
                    VehicleTopTabBar(
                        vehicles = vehicles,
                        activeVehicleId = activeVehicle?.id,
                        addLabel = strings.add,
                        onSelectVehicle = { vm.selectVehicle(it) },
                        onAddVehicle = {
                            editingVehicle = null
                            showVehicleForm = true
                        }
                    )
                } else {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    val primaryAccent = MaterialTheme.colorScheme.primary
                    tabs.forEachIndexed { idx, tab ->
                        NavigationBarItem(
                            selected = currentTab == idx,
                            onClick = { currentTab = idx },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (currentTab == idx) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = primaryAccent,
                                selectedTextColor = primaryAccent,
                                indicatorColor = primaryAccent.copy(alpha = 0.15f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                0 -> DashboardScreen(
                    vm = vm,
                    onAddRecordForVehicle = { vId ->
                        editingRecord = null
                        recordFormVehicleId = vId
                        recordFormBanner = null
                        recordFormNotifId = null
                        recordFormSourceId = null
                        showRecordForm = true
                    },
                    onAddVehicle = {
                        editingVehicle = null
                        showVehicleForm = true
                    },
                    onEditVehicleBasic = { v ->
                        editingVehicle = v
                        showVehicleForm = true
                    },
                    onEditVehicleServiceInfo = { v ->
                        serviceInfoVehicle = v
                        serviceInfoBanner = null
                        serviceInfoNotifId = null
                        showServiceInfoForm = true
                    }
                )
                1 -> RecordsScreen(
                    vm = vm,
                    onAddVehicle = {
                        editingVehicle = null
                        showVehicleForm = true
                    },
                    onOpenNewRecord = { vId ->
                        editingRecord = null
                        recordFormVehicleId = vId
                        recordFormBanner = null
                        recordFormNotifId = null
                        recordFormSourceId = null
                        showRecordForm = true
                    },
                    onEditRecord = { rec ->
                        editingRecord = rec
                        recordFormVehicleId = rec.vehicleId
                        recordFormBanner = null
                        recordFormNotifId = null
                        recordFormSourceId = null
                        showRecordForm = true
                    }
                )
                else -> SettingsScreen(vm = vm)
            }
        }
    }

    if (showRecordForm && vehicles.isNotEmpty()) {
        ServiceRecordFormDialog(
            vm = vm,
            vehicles = vehicles,
            editingRecord = editingRecord,
            initialVehicleId = recordFormVehicleId ?: activeVehicle?.id,
            notificationBanner = recordFormBanner,
            clearNotifId = recordFormNotifId,
            completedSourceRecordId = recordFormSourceId,
            onDismiss = {
                showRecordForm = false
                if (recordFormNotifId != null) {
                    vm.setPendingNotificationAction(null)
                }
            }
        )
    }

    if (showVehicleForm) {
        VehicleFormDialog(
            vm = vm,
            editingVehicle = editingVehicle,
            onDismiss = { showVehicleForm = false }
        )
    }

    val currentInfoTarget = serviceInfoVehicle?.let { target ->
        vehicles.firstOrNull { it.id == target.id } ?: target
    }
    if (showServiceInfoForm && currentInfoTarget != null) {
        VehicleServiceInfoDialog(
            vm = vm,
            vehicle = currentInfoTarget,
            notificationBanner = serviceInfoBanner,
            clearNotifId = serviceInfoNotifId,
            onDismiss = {
                showServiceInfoForm = false
                if (serviceInfoNotifId != null) {
                    vm.setPendingNotificationAction(null)
                }
            }
        )
    }
}

@Composable
private fun VehicleTopTabBar(
    vehicles: List<VehicleEntity>,
    activeVehicleId: Long?,
    addLabel: String,
    onSelectVehicle: (Long) -> Unit,
    onAddVehicle: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline
    val pillShape = RoundedCornerShape(14.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            vehicles.forEach { v ->
                val isSelected = v.id == activeVehicleId
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "veh_icon"
                )
                val titleColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    animationSpec = tween(180),
                    label = "veh_title"
                )

                val bgBrush = if (isSelected) {
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.16f else 0.12f),
                            surface
                        )
                    )
                } else {
                    Brush.verticalGradient(colors = listOf(surface, surface))
                }

                val borderBrush = if (isSelected) {
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.65f),
                            outline
                        )
                    )
                } else {
                    Brush.linearGradient(colors = listOf(outline, outline))
                }

                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(pillShape)
                        .background(bgBrush, pillShape)
                        .border(BorderStroke(1.dp, borderBrush), pillShape)
                        .clickable { onSelectVehicle(v.id) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                    Column {
                        Text(
                            text = v.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = v.plateNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(pillShape)
                    .background(surface, pillShape)
                    .border(
                        BorderStroke(
                            1.dp,
                            Brush.linearGradient(colors = listOf(accent.copy(alpha = 0.55f), outline))
                        ),
                        pillShape
                    )
                    .clickable(onClick = onAddVehicle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = addLabel,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = addLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = outline.copy(alpha = 0.75f)
        )
    }
}
