package com.muzrc.myservis.ui.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.muzrc.myservis.data.local.VehicleAgeCategory
import com.muzrc.myservis.data.prefs.AppLanguage
import com.muzrc.myservis.data.prefs.PrefsManager
import java.util.Locale

data class AppStrings(
    val language: AppLanguage,
    // Common
    val appName: String,
    val save: String,
    val cancel: String,
    val delete: String,
    val edit: String,
    val update: String,
    val close: String,
    val add: String,
    val select: String,
    val clear: String,
    val allow: String,
    val signOut: String,
    val backup: String,
    val restore: String,
    val done: String,
    val snooze3Days: String,
    val selectDatePlaceholder: String,
    // Navigation
    val tabHome: String,
    val tabRecords: String,
    val tabSettings: String,
    val topBarHome: String,
    val topBarRecords: String,
    val topBarSettings: String,
    // Vehicle types
    val vehicleTypeCar: String,
    val vehicleTypeMotorcycle: String,
    val vehicleTypeMpvSuv: String,
    val vehicleType4x4: String,
    // Vehicle dialogs & empty states
    val addVehicleTitle: String,
    val editVehicleTitle: String,
    val vehicleNameLabel: String,
    val vehicleNamePlaceholder: String,
    val plateNumberLabel: String,
    val plateNumberPlaceholder: String,
    val vehicleCategoryLabel: String,
    val vehicleEmptyTitle: String,
    val vehicleEmptyDescHome: String,
    val vehicleEmptyDescRecords: String,
    val addVehicleButton: String,
    val deleteVehicleTitle: String,
    val serviceInfoTitle: String,
    val currentOdometerLabel: String,
    val intervalMonthsLabel: String,
    val intervalKmLabel: String,
    val docRemindersTitle: String,
    val roadtaxExpiryLabel: String,
    val insuranceExpiryLabel: String,
    // Dashboard
    val noActiveSchedule: String,
    val overdueWarning: String,
    val dueSoonWarning: String,
    val nextServiceScheduled: String,
    val datePrefix: String,
    val targetOdoPrefix: String,
    val addServiceBtn: String,
    val infoAndDocsBtn: String,
    val serviceInfoSectionTitle: String,
    val defaultIntervalLabel: String,
    val roadtaxExpiryRow: String,
    val insuranceExpiryRow: String,
    val notSet: String,
    val totalAllLabel: String,
    val costPerKmLabel: String,
    val last6MonthsSpendTitle: String,
    val componentHealthTitle: String,
    val costByCategoryTitle: String,
    val manageVehicleTitle: String,
    val exportPdfBtn: String,
    val editBasicInfoBtn: String,
    val updateOdoDialogTitle: String,
    val updateOdoInputLabel: String,
    val noRecordShort: String,
    // Records
    val searchRecordsPlaceholder: String,
    val allYears: String,
    val deleteRecordTitle: String,
    val savedReceiptTitle: String,
    val viewReceiptBtn: String,
    val newRecordTitle: String,
    val editRecordTitle: String,
    val aiReceiptExtractorTitle: String,
    val analyzingReceipt: String,
    val cameraAiBtn: String,
    val galleryAiBtn: String,
    val receiptAttachedMsg: String,
    val quickTemplatesLabel: String,
    val vehicleFieldLabel: String,
    val serviceTitleLabel: String,
    val serviceTitlePlaceholder: String,
    val categoryFieldLabel: String,
    val serviceDateLabel: String,
    val costRmLabel: String,
    val odometerKmLabel: String,
    val workshopLabel: String,
    val notesLabel: String,
    val scheduleNextTitle: String,
    val scheduleNextSubtitle: String,
    val nextServiceDateLabel: String,
    val nextMileageLabel: String,
    val nextMileagePlaceholder: String,
    // Settings
    val languageSectionTitle: String,
    val languageSubtitle: String,
    val languageEnglish: String,
    val languageMalay: String,
    val appearanceSectionTitle: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val aiStudioSectionTitle: String,
    val apiKeyLabel: String,
    val toggleKeyDesc: String,
    val testingApiKey: String,
    val testApiKeyBtn: String,
    val selectAiModelPlaceholder: String,
    val aiStudioHint: String,
    val driveSectionTitle: String,
    val driveDesc: String,
    val connectDriveBtn: String,
    val autoSyncLabel: String,
    val localBackupSectionTitle: String,
    val exportJsonBtn: String,
    val importJsonBtn: String,
    val exportCsvBtn: String,
    val shareJsonTitle: String,
    val shareCsvTitle: String,
    val appUpdateSectionTitle: String,
    val checkingGithub: String,
    val checkUpdateBtn: String,
    val downloadInstallBtn: String,
    val openApkInstallerBtn: String,
    val permissionsSectionTitle: String,
    val permissionsBtn: String,
    val checkNotifBtn: String,
    // Onboarding
    val welcomeTitle: String,
    val welcomeDesc: String,
    val permNotifTitle: String,
    val permNotifDesc: String,
    val permCameraTitle: String,
    val permCameraDesc: String,
    val permExactAlarmTitle: String,
    val permExactAlarmDesc: String,
    val permInstallTitle: String,
    val permInstallDesc: String,
    val permBatteryTitle: String,
    val permBatteryDesc: String,
    val grantedDesc: String,
    val requestNotifCameraBtn: String,
    val startUsingAppBtn: String,
    // Notification banners & labels
    val notifBannerService: String,
    val roadtaxWord: String,
    val insuranceWord: String,
    // ViewModel messages
    val msgVehicleSaved: String,
    val msgRecordSaved: String,
    val msgRecordDeleted: String,
    val msgApiKeyInvalid: String,
    val msgReceiptSavedNoAi: String,
    val msgReceiptReadError: String,
    val msgReceiptExtractFailed: String,
    val msgReceiptAttached: String,
    val msgReceiptSaveFailed: String,
    val msgDriveDisconnected: String,
    val msgDriveBackupSuccess: String,
    val msgDriveBackupFailed: String,
    val msgDriveRestoreFailed: String,
    val msgJsonExportFailed: String,
    val msgCsvExportFailed: String,
    val msgJsonReadFailed: String,
    val msgJsonInvalid: String,
    val msgReminderChecked: String,
    // Notifications & Worker
    val notifChannelRemindersName: String,
    val notifChannelRemindersDesc: String,
    val notifSnoozedToast: String,
    // Updater
    val updateChannelName: String,
    val updateChannelDesc: String,
    val updateNotifTitle: String,
    val updateFailedTitle: String,
    val updateEmptyBody: String,
    val updateCompletedBody: String,
    val updateNetworkError: String,
    val updateDefaultVer: String,
    // Export
    val backupInvalidError: String,
    val backupWrongAppError: String,
    val csvHeader: String,
    val pdfReportTitle: String,
    val pdfColDate: String,
    val pdfColServiceWorkshop: String,
    val pdfColCategory: String,
    val pdfColOdometer: String,
    val pdfColCost: String,
    val pdfWorkshopPrefix: String,
    // Calculator, Belting & Parts/Labor
    val calculatorTitle: String,
    val useTotalBtn: String,
    val openCalculatorDesc: String,
    val beltSubCategoriesTitle: String,
    val beltSubCategoriesHint: String,
    val partsCostRmLabel: String,
    val laborCostRmLabel: String,
    val totalCostAutoLabel: String,
    val partsVsLaborTitle: String,
    val partsLabel: String,
    val laborLabel: String,
    val unsplitLegacyLabel: String,
    val partsLaborEmptyHint: String,
    val pdfPartsShort: String,
    val pdfLaborShort: String,
    // AMOLED Dark Tonal Minimalism: Short Badges, Collapsible Labels & Help Tooltips
    val badgeActive: String,
    val badgeReady: String,
    val badgeDueSoon: String,
    val badgeOverdue: String,
    val badgeNoSchedule: String,
    val badgeComplete: String,
    val badgePending: String,
    val badgeConnected: String,
    val badgeLocalOnly: String,
    val badgeUpdateReady: String,
    val badgeUpToDate: String,
    val badgeLiveDownload: String,
    val showDetails: String,
    val hideDetails: String,
    val allCategories: String,
    val filterRecent: String,
    val filterArchive: String,
    val filterAll: String,
    val analyticsTitle: String,
    val quickActionsTitle: String,
    val permissionsSummaryTitle: String,
    val backupTabLocal: String,
    val backupTabCloud: String,
    val helpCostPerKmTitle: String,
    val helpCostPerKmBody: String,
    val helpPartsVsLaborTitle: String,
    val helpPartsVsLaborBody: String,
    val helpComponentHealthTitle: String,
    val helpComponentHealthBody: String,
    val helpByokTitle: String,
    val helpByokBody: String,
    val helpDriveAppDataTitle: String,
    val helpDriveAppDataBody: String,
    val helpBackgroundUpdateTitle: String,
    val helpBackgroundUpdateBody: String,
    val helpExactAlarmTitle: String,
    val helpExactAlarmBody: String,
    // Vehicle Registration Date & Age Categories
    val registrationDateLabel: String,
    val registrationDateRow: String,
    val vehicleAgeLabel: String,
    val ageCategoryNew: String,
    val ageCategoryMid: String,
    val ageCategoryOlder: String,
    val ageCategoryClassic: String
) {
    val isMs: Boolean get() = language == AppLanguage.MS
    val dateLocale: Locale get() = if (isMs) Locale("ms", "MY") else Locale.ENGLISH

    fun permissionsRatioBadge(granted: Int, total: Int): String = "$granted/$total"

    fun vehicleAgeText(years: Int, months: Int): String = when {
        years <= 0 && months <= 0 -> if (isMs) "< 1 bln" else "< 1 mo"
        years <= 0 -> if (isMs) "$months bln" else "${months}m"
        months <= 0 -> if (isMs) "$years thn" else "${years}y"
        else -> if (isMs) "$years thn $months bln" else "${years}y ${months}m"
    }

    fun vehicleAgeCategoryLabel(category: VehicleAgeCategory): String = when (category) {
        VehicleAgeCategory.NEW -> ageCategoryNew
        VehicleAgeCategory.MID_AGE -> ageCategoryMid
        VehicleAgeCategory.OLDER -> ageCategoryOlder
        VehicleAgeCategory.CLASSIC -> ageCategoryClassic
    }

    fun pdfRegistrationMeta(regDateStr: String, ageText: String, categoryLabel: String): String = if (isMs) {
        "Tarikh Daftar: $regDateStr  |  Umur: $ageText ($categoryLabel)"
    } else {
        "Registered: $regDateStr  |  Age: $ageText ($categoryLabel)"
    }

    fun vehicleTypeLabel(raw: String): String = when (raw.trim().lowercase(Locale.US)) {
        "kereta", "car" -> vehicleTypeCar
        "motosikal", "motorcycle" -> vehicleTypeMotorcycle
        "mpv/suv" -> vehicleTypeMpvSuv
        "4x4" -> vehicleType4x4
        else -> raw
    }

    fun deleteVehicleMessage(name: String, plate: String): String = if (isMs) {
        "Semua rekod servis untuk '$name ($plate)' juga akan dipadam secara kekal."
    } else {
        "All service records for '$name ($plate)' will also be permanently deleted."
    }

    fun deleteRecordMessage(title: String): String = if (isMs) {
        "Rekod '$title' akan dipadam secara kekal."
    } else {
        "Record '$title' will be permanently deleted."
    }

    fun intervalValue(months: Int, formattedKm: String): String = if (isMs) {
        "$months bulan / $formattedKm"
    } else {
        "$months months / $formattedKm"
    }

    fun costYearLabel(year: Int): String = if (isMs) "Kos $year" else "$year Spend"

    fun totalServiceRecords(count: Int, formattedRm: String): String = if (isMs) {
        "Jumlah Rekod Servis: $count rekod ($formattedRm)"
    } else {
        "Total Service Records: $count records ($formattedRm)"
    }

    fun sharePdfTitle(plate: String): String = if (isMs) {
        "Kongsi Laporan Servis PDF ($plate)"
    } else {
        "Share Service History PDF ($plate)"
    }

    fun daysStatus(days: Long): String = when {
        days < 0 -> if (isMs) "lewat ${-days} hari" else "${-days}d overdue"
        days == 0L -> if (isMs) "hari ini" else "today"
        else -> if (isMs) "$days hari lagi" else "in $days days"
    }

    fun kmStatus(kmLeft: Int): String = if (kmLeft <= 0) {
        if (isMs) "melebihi ${-kmLeft} km" else "${-kmLeft} km overdue"
    } else {
        if (isMs) "baki $kmLeft km" else "$kmLeft km left"
    }

    fun expiryLabel(dateStr: String, days: Long): String = when {
        days < 0 -> if (isMs) "$dateStr (Tamat ${-days} hari lepas)" else "$dateStr (Expired ${-days}d ago)"
        days == 0L -> if (isMs) "$dateStr (Tamat hari ini)" else "$dateStr (Expires today)"
        days <= 30 -> if (isMs) "$dateStr ($days hari lagi)" else "$dateStr ($days days left)"
        else -> dateStr
    }

    fun docAlertItem(docLabel: String, days: Long, shortDate: String): String = when {
        days < 0 -> if (isMs) "$docLabel: TAMAT ${-days} hari lepas" else "$docLabel: EXPIRED ${-days}d ago"
        days == 0L -> if (isMs) "$docLabel: TAMAT HARI INI" else "$docLabel: EXPIRES TODAY"
        else -> if (isMs) "$docLabel: $days hari lagi ($shortDate)" else "$docLabel: $days days left ($shortDate)"
    }

    fun recordsCountHeader(vehicleName: String, count: Int): String = if (isMs) {
        "$vehicleName • $count rekod"
    } else {
        "$vehicleName • $count records"
    }

    fun totalPrefix(formattedRm: String): String = if (isMs) "Jumlah: $formattedRm" else "Total: $formattedRm"

    fun noRecordsForVehicle(vehicleName: String): String = if (isMs) {
        "Tiada rekod servis untuk $vehicleName. Tekan + untuk mula atau masukkan rekod lampau."
    } else {
        "No service records for $vehicleName yet. Tap + to add a new or past record."
    }

    fun nextServicePrefix(info: String): String = if (isMs) "Servis seterusnya: $info" else "Next service: $info"

    fun selectedModelLabel(count: Int): String = if (isMs) {
        "Model AI Dipilih ($count tersedia)"
    } else {
        "Selected AI Model ($count available)"
    }

    fun connectedPrefix(email: String): String = if (isMs) "Disambung: $email" else "Connected: $email"

    fun lastSyncPrefix(date: String): String = if (isMs) "Sync terakhir: $date" else "Last sync: $date"

    fun currentVersionInfo(version: String, build: Int): String = if (isMs) {
        "Versi Semasa: v$version (Build $build) • Repo: MuzRC/MyServis"
    } else {
        "Current Version: v$version (Build $build) • Repo: MuzRC/MyServis"
    }

    fun newVersionAvailable(version: String): String = if (isMs) {
        "Versi Baharu Tersedia: v$version"
    } else {
        "New Version Available: v$version"
    }

    fun latestVersionLabel(version: String): String = if (isMs) {
        "Versi Terkini: v$version"
    } else {
        "Latest Version: v$version"
    }

    fun downloadingProgress(progress: Int): String = if (isMs) {
        "Memuat turun... $progress% (boleh matikan skrin)"
    } else {
        "Downloading... $progress% (safe to turn off screen)"
    }

    fun downloadErrorPrefix(msg: String): String = if (isMs) {
        "Ralat muat turun: $msg"
    } else {
        "Download error: $msg"
    }

    fun notifBannerDoc(docLabel: String): String = if (isMs) {
        "Kemas kini tarikh tamat $docLabel baharu — notifikasi kekal sehingga anda tekan Simpan."
    } else {
        "Update the new $docLabel expiry date — notification stays until you tap Save."
    }

    fun msgVehicleDeleted(name: String): String = if (isMs) "$name telah dipadam." else "$name has been deleted."

    fun msgOdoUpdated(km: Int): String = if (isMs) "Odometer dikemas kini ke $km km." else "Odometer updated to $km km."

    fun msgApiKeyValid(count: Int): String = if (isMs) {
        "API Key sah! $count model tersedia dimuat turun."
    } else {
        "Valid API Key! Loaded $count available models."
    }

    fun msgReceiptExtracted(model: String): String = if (isMs) {
        "Resit berjaya diekstrak oleh AI ($model)."
    } else {
        "Receipt extracted by AI ($model)."
    }

    fun msgDriveRestored(vCount: Int, rCount: Int): String = if (isMs) {
        "Dipulihkan: $vCount kenderaan & $rCount rekod."
    } else {
        "Restored: $vCount vehicles & $rCount records."
    }

    fun msgImportSuccess(vCount: Int, rCount: Int): String = if (isMs) {
        "Import berjaya: $vCount kenderaan & $rCount rekod."
    } else {
        "Imported: $vCount vehicles & $rCount records."
    }

    fun msgPdfFailed(err: String?): String = if (isMs) {
        "Gagal menjana PDF: ${err ?: ""}"
    } else {
        "Failed to generate PDF: ${err ?: ""}"
    }

    fun msgUpToDate(version: String): String = if (isMs) {
        "MyServis sudah berada pada versi terkini (v$version)."
    } else {
        "MyServis is already up to date (v$version)."
    }

    fun msgUpdateCheckFailed(err: String?): String = if (isMs) {
        "Gagal semak kemas kini: ${err ?: ""}"
    } else {
        "Update check failed: ${err ?: ""}"
    }

    fun healthKmStatus(remKm: Int): String = if (remKm > 0) {
        if (isMs) "Baki $remKm km" else "$remKm km left"
    } else {
        if (isMs) "Tukar segera (${-remKm} km lewat)" else "Replace soon (${-remKm} km overdue)"
    }

    fun healthMonthStatus(remMonths: Long): String = if (remMonths > 0) {
        if (isMs) "~$remMonths bln lagi" else "~$remMonths mo left"
    } else {
        if (isMs) "Tamat tempoh" else "Due now"
    }

    // Notifications (Phase 4)
    fun notifServiceTitle(isOverdue: Boolean, name: String, plate: String): String = if (isOverdue) {
        if (isMs) "SERVIS LEWAT: $name ($plate)" else "SERVICE OVERDUE: $name ($plate)"
    } else {
        if (isMs) "Peringatan Servis: $name ($plate)" else "Service Reminder: $name ($plate)"
    }

    fun notifServiceDatePart(daysLeft: Long, dateStr: String): String = when {
        daysLeft < 0 -> if (isMs) "Lewat ${-daysLeft} hari ($dateStr)" else "${-daysLeft} days overdue ($dateStr)"
        daysLeft == 0L -> if (isMs) "Tarikh servis HARI INI ($dateStr)" else "Service due TODAY ($dateStr)"
        else -> if (isMs) "Baki $daysLeft hari ($dateStr)" else "$daysLeft days left ($dateStr)"
    }

    fun notifServiceKmPart(kmLeft: Int, targetKm: Int): String = if (kmLeft <= 0) {
        if (isMs) "Melebihi sasaran ${-kmLeft} km (Sasaran $targetKm km)"
        else "Exceeded target by ${-kmLeft} km (Target $targetKm km)"
    } else {
        if (isMs) "Baki $kmLeft km (Sasaran $targetKm km)"
        else "$kmLeft km left (Target $targetKm km)"
    }

    fun notifDocTitle(isRoadtax: Boolean, isOverdue: Boolean, name: String, plate: String): String {
        val docEn = if (isRoadtax) "Roadtax" else "Insurance"
        val docMs = if (isRoadtax) "Roadtax" else "Insurans"
        return if (isOverdue) {
            if (isMs) "${docMs.uppercase()} TAMAT: $name ($plate)"
            else "${docEn.uppercase()} EXPIRED: $name ($plate)"
        } else {
            if (isMs) "$docMs Hampir Tamat: $name"
            else "$docEn Expiring Soon: $name"
        }
    }

    fun notifDocBody(isRoadtax: Boolean, daysLeft: Long, dateStr: String): String {
        val doc = if (isRoadtax) roadtaxWord else insuranceWord
        return when {
            daysLeft < 0 -> if (isMs) "$doc tamat ${-daysLeft} hari lepas ($dateStr)." else "$doc expired ${-daysLeft} days ago ($dateStr)."
            daysLeft == 0L -> if (isMs) "$doc tamat HARI INI ($dateStr)." else "$doc expires TODAY ($dateStr)."
            else -> if (isMs) "$doc tamat dalam $daysLeft hari ($dateStr)." else "$doc expires in $daysLeft days ($dateStr)."
        }
    }

    // Updater (Phase 4)
    fun updateStarting(ver: String): String = if (isMs) "Memulakan muat turun v$ver..." else "Starting download v$ver..."
    fun updateHttpFailed(code: Int): String = if (isMs) "Gagal muat turun APK (HTTP $code)" else "APK download failed (HTTP $code)"
    fun updateDownloadingPct(ver: String, pct: Int): String = if (isMs) "Muat turun MyServis v$ver ($pct%)" else "Downloading MyServis v$ver ($pct%)"
    fun updateDownloadingKb(ver: String, kb: Long): String = if (isMs) "Muat turun MyServis v$ver ($kb KB)" else "Downloading MyServis v$ver ($kb KB)"
    fun updateCompletedTitle(ver: String): String = if (isMs) "Muat Turun Selesai (v$ver)" else "Download Complete (v$ver)"

    // Export PDF (Phase 4)
    fun pdfVehicleMeta(name: String, plate: String, type: String, odo: Int): String = if (isMs) {
        "$name ($plate)  |  Kategori: $type  |  Odometer: $odo km"
    } else {
        "$name ($plate)  |  Type: $type  |  Odometer: $odo km"
    }

    fun pdfSummaryMeta(count: Int, totalCost: Double, costPerKm: Double, generatedDate: String): String = if (isMs) {
        String.format(
            Locale.US,
            "Jumlah Rekod: %d  |  Jumlah Kos: RM %.2f  |  Purata: RM %.2f/km  |  Dijana: %s",
            count, totalCost, costPerKm, generatedDate
        )
    } else {
        String.format(
            Locale.US,
            "Total Records: %d  |  Total Spend: RM %.2f  |  Avg: RM %.2f/km  |  Generated: %s",
            count, totalCost, costPerKm, generatedDate
        )
    }

    fun partsLaborInline(partsRm: String, laborRm: String): String =
        "$pdfPartsShort: $partsRm • $pdfLaborShort: $laborRm"

    fun pdfPartsLaborSummary(partsTotal: Double, laborTotal: Double): String = if (isMs) {
        String.format(
            Locale.US,
            "Pecahan Kos  —  Harga Part: RM %.2f  |  Kos Upah: RM %.2f",
            partsTotal, laborTotal
        )
    } else {
        String.format(
            Locale.US,
            "Cost Breakdown  —  Parts: RM %.2f  |  Labor: RM %.2f",
            partsTotal, laborTotal
        )
    }

    companion object {
        val en = AppStrings(
            language = AppLanguage.EN,
            appName = "MyServis",
            save = "Save",
            cancel = "Cancel",
            delete = "Delete",
            edit = "Edit",
            update = "Update",
            close = "Close",
            add = "Add",
            select = "Select",
            clear = "Clear",
            allow = "Allow",
            signOut = "Sign Out",
            backup = "Backup",
            restore = "Restore",
            done = "Done",
            snooze3Days = "Snooze 3 Days",
            selectDatePlaceholder = "Select date",
            tabHome = "Home",
            tabRecords = "Records",
            tabSettings = "Settings",
            topBarHome = "MyServis",
            topBarRecords = "Service Records",
            topBarSettings = "Settings",
            vehicleTypeCar = "Car",
            vehicleTypeMotorcycle = "Motorcycle",
            vehicleTypeMpvSuv = "MPV/SUV",
            vehicleType4x4 = "4x4",
            addVehicleTitle = "Add Vehicle",
            editVehicleTitle = "Edit Vehicle",
            vehicleNameLabel = "Vehicle Name / Model *",
            vehicleNamePlaceholder = "e.g. Proton Saga MC3",
            plateNumberLabel = "Plate Number *",
            plateNumberPlaceholder = "e.g. SAB1234A",
            vehicleCategoryLabel = "Vehicle Category",
            vehicleEmptyTitle = "No Vehicles Yet",
            vehicleEmptyDescHome = "Add your vehicle model, plate number, and category to start tracking maintenance and reminders.",
            vehicleEmptyDescRecords = "Add a vehicle first to start saving service records and receipt photos.",
            addVehicleButton = "Add Vehicle",
            deleteVehicleTitle = "Delete Vehicle?",
            serviceInfoTitle = "Service Info & Documents",
            currentOdometerLabel = "Current Odometer (km)",
            intervalMonthsLabel = "Interval (Months)",
            intervalKmLabel = "Interval (km)",
            docRemindersTitle = "Document Reminders (Notified 2 Weeks Before)",
            roadtaxExpiryLabel = "Roadtax Expiry Date",
            insuranceExpiryLabel = "Insurance Expiry Date",
            noActiveSchedule = "No active service schedule",
            overdueWarning = "WARNING: SERVICE OVERDUE!",
            dueSoonWarning = "DUE SOON: Upcoming maintenance",
            nextServiceScheduled = "Next Scheduled Service",
            datePrefix = "Date",
            targetOdoPrefix = "Target Odo",
            addServiceBtn = "Add Service",
            infoAndDocsBtn = "Info & Docs",
            serviceInfoSectionTitle = "Service Info & Documents",
            defaultIntervalLabel = "Default Interval",
            roadtaxExpiryRow = "Roadtax Expiry",
            insuranceExpiryRow = "Insurance Expiry",
            notSet = "Not set",
            totalAllLabel = "All-Time",
            costPerKmLabel = "Cost / km",
            last6MonthsSpendTitle = "Last 6 Months Spending",
            componentHealthTitle = "Component Health",
            costByCategoryTitle = "Spending by Category",
            manageVehicleTitle = "Vehicle & Reports",
            exportPdfBtn = "Export Service History (PDF)",
            editBasicInfoBtn = "Edit Info",
            updateOdoDialogTitle = "Update Odometer",
            updateOdoInputLabel = "Current Odometer Reading (km)",
            noRecordShort = "No record",
            searchRecordsPlaceholder = "Search workshop, parts, battery, category...",
            allYears = "All Years",
            deleteRecordTitle = "Delete Service Record?",
            savedReceiptTitle = "Saved Receipt Image",
            viewReceiptBtn = "View Receipt",
            newRecordTitle = "New Service Record",
            editRecordTitle = "Edit Service Record",
            aiReceiptExtractorTitle = "AI Receipt Scanner (Google AI Studio)",
            analyzingReceipt = "Analyzing receipt image...",
            cameraAiBtn = "Camera AI",
            galleryAiBtn = "Gallery AI",
            receiptAttachedMsg = "Compressed receipt image attached.",
            quickTemplatesLabel = "Quick Templates",
            vehicleFieldLabel = "Vehicle",
            serviceTitleLabel = "Service Title *",
            serviceTitlePlaceholder = "e.g. 10,000 km Engine Oil Service",
            categoryFieldLabel = "Category",
            serviceDateLabel = "Service Date (Past dates supported)",
            costRmLabel = "Cost (RM) *",
            odometerKmLabel = "Odometer (km)",
            workshopLabel = "Workshop / Service Center",
            notesLabel = "Notes / Parts Replaced",
            scheduleNextTitle = "Schedule Next Reminder",
            scheduleNextSubtitle = "Notifies 2 weeks before due date or mileage",
            nextServiceDateLabel = "Next Service Date",
            nextMileageLabel = "Next Target Mileage (km)",
            nextMileagePlaceholder = "Enter odometer above to auto-calculate",
            languageSectionTitle = "Language",
            languageSubtitle = "Choose your preferred display language.",
            languageEnglish = "English",
            languageMalay = "Bahasa Melayu",
            appearanceSectionTitle = "Appearance & Theme",
            themeSystem = "System",
            themeLight = "Light",
            themeDark = "Dark",
            aiStudioSectionTitle = "Google AI Studio (Receipt Scanner)",
            apiKeyLabel = "Google AI Studio API Key",
            toggleKeyDesc = "Toggle Key Visibility",
            testingApiKey = "Testing key & fetching models...",
            testApiKeyBtn = "Test API Key & Load Models",
            selectAiModelPlaceholder = "Select AI model",
            aiStudioHint = "Enter your API Key and tap the button above to load all available Gemini models.",
            driveSectionTitle = "Google Drive Cloud Sync (Optional)",
            driveDesc = "Backups are stored privately in your Google Drive appDataFolder. Optional — all data stays permanently on your device.",
            connectDriveBtn = "Connect Google Drive Account",
            autoSyncLabel = "Auto-Sync after every change",
            localBackupSectionTitle = "Local Backup & Export",
            exportJsonBtn = "Export JSON",
            importJsonBtn = "Import JSON",
            exportCsvBtn = "Export All Records to CSV (Excel)",
            shareJsonTitle = "Save MyServis JSON Backup",
            shareCsvTitle = "Export Service Records (CSV / Excel)",
            appUpdateSectionTitle = "App Updates (GitHub)",
            checkingGithub = "Checking GitHub...",
            checkUpdateBtn = "Check for Updates",
            downloadInstallBtn = "Download & Install (Background)",
            openApkInstallerBtn = "Open APK Installer",
            permissionsSectionTitle = "Permissions & Reminders",
            permissionsBtn = "Permissions",
            checkNotifBtn = "Test Alerts",
            welcomeTitle = "Welcome to MyServis",
            welcomeDesc = "Grant these essential permissions so service reminders, AI receipt scanning, and background updates work seamlessly.",
            permNotifTitle = "Reminder Notifications",
            permNotifDesc = "Alerts 2 weeks before service, overdue warnings, and download progress.",
            permCameraTitle = "Camera (AI Receipt Scanner)",
            permCameraDesc = "Capture workshop receipts for automatic Gemini AI extraction.",
            permExactAlarmTitle = "Exact Alarms",
            permExactAlarmDesc = "Ensure service reminders are delivered right on schedule.",
            permInstallTitle = "Install APK Updates",
            permInstallDesc = "Automatically open the installer after downloading updates from GitHub.",
            permBatteryTitle = "Ignore Battery Optimization",
            permBatteryDesc = "Prevent background update downloads from stopping when the screen is off.",
            grantedDesc = "Granted",
            requestNotifCameraBtn = "Allow Notifications & Camera",
            startUsingAppBtn = "Get Started",
            notifBannerService = "Completing service reminder — notification stays until you tap Save.",
            roadtaxWord = "Roadtax",
            insuranceWord = "Insurance",
            msgVehicleSaved = "Vehicle information saved.",
            msgRecordSaved = "Service record saved.",
            msgRecordDeleted = "Service record deleted.",
            msgApiKeyInvalid = "Invalid API Key.",
            msgReceiptSavedNoAi = "Receipt saved. Set your Gemini API Key & Model in Settings for AI scanning.",
            msgReceiptReadError = "Failed to read receipt image.",
            msgReceiptExtractFailed = "Failed to extract receipt details.",
            msgReceiptAttached = "Compressed receipt image attached.",
            msgReceiptSaveFailed = "Failed to save receipt image.",
            msgDriveDisconnected = "Google Drive account disconnected.",
            msgDriveBackupSuccess = "Backup synced to Google Drive (appDataFolder).",
            msgDriveBackupFailed = "Failed to sync to Google Drive.",
            msgDriveRestoreFailed = "Failed to restore from Google Drive.",
            msgJsonExportFailed = "Failed to export JSON.",
            msgCsvExportFailed = "Failed to export CSV.",
            msgJsonReadFailed = "Failed to read JSON file.",
            msgJsonInvalid = "Invalid JSON backup file.",
            msgReminderChecked = "Service reminder check completed.",
            notifChannelRemindersName = "Service & Document Reminders",
            notifChannelRemindersDesc = "Alerts 2 weeks before service, overdue notices, roadtax & insurance.",
            notifSnoozedToast = "Reminder snoozed for 3 days & record updated.",
            updateChannelName = "App Updates",
            updateChannelDesc = "Download status for MyServis APK updates.",
            updateNotifTitle = "MyServis Update",
            updateFailedTitle = "Download Failed",
            updateEmptyBody = "Downloaded file is empty.",
            updateCompletedBody = "Tap to install if the installer does not open automatically.",
            updateNetworkError = "Network error while downloading.",
            updateDefaultVer = "latest",
            backupInvalidError = "Invalid backup file.",
            backupWrongAppError = "JSON file is not a valid MyServis backup.",
            csvHeader = "Vehicle,Plate Number,Service Date,Title,Category,Odometer (km),Total Cost (RM),Parts Cost (RM),Labor Cost (RM),Workshop,Next Service Date,Next Odometer,Notes",
            pdfReportTitle = "VEHICLE SERVICE HISTORY REPORT",
            pdfColDate = "Date",
            pdfColServiceWorkshop = "Service & Workshop",
            pdfColCategory = "Category",
            pdfColOdometer = "Odometer",
            pdfColCost = "Cost (RM)",
            pdfWorkshopPrefix = "Workshop",
            calculatorTitle = "Calculator",
            useTotalBtn = "Use Total",
            openCalculatorDesc = "Open Calculator",
            beltSubCategoriesTitle = "Belting Items Replaced",
            beltSubCategoriesHint = "Tap items to add or remove from notes",
            partsCostRmLabel = "Parts (RM)",
            laborCostRmLabel = "Labor (RM)",
            totalCostAutoLabel = "Total Cost",
            partsVsLaborTitle = "Parts vs Labor Spend",
            partsLabel = "Parts Cost",
            laborLabel = "Labor Cost",
            unsplitLegacyLabel = "Unsplit / Legacy",
            partsLaborEmptyHint = "Enter Parts & Labor costs in service records to track the breakdown.",
            pdfPartsShort = "Parts",
            pdfLaborShort = "Labor",
            // AMOLED Dark Tonal Minimalism
            badgeActive = "ACTIVE",
            badgeReady = "READY",
            badgeDueSoon = "DUE SOON",
            badgeOverdue = "OVERDUE",
            badgeNoSchedule = "NO PLAN",
            badgeComplete = "READY",
            badgePending = "SETUP",
            badgeConnected = "SYNCED",
            badgeLocalOnly = "LOCAL",
            badgeUpdateReady = "UPDATE",
            badgeUpToDate = "LATEST",
            badgeLiveDownload = "LIVE",
            showDetails = "Expand",
            hideDetails = "Collapse",
            allCategories = "All",
            filterRecent = "Recent",
            filterArchive = "Archive",
            filterAll = "All",
            analyticsTitle = "Analytics & Trends",
            quickActionsTitle = "Quick Actions",
            permissionsSummaryTitle = "System Permissions",
            backupTabLocal = "Local",
            backupTabCloud = "Cloud",
            helpCostPerKmTitle = "Cost per Kilometer",
            helpCostPerKmBody = "Estimated average maintenance cost per km based on your recorded service spending and distance span between odometer readings.",
            helpPartsVsLaborTitle = "Parts vs Labor Breakdown",
            helpPartsVsLaborBody = "Compares how much you spend on replacement parts versus workshop labor charges. Older records entered without a split appear under Legacy.",
            helpComponentHealthTitle = "Component Health Estimate",
            helpComponentHealthBody = "Tracks remaining life of key wear items (engine oil, belting, battery, brakes, etc.) based on both elapsed months and kilometers driven since your last record.",
            helpByokTitle = "Bring Your Own Key (BYOK)",
            helpByokBody = "Your Google AI Studio API Key is encrypted on your device and never hardcoded in the app. Used only when you scan workshop receipts.",
            helpDriveAppDataTitle = "Google Drive appDataFolder",
            helpDriveAppDataBody = "Backups are saved in a private, hidden app folder inside your own Google Drive account. MyServis cannot access any other Drive files.",
            helpBackgroundUpdateTitle = "Background APK Updater",
            helpBackgroundUpdateBody = "Downloads updates from GitHub via a foreground service so transfers continue even when the screen turns off, then launches the installer automatically.",
            helpExactAlarmTitle = "Exact Alarm Permission",
            helpExactAlarmBody = "Allows Android to trigger service, roadtax, and insurance reminders right on schedule without battery delay.",
            registrationDateLabel = "Registration Date (Optional)",
            registrationDateRow = "Registration Date",
            vehicleAgeLabel = "Vehicle Age",
            ageCategoryNew = "NEW",
            ageCategoryMid = "MID-AGE",
            ageCategoryOlder = "OLDER",
            ageCategoryClassic = "CLASSIC"
        )

        val ms = AppStrings(
            language = AppLanguage.MS,
            appName = "MyServis",
            save = "Simpan",
            cancel = "Batal",
            delete = "Padam",
            edit = "Edit",
            update = "Kemaskini",
            close = "Tutup",
            add = "Tambah",
            select = "Pilih",
            clear = "Kosongkan",
            allow = "Benar",
            signOut = "Keluar",
            backup = "Backup",
            restore = "Pulih",
            done = "Sudah",
            snooze3Days = "Tangguh 3 Hari",
            selectDatePlaceholder = "Pilih tarikh",
            tabHome = "Utama",
            tabRecords = "Rekod",
            tabSettings = "Tetapan",
            topBarHome = "MyServis",
            topBarRecords = "Rekod Servis",
            topBarSettings = "Tetapan",
            vehicleTypeCar = "Kereta",
            vehicleTypeMotorcycle = "Motosikal",
            vehicleTypeMpvSuv = "MPV/SUV",
            vehicleType4x4 = "4x4",
            addVehicleTitle = "Tambah Kenderaan",
            editVehicleTitle = "Edit Kenderaan",
            vehicleNameLabel = "Nama / Model Kenderaan *",
            vehicleNamePlaceholder = "Contoh: Proton Saga MC3",
            plateNumberLabel = "Nombor Plat *",
            plateNumberPlaceholder = "Contoh: SAB1234A",
            vehicleCategoryLabel = "Kategori Kenderaan",
            vehicleEmptyTitle = "Belum Ada Kenderaan",
            vehicleEmptyDescHome = "Masukkan nama model, nombor plat dan kategori kenderaan pertama anda untuk mula merekod servis.",
            vehicleEmptyDescRecords = "Tambah kenderaan dahulu untuk mula menyimpan rekod servis dan gambar resit.",
            addVehicleButton = "Tambah Kenderaan",
            deleteVehicleTitle = "Padam Kenderaan?",
            serviceInfoTitle = "Info Servis & Dokumen",
            currentOdometerLabel = "Odometer Semasa (km)",
            intervalMonthsLabel = "Selang (Bulan)",
            intervalKmLabel = "Selang (km)",
            docRemindersTitle = "Peringatan Dokumen (Notifikasi 2 Minggu Sebelum)",
            roadtaxExpiryLabel = "Tarikh Tamat Roadtax",
            insuranceExpiryLabel = "Tarikh Tamat Insurans",
            noActiveSchedule = "Tiada jadual servis aktif",
            overdueWarning = "AMARAN: SERVIS MELEBIHI JANGKAMASA!",
            dueSoonWarning = "HAMPIR TIBA: Servis dalam masa terdekat",
            nextServiceScheduled = "Servis Seterusnya Dijadualkan",
            datePrefix = "Tarikh",
            targetOdoPrefix = "Sasaran Odo",
            addServiceBtn = "Tambah Servis",
            infoAndDocsBtn = "Info & Dokumen",
            serviceInfoSectionTitle = "Info Servis & Dokumen",
            defaultIntervalLabel = "Selang Servis Lalai",
            roadtaxExpiryRow = "Tamat Roadtax",
            insuranceExpiryRow = "Tamat Insurans",
            notSet = "Belum ditetapkan",
            totalAllLabel = "Jumlah Semua",
            costPerKmLabel = "Kos / km",
            last6MonthsSpendTitle = "Perbelanjaan 6 Bulan Terkini",
            componentHealthTitle = "Jangka Hayat Komponen",
            costByCategoryTitle = "Pecahan Kos Mengikut Kategori",
            manageVehicleTitle = "Urus Kenderaan & Laporan",
            exportPdfBtn = "Eksport Laporan Sejarah Servis (PDF)",
            editBasicInfoBtn = "Edit Info",
            updateOdoDialogTitle = "Kemas Kini Odometer",
            updateOdoInputLabel = "Bacaan Odometer Semasa (km)",
            noRecordShort = "Tiada rekod",
            searchRecordsPlaceholder = "Cari bengkel, alat ganti, bateri, kategori...",
            allYears = "Semua Tahun",
            deleteRecordTitle = "Padam Rekod Servis?",
            savedReceiptTitle = "Gambar Resit Disimpan",
            viewReceiptBtn = "Lihat Resit",
            newRecordTitle = "Rekod Servis Baharu",
            editRecordTitle = "Edit Rekod Servis",
            aiReceiptExtractorTitle = "Pengekstrak Resit AI (Google AI Studio)",
            analyzingReceipt = "Menganalisis gambar resit...",
            cameraAiBtn = "Kamera AI",
            galleryAiBtn = "Galeri AI",
            receiptAttachedMsg = "Gambar resit mampat dilampirkan.",
            quickTemplatesLabel = "Templat Pantas",
            vehicleFieldLabel = "Kenderaan",
            serviceTitleLabel = "Tajuk Servis *",
            serviceTitlePlaceholder = "Contoh: Servis Minyak Enjin 10,000 km",
            categoryFieldLabel = "Kategori",
            serviceDateLabel = "Tarikh Servis (Boleh pilih tarikh lalu)",
            costRmLabel = "Kos (RM) *",
            odometerKmLabel = "Odometer (km)",
            workshopLabel = "Nama Bengkel / Pusat Servis",
            notesLabel = "Nota / Senarai Alat Ganti",
            scheduleNextTitle = "Jadualkan Peringatan Seterusnya",
            scheduleNextSubtitle = "Notifikasi 2 minggu sebelum tarikh / mileage",
            nextServiceDateLabel = "Tarikh Servis Seterusnya",
            nextMileageLabel = "Anggaran Mileage Seterusnya (km)",
            nextMileagePlaceholder = "Isi odometer di atas untuk kiraan automatik",
            languageSectionTitle = "Bahasa",
            languageSubtitle = "Pilih bahasa paparan aplikasi.",
            languageEnglish = "English",
            languageMalay = "Bahasa Melayu",
            appearanceSectionTitle = "Penampilan & Tema",
            themeSystem = "Sistem",
            themeLight = "Cerah",
            themeDark = "Gelap",
            aiStudioSectionTitle = "Google AI Studio (Pengekstrak Resit)",
            apiKeyLabel = "API Key Google AI Studio",
            toggleKeyDesc = "Tunjuk Key",
            testingApiKey = "Menguji Key & Muat Turun Model...",
            testApiKeyBtn = "Uji API Key & Muat Turun Model",
            selectAiModelPlaceholder = "Pilih model AI",
            aiStudioHint = "Masukkan API Key & tekan butang di atas untuk memuat turun semua model Gemini yang tersedia.",
            driveSectionTitle = "Sync Cloud Google Drive (Opsyenal)",
            driveDesc = "Fail backup disimpan dalam ruang khas aplikasi (appDataFolder) Google Drive anda. Fungsi ini pilihan — semua data tetap disimpan kekal di telefon.",
            connectDriveBtn = "Sambung Akaun Google Drive",
            autoSyncLabel = "Auto-Sync selepas setiap rekod",
            localBackupSectionTitle = "Backup & Eksport Lokal",
            exportJsonBtn = "Eksport JSON",
            importJsonBtn = "Import JSON",
            exportCsvBtn = "Eksport Semua Rekod ke CSV (Excel)",
            shareJsonTitle = "Simpan Backup JSON MyServis",
            shareCsvTitle = "Eksport Rekod Servis (CSV / Excel)",
            appUpdateSectionTitle = "Kemas Kini Aplikasi (GitHub)",
            checkingGithub = "Menyemak GitHub...",
            checkUpdateBtn = "Semak Kemas Kini",
            downloadInstallBtn = "Muat Turun & Pasang (Latar Belakang)",
            openApkInstallerBtn = "Buka Pemasangan APK",
            permissionsSectionTitle = "Kebenaran & Peringatan",
            permissionsBtn = "Kebenaran",
            checkNotifBtn = "Semak Notif",
            welcomeTitle = "Selamat Datang ke MyServis",
            welcomeDesc = "Benarkan akses penting di bawah supaya peringatan servis, imbasan resit AI & kemas kini latar belakang berjalan lancar.",
            permNotifTitle = "Notifikasi Peringatan",
            permNotifDesc = "Amaran 2 minggu sebelum servis, lewat tarikh & kemajuan muat turun.",
            permCameraTitle = "Kamera (Imbas Resit AI)",
            permCameraDesc = "Ambil gambar resit bengkel untuk pengekstrak automatik Gemini AI.",
            permExactAlarmTitle = "Penggera Tepat (Exact Alarm)",
            permExactAlarmDesc = "Pastikan notifikasi servis dihantar tepat pada harinya.",
            permInstallTitle = "Pasang Kemas Kini APK",
            permInstallDesc = "Buka skrin pemasangan secara automatik selepas muat turun dari GitHub.",
            permBatteryTitle = "Abaikan Optimasi Bateri",
            permBatteryDesc = "Supaya muat turun update tidak terputus walaupun skrin telefon dimatikan.",
            grantedDesc = "Dibenarkan",
            requestNotifCameraBtn = "Minta Kebenaran Notifikasi & Kamera",
            startUsingAppBtn = "Mula Guna MyServis",
            notifBannerService = "Menyelesaikan peringatan servis — notifikasi kekal sehingga anda tekan Simpan.",
            roadtaxWord = "Roadtax",
            insuranceWord = "Insurans",
            msgVehicleSaved = "Maklumat kenderaan disimpan.",
            msgRecordSaved = "Rekod servis berjaya disimpan.",
            msgRecordDeleted = "Rekod servis dipadam.",
            msgApiKeyInvalid = "API Key tidak sah.",
            msgReceiptSavedNoAi = "Gambar resit disimpan. Sila tetapkan API Key & Model Gemini di Tetapan untuk imbasan automatik.",
            msgReceiptReadError = "Gagal membaca gambar resit.",
            msgReceiptExtractFailed = "Gagal mengekstrak resit.",
            msgReceiptAttached = "Gambar resit dimampat & dilampirkan.",
            msgReceiptSaveFailed = "Gagal menyimpan gambar resit.",
            msgDriveDisconnected = "Akaun Google Drive dinyahsambung.",
            msgDriveBackupSuccess = "Backup berjaya di-sync ke Google Drive (appDataFolder).",
            msgDriveBackupFailed = "Gagal sync ke Google Drive.",
            msgDriveRestoreFailed = "Gagal memulihkan dari Google Drive.",
            msgJsonExportFailed = "Gagal eksport JSON.",
            msgCsvExportFailed = "Gagal eksport CSV.",
            msgJsonReadFailed = "Gagal membaca fail JSON.",
            msgJsonInvalid = "Fail JSON tidak sah.",
            msgReminderChecked = "Semakan peringatan servis dijalankan.",
            notifChannelRemindersName = "Peringatan Servis & Dokumen",
            notifChannelRemindersDesc = "Notifikasi 2 minggu sebelum servis, lewat tempoh, roadtax & insurans.",
            notifSnoozedToast = "Peringatan ditangguhkan 3 hari & rekod dikemas kini.",
            updateChannelName = "Kemas Kini Aplikasi",
            updateChannelDesc = "Status muat turun fail pemasangan APK MyServis.",
            updateNotifTitle = "Kemas Kini MyServis",
            updateFailedTitle = "Muat Turun Gagal",
            updateEmptyBody = "Fail muat turun kosong.",
            updateCompletedBody = "Ketik untuk pasang jika tetingkap pemasangan tidak terbuka automatik.",
            updateNetworkError = "Ralat rangkaian semasa muat turun.",
            updateDefaultVer = "baharu",
            backupInvalidError = "Fail backup tidak sah.",
            backupWrongAppError = "Struktur fail JSON bukan daripada MyServis.",
            csvHeader = "Kenderaan,No Plat,Tarikh Servis,Tajuk,Kategori,Odometer (km),Jumlah Kos (RM),Harga Part (RM),Kos Upah (RM),Bengkel,Servis Seterusnya,Odometer Seterusnya,Nota",
            pdfReportTitle = "LAPORAN SEJARAH SERVIS KENDERAAN",
            pdfColDate = "Tarikh",
            pdfColServiceWorkshop = "Servis & Bengkel",
            pdfColCategory = "Kategori",
            pdfColOdometer = "Odometer",
            pdfColCost = "Kos (RM)",
            pdfWorkshopPrefix = "Bengkel",
            calculatorTitle = "Kalkulator",
            useTotalBtn = "Guna Jumlah",
            openCalculatorDesc = "Buka Kalkulator",
            beltSubCategoriesTitle = "Item Belting Ditukar",
            beltSubCategoriesHint = "Ketik item untuk tambah atau buang pada nota",
            partsCostRmLabel = "Harga Part (RM)",
            laborCostRmLabel = "Kos Upah (RM)",
            totalCostAutoLabel = "Jumlah Kos",
            partsVsLaborTitle = "Harga Part vs Kos Upah",
            partsLabel = "Harga Part",
            laborLabel = "Kos Upah",
            unsplitLegacyLabel = "Belum Dipecah",
            partsLaborEmptyHint = "Isi Harga Part & Kos Upah dalam rekod servis untuk lihat pecahan di sini.",
            pdfPartsShort = "Part",
            pdfLaborShort = "Upah",
            // AMOLED Dark Tonal Minimalism
            badgeActive = "AKTIF",
            badgeReady = "SEDIA",
            badgeDueSoon = "HAMPIR",
            badgeOverdue = "LEWAT",
            badgeNoSchedule = "TIADA",
            badgeComplete = "LENGKAP",
            badgePending = "SEMAK",
            badgeConnected = "AKTIF",
            badgeLocalOnly = "LOKAL",
            badgeUpdateReady = "BAHARU",
            badgeUpToDate = "TERKINI",
            badgeLiveDownload = "MUAT TURUN",
            showDetails = "Buka",
            hideDetails = "Lipat",
            allCategories = "Semua",
            filterRecent = "Terkini",
            filterArchive = "Arkib",
            filterAll = "Semua",
            analyticsTitle = "Analitik & Tren",
            quickActionsTitle = "Tindakan Pantas",
            permissionsSummaryTitle = "Kebenaran Sistem",
            backupTabLocal = "Lokal",
            backupTabCloud = "Awan",
            helpCostPerKmTitle = "Kos Setiap Kilometer",
            helpCostPerKmBody = "Anggaran purata kos penyelenggaraan bagi setiap km berdasarkan jumlah perbelanjaan servis dan jarak bacaan odometer yang direkodkan.",
            helpPartsVsLaborTitle = "Pecahan Harga Part vs Upah",
            helpPartsVsLaborBody = "Membandingkan perbelanjaan alat ganti dengan upah bengkel. Rekod lama yang tidak dipecahkan akan dipaparkan di bawah Belum Dipecah.",
            helpComponentHealthTitle = "Anggaran Hayat Komponen",
            helpComponentHealthBody = "Memantau baki jangka hayat komponen utama (minyak enjin, belting, bateri, brek dan lain-lain) mengikut tempoh bulan dan jarak km sejak rekod terakhir.",
            helpByokTitle = "Guna Kunci Sendiri (BYOK)",
            helpByokBody = "API Key Google AI Studio disimpan secara disulitkan di telefon anda sahaja dan tidak ditanam dalam kod aplikasi. Digunakan hanya semasa mengimbas resit.",
            helpDriveAppDataTitle = "Google Drive appDataFolder",
            helpDriveAppDataBody = "Backup disimpan dalam folder aplikasi peribadi dan tersembunyi di Google Drive anda. MyServis tidak boleh membaca fail Drive anda yang lain.",
            helpBackgroundUpdateTitle = "Kemas Kini APK Latar Belakang",
            helpBackgroundUpdateBody = "Memuat turun fail APK dari GitHub melalui servis latar hadapan supaya tidak terputus walaupun skrin dimatikan, kemudian membuka pemasang secara automatik.",
            helpExactAlarmTitle = "Kebenaran Penggera Tepat",
            helpExactAlarmBody = "Membolehkan Android menghantar notifikasi peringatan servis, roadtax dan insurans tepat pada masanya tanpa sekatan bateri.",
            registrationDateLabel = "Tarikh Pendaftaran (Opsyenal)",
            registrationDateRow = "Tarikh Pendaftaran",
            vehicleAgeLabel = "Umur Kenderaan",
            ageCategoryNew = "BARU",
            ageCategoryMid = "SEDERHANA",
            ageCategoryOlder = "LAMA",
            ageCategoryClassic = "ANTIK"
        )
    }
}

object AppStringsProvider {
    fun forLanguage(lang: AppLanguage): AppStrings =
        if (lang == AppLanguage.MS) AppStrings.ms else AppStrings.en

    fun forContext(context: Context): AppStrings =
        forLanguage(PrefsManager.getSavedLanguage(context))
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }
val LocalAppStrings = staticCompositionLocalOf { AppStrings.en }
