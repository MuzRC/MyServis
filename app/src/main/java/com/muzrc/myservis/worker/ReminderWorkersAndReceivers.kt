package com.muzrc.myservis.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.muzrc.myservis.data.local.AppDatabase
import com.muzrc.myservis.ui.i18n.AppStringsProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ServiceReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            ReminderNotificationHelper.evaluateAndNotify(applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object ReminderScheduler {
    private const val PERIODIC_WORK_NAME = "myservis_periodic_reminder_check"
    private const val ALARM_REQ_CODE = 9091

    fun scheduleAll(context: Context) {
        val periodic = PeriodicWorkRequestBuilder<ServiceReminderWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
        scheduleDailyExactAlarm(context)
    }

    fun triggerImmediateCheck(context: Context) {
        val req = OneTimeWorkRequestBuilder<ServiceReminderWorker>().build()
        WorkManager.getInstance(context).enqueue(req)
    }

    fun scheduleDailyExactAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderNotificationHelper.evaluateAndNotify(context.applicationContext)
                ReminderScheduler.scheduleDailyExactAlarm(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val pendingResult = goAsync()
        val appCtx = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ReminderNotificationHelper.ACTION_SNOOZE -> {
                        val type = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TYPE)
                        val vehicleId = intent.getLongExtra(ReminderNotificationHelper.EXTRA_VEHICLE_ID, -1L)
                        val recordId = intent.getLongExtra(ReminderNotificationHelper.EXTRA_RECORD_ID, -1L)
                        val notifId = intent.getIntExtra(ReminderNotificationHelper.EXTRA_NOTIF_ID, -1)
                        val snoozeUntil = System.currentTimeMillis() +
                            TimeUnit.DAYS.toMillis(ReminderNotificationHelper.SNOOZE_DAYS)

                        val dao = AppDatabase.getInstance(appCtx).dao()
                        when (type) {
                            ReminderNotificationHelper.TYPE_SERVICE -> {
                                if (recordId > 0) dao.snoozeServiceRecord(recordId, snoozeUntil)
                            }
                            ReminderNotificationHelper.TYPE_ROADTAX -> {
                                if (vehicleId > 0) dao.snoozeRoadtax(vehicleId, snoozeUntil)
                            }
                            ReminderNotificationHelper.TYPE_INSURANCE -> {
                                if (vehicleId > 0) dao.snoozeInsurance(vehicleId, snoozeUntil)
                            }
                        }
                        ReminderNotificationHelper.cancelNotification(appCtx, notifId)
                        val s = AppStringsProvider.forContext(appCtx)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                appCtx,
                                s.notifSnoozedToast,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    ReminderNotificationHelper.ACTION_REDISPLAY -> {
                        ReminderNotificationHelper.evaluateAndNotify(appCtx)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ReminderScheduler.scheduleAll(context.applicationContext)
            ReminderScheduler.triggerImmediateCheck(context.applicationContext)
        }
    }
}
