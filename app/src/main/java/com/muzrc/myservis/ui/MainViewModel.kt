package com.muzrc.myservis.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.muzrc.myservis.data.cloud.GoogleDriveSyncManager
import com.muzrc.myservis.data.export.ExportManager
import com.muzrc.myservis.data.local.AppDatabase
import com.muzrc.myservis.data.local.ReceiptStorage
import com.muzrc.myservis.data.local.ServiceCategory
import com.muzrc.myservis.data.local.ServiceRecordEntity
import com.muzrc.myservis.data.local.VehicleEntity
import com.muzrc.myservis.data.prefs.AppLanguage
import com.muzrc.myservis.data.prefs.PrefsManager
import com.muzrc.myservis.data.prefs.ThemeMode
import com.muzrc.myservis.data.remote.ExtractedReceiptData
import com.muzrc.myservis.data.remote.GeminiApiClient
import com.muzrc.myservis.data.remote.GeminiModelInfo
import com.muzrc.myservis.ui.i18n.AppStrings
import com.muzrc.myservis.ui.i18n.AppStringsProvider
import com.muzrc.myservis.updater.ApkDownloadService
import com.muzrc.myservis.updater.GitHubUpdater
import com.muzrc.myservis.updater.UpdateInfo
import com.muzrc.myservis.worker.ReminderNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.concurrent.TimeUnit

data class ComponentHealth(
    val category: ServiceCategory,
    val healthFraction: Float,
    val statusText: String,
    val lastDateMillis: Long?,
    val lastOdometer: Int?
)

data class MonthlySpend(
    val label: String,
    val totalRm: Double
)

data class PendingNotificationAction(
    val type: String,
    val vehicleId: Long,
    val recordId: Long,
    val notifId: Int
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val dao = AppDatabase.getInstance(appCtx).dao()
    val prefs = PrefsManager(appCtx)
    private val geminiClient = GeminiApiClient()
    val driveManager = GoogleDriveSyncManager(appCtx)
    private val updater = GitHubUpdater()

    val vehicles: StateFlow<List<VehicleEntity>> = dao.observeVehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecords: StateFlow<List<ServiceRecordEntity>> = dao.observeAllRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
    val appLanguage: StateFlow<AppLanguage> = prefs.appLanguage

    private fun strings(): AppStrings = AppStringsProvider.forLanguage(prefs.currentLanguage)

    private val _onboardingDone = MutableStateFlow(prefs.onboardingCompleted)
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    private val _selectedVehicleId = MutableStateFlow(prefs.selectedVehicleId)
    val selectedVehicleId: StateFlow<Long> = _selectedVehicleId.asStateFlow()

    private val _availableModels = MutableStateFlow(loadCachedModels())
    val availableModels: StateFlow<List<GeminiModelInfo>> = _availableModels.asStateFlow()

    private val _selectedModelId = MutableStateFlow(prefs.selectedGeminiModel)
    val selectedModelId: StateFlow<String> = _selectedModelId.asStateFlow()

    private val _isTestingKey = MutableStateFlow(false)
    val isTestingKey: StateFlow<Boolean> = _isTestingKey.asStateFlow()

    private val _isScanningAi = MutableStateFlow(false)
    val isScanningAi: StateFlow<Boolean> = _isScanningAi.asStateFlow()

    private val _isSyncingDrive = MutableStateFlow(false)
    val isSyncingDrive: StateFlow<Boolean> = _isSyncingDrive.asStateFlow()

    private val _driveAccountEmail = MutableStateFlow(driveManager.getSignedInAccount()?.email)
    val driveAccountEmail: StateFlow<String?> = _driveAccountEmail.asStateFlow()

    private val _driveAutoSync = MutableStateFlow(prefs.driveAutoSync)
    val driveAutoSync: StateFlow<Boolean> = _driveAutoSync.asStateFlow()

    private val _lastDriveSyncMillis = MutableStateFlow(prefs.lastDriveSyncMillis)
    val lastDriveSyncMillis: StateFlow<Long> = _lastDriveSyncMillis.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateInfo = MutableStateFlow<UpdateInfo?>(null)
    val updateInfo: StateFlow<UpdateInfo?> = _updateInfo.asStateFlow()

    private val _pendingNotifAction = MutableStateFlow<PendingNotificationAction?>(null)
    val pendingNotifAction: StateFlow<PendingNotificationAction?> = _pendingNotifAction.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    fun completeOnboarding() {
        prefs.onboardingCompleted = true
        _onboardingDone.value = true
    }

    fun reopenOnboarding() {
        _onboardingDone.value = false
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    fun setAppLanguage(language: AppLanguage) {
        prefs.setAppLanguage(language)
        viewModelScope.launch {
            ReminderNotificationHelper.evaluateAndNotify(appCtx)
        }
    }

    fun selectVehicle(vehicleId: Long) {
        prefs.selectedVehicleId = vehicleId
        _selectedVehicleId.value = vehicleId
    }

    fun setPendingNotificationAction(action: PendingNotificationAction?) {
        _pendingNotifAction.value = action
        if (action != null && action.vehicleId > 0) {
            selectVehicle(action.vehicleId)
        }
    }

    fun saveVehicle(
        vehicle: VehicleEntity,
        clearNotifId: Int? = null,
        selectAfterSave: Boolean = false
    ) {
        viewModelScope.launch {
            val isNew = vehicle.id == 0L
            val id = if (isNew) {
                dao.insertVehicle(vehicle)
            } else {
                dao.updateVehicle(vehicle)
                vehicle.id
            }
            if (isNew || selectAfterSave || _selectedVehicleId.value <= 0L) {
                selectVehicle(id)
            }
            if (clearNotifId != null && clearNotifId > 0) {
                ReminderNotificationHelper.cancelNotification(appCtx, clearNotifId)
                _pendingNotifAction.value = null
            }
            ReminderNotificationHelper.evaluateAndNotify(appCtx)
            maybeAutoSyncDrive()
            _messages.emit(strings().msgVehicleSaved)
        }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            dao.deleteVehicle(vehicle)
            ReminderNotificationHelper.cancelNotification(
                appCtx,
                ReminderNotificationHelper.roadtaxNotifId(vehicle.id)
            )
            ReminderNotificationHelper.cancelNotification(
                appCtx,
                ReminderNotificationHelper.insuranceNotifId(vehicle.id)
            )
            if (_selectedVehicleId.value == vehicle.id) {
                val remaining = dao.getAllVehicles()
                selectVehicle(remaining.firstOrNull()?.id ?: -1L)
            }
            maybeAutoSyncDrive()
            _messages.emit(strings().msgVehicleDeleted(vehicle.name))
        }
    }

    fun updateVehicleOdometer(vehicleId: Long, newOdometer: Int) {
        viewModelScope.launch {
            dao.updateOdometer(vehicleId, newOdometer)
            ReminderNotificationHelper.evaluateAndNotify(appCtx)
            maybeAutoSyncDrive()
            _messages.emit(strings().msgOdoUpdated(newOdometer))
        }
    }

    fun saveServiceRecord(
        record: ServiceRecordEntity,
        clearNotifId: Int? = null,
        completedSourceRecordId: Long? = null
    ) {
        viewModelScope.launch {
            val savedId = if (record.id == 0L) {
                dao.insertRecord(record)
            } else {
                dao.updateRecord(record)
                record.id
            }

            // Kemaskini odometer kenderaan jika bacaan servis lebih tinggi
            val vehicle = dao.getVehicleById(record.vehicleId)
            if (vehicle != null && record.odometerKm > vehicle.currentOdometer) {
                dao.updateOdometer(vehicle.id, record.odometerKm)
            }

            // Jika menyimpan rekod servis baharu daripada peringatan, tandakan rekod lama selesai
            if (completedSourceRecordId != null && completedSourceRecordId > 0 && completedSourceRecordId != savedId) {
                dao.markReminderCompleted(completedSourceRecordId)
            } else if (record.id == 0L && (record.nextServiceDateMillis != null || record.nextServiceOdometerKm != null)) {
                dao.completePreviousRemindersForVehicle(record.vehicleId, savedId)
            }

            // Hilangkan notifikasi hanya selepas Simpan
            if (clearNotifId != null && clearNotifId > 0) {
                ReminderNotificationHelper.cancelNotification(appCtx, clearNotifId)
                _pendingNotifAction.value = null
            }

            ReminderNotificationHelper.evaluateAndNotify(appCtx)
            maybeAutoSyncDrive()
            _messages.emit(strings().msgRecordSaved)
        }
    }

    fun deleteServiceRecord(record: ServiceRecordEntity) {
        viewModelScope.launch {
            ReceiptStorage.deleteReceiptFile(record.receiptImagePath)
            dao.deleteRecord(record)
            ReminderNotificationHelper.cancelNotification(
                appCtx,
                ReminderNotificationHelper.serviceNotifId(record.id)
            )
            maybeAutoSyncDrive()
            _messages.emit(strings().msgRecordDeleted)
        }
    }

    // --- Gemini AI Studio ---
    fun testApiKeyAndFetchModels(apiKey: String) {
        viewModelScope.launch {
            _isTestingKey.value = true
            val res = geminiClient.testKeyAndFetchModels(apiKey)
            _isTestingKey.value = false
            res.onSuccess { list ->
                prefs.geminiApiKey = apiKey.trim()
                prefs.cachedModelsCsv = list.joinToString("\n") { "${it.id}|${it.displayName}" }
                _availableModels.value = list
                if (_selectedModelId.value.isBlank() || list.none { it.id == _selectedModelId.value }) {
                    val preferred = list.firstOrNull { it.id.contains("2.5-flash", true) }
                        ?: list.firstOrNull { it.id.contains("flash", true) }
                        ?: list.first()
                    selectGeminiModel(preferred.id)
                }
                _messages.emit(strings().msgApiKeyValid(list.size))
            }.onFailure { err ->
                _messages.emit(err.message ?: strings().msgApiKeyInvalid)
            }
        }
    }

    fun selectGeminiModel(modelId: String) {
        prefs.selectedGeminiModel = modelId
        _selectedModelId.value = modelId
    }

    fun scanReceiptAndSaveImage(
        uri: Uri,
        onImageSaved: (String) -> Unit,
        onExtracted: (ExtractedReceiptData) -> Unit
    ) {
        viewModelScope.launch {
            _isScanningAi.value = true
            val savedFile = ReceiptStorage.saveCompressedReceipt(appCtx, uri).getOrNull()
            if (savedFile != null) {
                onImageSaved(savedFile.absolutePath)
            }

            val apiKey = prefs.geminiApiKey
            val model = prefs.selectedGeminiModel
            if (apiKey.isBlank() || model.isBlank()) {
                _isScanningAi.value = false
                _messages.emit(strings().msgReceiptSavedNoAi)
                return@launch
            }

            val bytesRes = ReceiptStorage.readCompressedBytes(appCtx, uri)
            if (bytesRes.isFailure) {
                _isScanningAi.value = false
                _messages.emit(strings().msgReceiptReadError)
                return@launch
            }

            val extractRes = geminiClient.extractReceiptFromImage(
                apiKey = apiKey,
                modelId = model,
                imageBytes = bytesRes.getOrThrow()
            )
            _isScanningAi.value = false

            extractRes.onSuccess { data ->
                onExtracted(data)
                _messages.emit(strings().msgReceiptExtracted(model))
            }.onFailure { err ->
                _messages.emit(err.message ?: strings().msgReceiptExtractFailed)
            }
        }
    }

    fun saveReceiptOnly(uri: Uri, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            ReceiptStorage.saveCompressedReceipt(appCtx, uri)
                .onSuccess { file ->
                    onSaved(file.absolutePath)
                    _messages.emit(strings().msgReceiptAttached)
                }
                .onFailure {
                    _messages.emit(strings().msgReceiptSaveFailed)
                }
        }
    }

    // --- Google Drive Sync (Opsyenal) ---
    fun refreshDriveAccount() {
        _driveAccountEmail.value = driveManager.getSignedInAccount()?.email
    }

    fun setDriveAutoSync(enabled: Boolean) {
        prefs.driveAutoSync = enabled
        _driveAutoSync.value = enabled
        if (enabled) maybeAutoSyncDrive()
    }

    fun signOutDrive() {
        driveManager.signOut {
            _driveAccountEmail.value = null
            setDriveAutoSync(false)
            viewModelScope.launch { _messages.emit(strings().msgDriveDisconnected) }
        }
    }

    fun uploadBackupToDrive() {
        viewModelScope.launch {
            _isSyncingDrive.value = true
            val v = dao.getAllVehicles()
            val r = dao.getAllRecords()
            val res = driveManager.uploadBackup(v, r)
            _isSyncingDrive.value = false
            res.onSuccess { ts ->
                prefs.lastDriveSyncMillis = ts
                _lastDriveSyncMillis.value = ts
                _messages.emit(strings().msgDriveBackupSuccess)
            }.onFailure { err ->
                _messages.emit(err.message ?: strings().msgDriveBackupFailed)
            }
        }
    }

    fun restoreBackupFromDrive() {
        viewModelScope.launch {
            _isSyncingDrive.value = true
            val res = driveManager.downloadBackup()
            res.onSuccess { payload ->
                dao.replaceAllData(payload.vehicles, payload.records)
                ReminderNotificationHelper.evaluateAndNotify(appCtx)
                _isSyncingDrive.value = false
                _messages.emit(strings().msgDriveRestored(payload.vehicles.size, payload.records.size))
            }.onFailure { err ->
                _isSyncingDrive.value = false
                _messages.emit(err.message ?: strings().msgDriveRestoreFailed)
            }
        }
    }

    private fun maybeAutoSyncDrive() {
        if (!prefs.driveAutoSync || driveManager.getSignedInAccount() == null) return
        viewModelScope.launch {
            val v = dao.getAllVehicles()
            val r = dao.getAllRecords()
            driveManager.uploadBackup(v, r).onSuccess { ts ->
                prefs.lastDriveSyncMillis = ts
                _lastDriveSyncMillis.value = ts
            }
        }
    }

    // --- Eksport & Import Lokal ---
    fun exportVehiclePdf(vehicle: VehicleEntity, onReady: (File) -> Unit) {
        viewModelScope.launch {
            val recs = dao.getAllRecords().filter { it.vehicleId == vehicle.id }
            ExportManager.exportVehiclePdfReport(appCtx, vehicle, recs)
                .onSuccess { onReady(it) }
                .onFailure { _messages.emit(strings().msgPdfFailed(it.message)) }
        }
    }

    fun exportAllJson(onReady: (File) -> Unit) {
        viewModelScope.launch {
            val v = dao.getAllVehicles()
            val r = dao.getAllRecords()
            ExportManager.exportJsonFile(appCtx, v, r)
                .onSuccess { onReady(it) }
                .onFailure { _messages.emit(strings().msgJsonExportFailed) }
        }
    }

    fun exportAllCsv(onReady: (File) -> Unit) {
        viewModelScope.launch {
            val v = dao.getAllVehicles()
            val r = dao.getAllRecords()
            ExportManager.exportCsvFile(appCtx, v, r)
                .onSuccess { onReady(it) }
                .onFailure { _messages.emit(strings().msgCsvExportFailed) }
        }
    }

    fun importJsonBackup(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    appCtx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                _messages.emit(strings().msgJsonReadFailed)
                return@launch
            }
            ExportManager.fromBackupJson(text)
                .onSuccess { payload ->
                    dao.replaceAllData(payload.vehicles, payload.records)
                    ReminderNotificationHelper.evaluateAndNotify(appCtx)
                    _messages.emit(strings().msgImportSuccess(payload.vehicles.size, payload.records.size))
                }
                .onFailure { err ->
                    _messages.emit(err.message ?: strings().msgJsonInvalid)
                }
        }
    }

    // --- GitHub Auto-Updater ---
    fun checkForAppUpdate() {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            val res = updater.checkForUpdate()
            _isCheckingUpdate.value = false
            res.onSuccess { info ->
                _updateInfo.value = info
                if (!info.isUpdateAvailable) {
                    _messages.emit(strings().msgUpToDate(info.versionName))
                }
            }.onFailure { err ->
                _messages.emit(strings().msgUpdateCheckFailed(err.message))
            }
        }
    }

    fun startApkDownload(info: UpdateInfo) {
        ApkDownloadService.start(appCtx, info.apkUrl, info.versionName)
    }

    fun testReminderNow() {
        viewModelScope.launch {
            ReminderNotificationHelper.evaluateAndNotify(appCtx)
            _messages.emit(strings().msgReminderChecked)
        }
    }

    // --- Pengiraan Analitik & Health Bar ---
    fun computeComponentHealth(
        vehicle: VehicleEntity,
        vehicleRecords: List<ServiceRecordEntity>,
        lang: AppLanguage = prefs.currentLanguage
    ): List<ComponentHealth> {
        val s = AppStringsProvider.forLanguage(lang)
        val now = System.currentTimeMillis()
        return ServiceCategory.entries.filter { it.trackHealth }.map { cat ->
            val latest = vehicleRecords
                .filter { ServiceCategory.fromNameOrLabel(it.category) == cat }
                .maxByOrNull { it.serviceDateMillis }

            if (latest == null) {
                ComponentHealth(cat, 0f, s.noRecordShort, null, null)
            } else {
                val kmRemainFrac = if (cat.defaultKmInterval > 0 && latest.odometerKm > 0 && vehicle.currentOdometer > 0) {
                    val usedKm = (vehicle.currentOdometer - latest.odometerKm).coerceAtLeast(0)
                    (1f - usedKm.toFloat() / cat.defaultKmInterval.toFloat()).coerceIn(0f, 1f)
                } else 1f

                val monthRemainFrac = if (cat.defaultMonthInterval > 0) {
                    val elapsedDays = TimeUnit.MILLISECONDS.toDays((now - latest.serviceDateMillis).coerceAtLeast(0))
                    val limitDays = cat.defaultMonthInterval * 30L
                    (1f - elapsedDays.toFloat() / limitDays.toFloat()).coerceIn(0f, 1f)
                } else 1f

                val frac = minOf(kmRemainFrac, monthRemainFrac)
                val status = buildString {
                    if (cat.defaultKmInterval > 0 && latest.odometerKm > 0 && vehicle.currentOdometer > 0) {
                        val remKm = (latest.odometerKm + cat.defaultKmInterval) - vehicle.currentOdometer
                        append(s.healthKmStatus(remKm))
                    }
                    if (cat.defaultMonthInterval > 0) {
                        val elapsedMonths = TimeUnit.MILLISECONDS.toDays((now - latest.serviceDateMillis).coerceAtLeast(0)) / 30
                        val remMonths = cat.defaultMonthInterval - elapsedMonths
                        if (isNotEmpty()) append(" • ")
                        append(s.healthMonthStatus(remMonths))
                    }
                }
                ComponentHealth(cat, frac, status.ifBlank { s.noRecordShort }, latest.serviceDateMillis, latest.odometerKm)
            }
        }
    }

    fun computeLast6MonthsSpend(
        records: List<ServiceRecordEntity>,
        lang: AppLanguage = prefs.currentLanguage
    ): List<MonthlySpend> {
        val fmt = SimpleDateFormat("MMM", AppStringsProvider.forLanguage(lang).dateLocale)
        val cal = Calendar.getInstance()
        val result = mutableListOf<MonthlySpend>()
        for (i in 5 downTo 0) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
            val yr = c.get(Calendar.YEAR)
            val mo = c.get(Calendar.MONTH)
            val total = records.filter { r ->
                val rc = Calendar.getInstance().apply { timeInMillis = r.serviceDateMillis }
                rc.get(Calendar.YEAR) == yr && rc.get(Calendar.MONTH) == mo
            }.sumOf { it.costRm }
            result.add(MonthlySpend(fmt.format(Date(c.timeInMillis)), total))
        }
        return result
    }

    private fun loadCachedModels(): List<GeminiModelInfo> {
        val raw = prefs.cachedModelsCsv
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split("|", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank()) GeminiModelInfo(parts[0], parts[1]) else null
        }
    }
}
