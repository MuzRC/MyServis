package com.muzrc.myservis.updater

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import com.muzrc.myservis.BuildConfig
import com.muzrc.myservis.ui.i18n.AppStrings
import com.muzrc.myservis.ui.i18n.AppStringsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

sealed class DownloadState {
    data object Idle : DownloadState()
    data class Downloading(val progress: Int, val downloadedBytes: Long, val totalBytes: Long) : DownloadState()
    data class Completed(
        val apkPath: String,
        val versionName: String = "",
        val completedAtMillis: Long = System.currentTimeMillis()
    ) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class ApkDownloadService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var activeDownloadUrl: String? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
        val s = AppStringsProvider.forContext(this)
        val versionName = intent.getStringExtra(EXTRA_VERSION) ?: s.updateDefaultVer

        // Avoid restarting or overlapping if the same APK is already downloading
        if (downloadJob?.isActive == true && activeDownloadUrl == url) {
            return START_NOT_STICKY
        }

        createChannel(this)
        acquireLocks()

        val initialNotif = buildProgressNotification(s, s.updateStarting(versionName), 0, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, initialNotif)
        }

        activeDownloadUrl = url
        downloadJob?.cancel()
        downloadJob = serviceScope.launch {
            try {
                downloadAndInstall(url, versionName, s)
            } finally {
                activeDownloadUrl = null
                releaseLocks()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private suspend fun downloadAndInstall(url: String, versionName: String, s: AppStrings) {
        val updateDir = File(cacheDir, "updates").apply { mkdirs() }
        val safeVersion = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val apkFile = File(updateDir, "MyServis_v${safeVersion}.apk")
        val partFile = File(updateDir, "MyServis_v${safeVersion}.apk.part")

        try {
            if (partFile.exists()) partFile.delete()
            _pendingAutoInstallPath.value = null
            _state.value = DownloadState.Downloading(0, 0L, -1L)

            val request = Request.Builder()
                .url(url)
                .header("Cache-Control", "no-cache")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val msg = s.updateHttpFailed(response.code)
                    _state.value = DownloadState.Error(msg)
                    postFinalNotification(s.updateFailedTitle, msg, null)
                    return
                }

                val body = response.body ?: run {
                    _state.value = DownloadState.Error(s.updateEmptyBody)
                    postFinalNotification(s.updateFailedTitle, s.updateEmptyBody, null)
                    return
                }

                val totalBytes = body.contentLength()
                var downloaded = 0L
                var lastProgress = -1
                var lastNotifyTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val progress = if (totalBytes > 0L) {
                                ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            } else {
                                0
                            }
                            val now = System.currentTimeMillis()
                            val shouldUpdate = (progress != lastProgress && now - lastNotifyTime >= 350L) ||
                                (totalBytes <= 0L && now - lastNotifyTime >= 600L) ||
                                (totalBytes > 0L && progress == 100 && lastProgress != 100)

                            if (shouldUpdate) {
                                lastProgress = progress
                                lastNotifyTime = now
                                _state.value = DownloadState.Downloading(progress, downloaded, totalBytes)
                                val label = if (totalBytes > 0L) {
                                    s.updateDownloadingPct(versionName, progress)
                                } else {
                                    s.updateDownloadingKb(versionName, downloaded / 1024L)
                                }
                                notifySafely(NOTIF_ID, buildProgressNotification(s, label, progress, totalBytes <= 0L))
                            }
                        }
                        output.flush()
                        runCatching { output.fd.sync() }
                    }
                }

                // Verify complete, non-empty download before finalizing APK
                if (downloaded <= 0L || (totalBytes > 0L && downloaded < totalBytes)) {
                    partFile.delete()
                    _state.value = DownloadState.Error(s.updateEmptyBody)
                    postFinalNotification(s.updateFailedTitle, s.updateEmptyBody, null)
                    return
                }

                // Clean older cached APKs and atomically promote .part -> .apk
                updateDir.listFiles()?.forEach { old ->
                    if (old.name != partFile.name && old.name.endsWith(".apk")) {
                        runCatching { old.delete() }
                    }
                }
                if (apkFile.exists()) apkFile.delete()
                val renamed = partFile.renameTo(apkFile)
                if (!renamed) {
                    partFile.copyTo(apkFile, overwrite = true)
                    partFile.delete()
                }

                val finalPath = apkFile.absolutePath
                _state.value = DownloadState.Completed(finalPath, versionName)
                _pendingAutoInstallPath.value = finalPath

                val installIntent = createInstallIntent(this, apkFile)
                postFinalNotification(
                    s.updateCompletedTitle(versionName),
                    s.updateCompletedBody,
                    installIntent
                )

                // Trigger auto-install safely on Main thread if screen is interactive & permission granted
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                if (pm.isInteractive && packageManager.canRequestPackageInstalls()) {
                    val launched = withContext(Dispatchers.Main) {
                        if (consumePendingAutoInstall(finalPath)) {
                            launchInstallerSafely(this@ApkDownloadService, apkFile)
                        } else {
                            false
                        }
                    }
                    if (!launched) {
                        // Keep pending so UI can trigger once when user returns to Settings
                        _pendingAutoInstallPath.value = finalPath
                    }
                }
            }
        } catch (ce: CancellationException) {
            runCatching { if (partFile.exists()) partFile.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { if (partFile.exists()) partFile.delete() }
            val msg = e.localizedMessage ?: s.updateNetworkError
            _state.value = DownloadState.Error(msg)
            postFinalNotification(s.updateFailedTitle, msg, null)
        }
    }

    private fun buildProgressNotification(
        s: AppStrings,
        text: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle(s.updateNotifTitle)
        .setContentText(text)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setProgress(100, progress, indeterminate)
        .build()

    private fun postFinalNotification(title: String, text: String, installIntent: Intent?) {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (installIntent != null) {
            val pi = PendingIntent.getActivity(
                this,
                NOTIF_DONE_ID,
                installIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setContentIntent(pi)
        }
        notifySafely(NOTIF_DONE_ID, builder.build())
    }

    private fun notifySafely(id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(this).notify(id, notification)
    }

    @Suppress("DEPRECATION")
    private fun acquireLocks() {
        releaseLocks()
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyServis::ApkDownloadWakeLock").apply {
                setReferenceCounted(false)
                acquire(20 * 60 * 1000L)
            }
        }
        runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm.createWifiLock(mode, "MyServis::ApkDownloadWifiLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
        wifiLock = null
    }

    override fun onDestroy() {
        downloadJob?.cancel()
        releaseLocks()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "myservis_apk_updates"
        private const val NOTIF_ID = 4401
        private const val NOTIF_DONE_ID = 4402
        private const val EXTRA_URL = "extra_apk_url"
        private const val EXTRA_VERSION = "extra_apk_version"

        private val _state = MutableStateFlow<DownloadState>(DownloadState.Idle)
        val state: StateFlow<DownloadState> = _state.asStateFlow()

        private val _pendingAutoInstallPath = MutableStateFlow<String?>(null)
        val pendingAutoInstallPath: StateFlow<String?> = _pendingAutoInstallPath.asStateFlow()

        fun consumePendingAutoInstall(path: String): Boolean {
            return _pendingAutoInstallPath.compareAndSet(path, null)
        }

        fun resetState() {
            _pendingAutoInstallPath.value = null
            _state.value = DownloadState.Idle
        }

        fun createChannel(context: Context) {
            val s = AppStringsProvider.forContext(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                s.updateChannelName,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = s.updateChannelDesc
            }
            nm.createNotificationChannel(ch)
        }

        fun start(context: Context, apkUrl: String, versionName: String) {
            val intent = Intent(context, ApkDownloadService::class.java).apply {
                putExtra(EXTRA_URL, apkUrl)
                putExtra(EXTRA_VERSION, versionName)
            }
            context.startForegroundService(intent)
        }

        fun createInstallIntent(context: Context, apkFile: File): Intent {
            val uri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }

        fun launchInstallerSafely(context: Context, apkFile: File): Boolean {
            if (!apkFile.exists() || apkFile.length() <= 0L) return false
            if (!context.packageManager.canRequestPackageInstalls()) {
                runCatching {
                    val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(permIntent)
                }
                return false
            }
            return runCatching {
                context.startActivity(createInstallIntent(context, apkFile))
                true
            }.getOrDefault(false)
        }
    }
}
