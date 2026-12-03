package com.muzrc.myservis

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.muzrc.myservis.data.local.ServiceRecordEntity
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.ui.MainViewModel
import com.muzrc.myservis.ui.PendingNotificationAction
import com.muzrc.myservis.ui.dashboard.DashboardScreen
import com.muzrc.myservis.ui.onboarding.OnboardingScreen
import com.muzrc.myservis.ui.records.RecordsScreen
import com.muzrc.myservis.ui.records.ServiceRecordFormDialog
import com.muzrc.myservis.ui.settings.SettingsScreen
import com.muzrc.myservis.ui.theme.MyServisTheme
import com.muzrc.myservis.ui.vehicles.VehicleFormDialog
import com.muzrc.myservis.ui.vehicles.VehiclesScreen
import com.muzrc.myservis.worker.ReminderNotificationHelper

private data class NavTab(val title: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)

        setContent {
            val themeMode by vm.themeMode.collectAsState()
            val onboardingDone by vm.onboardingDone.collectAsState()

            MyServisTheme(themeMode = themeMode) {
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
    val tabs = remember {
        listOf(
            NavTab("Utama", Icons.Rounded.Dashboard),
            NavTab("Rekod", Icons.Rounded.History),
            NavTab("Kenderaan", Icons.Rounded.DirectionsCar),
            NavTab("Tetapan", Icons.Rounded.Settings)
        )
    }

    var currentTab by remember { mutableIntStateOf(0) }
    val vehicles by vm.vehicles.collectAsState()
    val pendingNotif by vm.pendingNotifAction.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // State borang Rekod Servis
    var showRecordForm by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<ServiceRecordEntity?>(null) }
    var recordFormVehicleId by remember { mutableStateOf<Long?>(null) }
    var recordFormBanner by remember { mutableStateOf<String?>(null) }
    var recordFormNotifId by remember { mutableStateOf<Int?>(null) }
    var recordFormSourceId by remember { mutableStateOf<Long?>(null) }

    // State borang Kenderaan
    var showVehicleForm by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var vehicleFormBanner by remember { mutableStateOf<String?>(null) }
    var vehicleFormNotifId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Buka borang automatik apabila pengguna tekan "Sudah" pada notifikasi
    LaunchedEffect(pendingNotif, vehicles) {
        val action = pendingNotif ?: return@LaunchedEffect
        if (vehicles.isEmpty()) return@LaunchedEffect

        when (action.type) {
            ReminderNotificationHelper.TYPE_SERVICE -> {
                editingRecord = null
                recordFormVehicleId = action.vehicleId
                recordFormBanner = "Menyelesaikan peringatan servis — notifikasi kekal sehingga anda tekan Simpan."
                recordFormNotifId = action.notifId
                recordFormSourceId = action.recordId
                showRecordForm = true
            }
            ReminderNotificationHelper.TYPE_ROADTAX, ReminderNotificationHelper.TYPE_INSURANCE -> {
                val targetVehicle = vehicles.firstOrNull { it.id == action.vehicleId }
                if (targetVehicle != null) {
                    val label = if (action.type == ReminderNotificationHelper.TYPE_ROADTAX) "Roadtax" else "Insurans"
                    editingVehicle = targetVehicle
                    vehicleFormBanner = "Kemas kini tarikh tamat $label baharu — notifikasi kekal sehingga anda tekan Simpan."
                    vehicleFormNotifId = action.notifId
                    showVehicleForm = true
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (currentTab) {
                            0 -> "MyServis"
                            1 -> "Rekod Servis"
                            2 -> "Kenderaan Saya"
                            else -> "Tetapan"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = currentTab == idx,
                        onClick = { currentTab = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
                    )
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
                    onGoToVehicles = {
                        currentTab = 2
                        editingVehicle = null
                        vehicleFormBanner = null
                        vehicleFormNotifId = null
                        showVehicleForm = true
                    }
                )
                1 -> RecordsScreen(
                    vm = vm,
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
                2 -> VehiclesScreen(
                    vm = vm,
                    onEditVehicle = { v ->
                        editingVehicle = v
                        vehicleFormBanner = null
                        vehicleFormNotifId = null
                        showVehicleForm = true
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
            initialVehicleId = recordFormVehicleId,
            notificationBanner = recordFormBanner,
            clearNotifId = recordFormNotifId,
            completedSourceRecordId = recordFormSourceId,
            onDismiss = {
                showRecordForm = false
                if (recordFormNotifId != null) {
                    // Jangan padam notifikasi jika pengguna tekan Batal; cuma kosongkan trigger dialog
                    vm.setPendingNotificationAction(null)
                }
            }
        )
    }

    if (showVehicleForm) {
        VehicleFormDialog(
            vm = vm,
            editingVehicle = editingVehicle,
            notificationBanner = vehicleFormBanner,
            clearNotifId = vehicleFormNotifId,
            onDismiss = {
                showVehicleForm = false
                if (vehicleFormNotifId != null) {
                    vm.setPendingNotificationAction(null)
                }
            }
        )
    }
}
