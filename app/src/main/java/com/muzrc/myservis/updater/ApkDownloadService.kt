package com.muzrc.myservis.updater

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import com.muzrc.myservis.BuildConfig
import com.muzrc.myservis.ui.i18n.AppStrings
import com.muzrc.myservis.ui.i18n.AppStringsProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed class DownloadState {
    data object Idle : DownloadState()
    data class Downloading(val progress: Int, val downloadedBytes: Long, val totalBytes: Long) : DownloadState()
    data class Completed(val apkPath: String) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class ApkDownloadService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
        val s = AppStringsProvider.forContext(this)
        val versionName = intent.getStringExtra(EXTRA_VERSION) ?: s.updateDefaultVer

        createChannel(this)
        acquireWakeLock()

        val initialNotif = buildProgressNotification(s, s.updateStarting(versionName), 0, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, initialNotif)
        }

        downloadJob?.cancel()
        downloadJob = serviceScope.launch {
            downloadAndInstall(url, versionName, s)
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun downloadAndInstall(url: String, versionName: String, s: AppStrings) {
        try {
            _state.value = DownloadState.Downloading(0, 0L, -1L)
            val request = Request.Builder().url(url).get().build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val msg = s.updateHttpFailed(response.code)
                    _state.value = DownloadState.Error(msg)
                    postFinalNotification(s.updateFailedTitle, msg, null)
                    return
                }

                val body = response.body ?: run {
                    _state.value = DownloadState.Error(s.updateEmptyBody)
                    return
                }

                val totalBytes = body.contentLength()
                val updateDir = File(cacheDir, "updates").apply { mkdirs() }
                val apkFile = File(updateDir, "MyServis_v${versionName}.apk")

                var downloaded = 0L
                var lastProgress = -1
                var lastNotifyTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val progress = if (totalBytes > 0) {
                                ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                            } else {
                                0
                            }
                            val now = System.currentTimeMillis()
                            if (progress != lastProgress && now - lastNotifyTime >= 400L) {
                                lastProgress = progress
                                lastNotifyTime = now
                                _state.value = DownloadState.Downloading(progress, downloaded, totalBytes)
                                val label = if (totalBytes > 0) {
                                    s.updateDownloadingPct(versionName, progress)
                                } else {
                                    s.updateDownloadingKb(versionName, downloaded / 1024)
                                }
                                notifySafely(NOTIF_ID, buildProgressNotification(s, label, progress, totalBytes <= 0))
                            }
                        }
                        output.flush()
                    }
                }

                _state.value = DownloadState.Completed(apkFile.absolutePath)
                val installIntent = createInstallIntent(this, apkFile)
                postFinalNotification(
                    s.updateCompletedTitle(versionName),
                    s.updateCompletedBody,
                    installIntent
                )
                runCatching { startActivity(installIntent) }
            }
        } catch (e: Exception) {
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
    ) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle(s.updateNotifTitle)
        .setContentText(text)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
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

    private fun notifySafely(id: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(this).notify(id, notification)
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyServis::ApkDownloadWakeLock").apply {
            acquire(15 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        downloadJob?.cancel()
        releaseWakeLock()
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

        fun resetState() {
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
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}
