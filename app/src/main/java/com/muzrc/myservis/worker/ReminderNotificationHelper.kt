package com.muzrc.myservis.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.muzrc.myservis.MainActivity
import com.muzrc.myservis.data.local.AppDatabase
import com.muzrc.myservis.ui.i18n.AppStrings
import com.muzrc.myservis.ui.i18n.AppStringsProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

object ReminderNotificationHelper {
    const val CHANNEL_ID = "myservis_reminders_v1"

    const val ACTION_SNOOZE = "com.muzrc.myservis.ACTION_SNOOZE"
    const val ACTION_REDISPLAY = "com.muzrc.myservis.ACTION_REDISPLAY"

    const val EXTRA_FROM_NOTIFICATION = "extra_from_notification"
    const val EXTRA_TYPE = "extra_type"
    const val EXTRA_VEHICLE_ID = "extra_vehicle_id"
    const val EXTRA_RECORD_ID = "extra_record_id"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    const val TYPE_SERVICE = "SERVICE"
    const val TYPE_ROADTAX = "ROADTAX"
    const val TYPE_INSURANCE = "INSURANCE"

    const val SNOOZE_DAYS = 3L
    private const val LEAD_DAYS = 14L
    private const val MILEAGE_LEAD_KM = 500

    fun createChannel(context: Context) {
        val s = AppStringsProvider.forContext(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            s.notifChannelRemindersName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = s.notifChannelRemindersDesc
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun serviceNotifId(recordId: Long): Int = (10000 + (recordId % 50000)).toInt()
    fun roadtaxNotifId(vehicleId: Long): Int = (70000 + (vehicleId % 10000)).toInt()
    fun insuranceNotifId(vehicleId: Long): Int = (80000 + (vehicleId % 10000)).toInt()

    fun cancelNotification(context: Context, notifId: Int) {
        if (notifId > 0) {
            NotificationManagerCompat.from(context).cancel(notifId)
        }
    }

    suspend fun evaluateAndNotify(context: Context) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val s = AppStringsProvider.forContext(context)
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", s.dateLocale)
        val dao = AppDatabase.getInstance(context).dao()
        val vehicles = dao.getAllVehicles().associateBy { it.id }
        val activeRecords = dao.getActiveReminderRecords()
        val now = System.currentTimeMillis()

        // 1. Semak peringatan servis berkala (Tarikh & Anggaran Mileage)
        for (record in activeRecords) {
            val vehicle = vehicles[record.vehicleId] ?: continue
            val notifId = serviceNotifId(record.id)

            if (record.snoozedUntilMillis != null && now < record.snoozedUntilMillis) {
                cancelNotification(context, notifId)
                continue
            }

            val daysLeft = record.nextServiceDateMillis?.let { daysBetween(now, it) }
            val kmLeft = record.nextServiceOdometerKm?.let { it - vehicle.currentOdometer }

            val dateDue = daysLeft != null && daysLeft <= LEAD_DAYS
            val kmDue = kmLeft != null && kmLeft <= MILEAGE_LEAD_KM

            if (dateDue || kmDue) {
                val isOverdue = (daysLeft != null && daysLeft < 0) || (kmLeft != null && kmLeft <= 0)
                val title = s.notifServiceTitle(isOverdue, vehicle.name, vehicle.plateNumber)

                val parts = mutableListOf<String>()
                if (daysLeft != null && record.nextServiceDateMillis != null) {
                    val dateStr = dateFmt.format(Date(record.nextServiceDateMillis))
                    parts.add(s.notifServiceDatePart(daysLeft, dateStr))
                }
                if (kmLeft != null && record.nextServiceOdometerKm != null) {
                    parts.add(s.notifServiceKmPart(kmLeft, record.nextServiceOdometerKm))
                }
                val body = "${record.title} • ${parts.joinToString(" | ")}"

                postPersistentNotification(
                    context = context,
                    strings = s,
                    notifId = notifId,
                    title = title,
                    body = body,
                    type = TYPE_SERVICE,
                    vehicleId = vehicle.id,
                    recordId = record.id,
                    isOverdue = isOverdue
                )
            }
        }

        // 2. Semak peringatan Roadtax & Insurans
        for (vehicle in vehicles.values) {
            vehicle.roadtaxExpiryMillis?.let { exp ->
                val notifId = roadtaxNotifId(vehicle.id)
                val snoozed = vehicle.roadtaxSnoozedUntilMillis != null && now < vehicle.roadtaxSnoozedUntilMillis
                val daysLeft = daysBetween(now, exp)
                if (!snoozed && daysLeft <= LEAD_DAYS) {
                    val isOverdue = daysLeft < 0
                    val title = s.notifDocTitle(true, isOverdue, vehicle.name, vehicle.plateNumber)
                    val detail = s.notifDocBody(true, daysLeft, dateFmt.format(Date(exp)))
                    postPersistentNotification(
                        context = context,
                        strings = s,
                        notifId = notifId,
                        title = title,
                        body = detail,
                        type = TYPE_ROADTAX,
                        vehicleId = vehicle.id,
                        recordId = -1L,
                        isOverdue = isOverdue
                    )
                }
            }

            vehicle.insuranceExpiryMillis?.let { exp ->
                val notifId = insuranceNotifId(vehicle.id)
                val snoozed = vehicle.insuranceSnoozedUntilMillis != null && now < vehicle.insuranceSnoozedUntilMillis
                val daysLeft = daysBetween(now, exp)
                if (!snoozed && daysLeft <= LEAD_DAYS) {
                    val isOverdue = daysLeft < 0
                    val title = s.notifDocTitle(false, isOverdue, vehicle.name, vehicle.plateNumber)
                    val detail = s.notifDocBody(false, daysLeft, dateFmt.format(Date(exp)))
                    postPersistentNotification(
                        context = context,
                        strings = s,
                        notifId = notifId,
                        title = title,
                        body = detail,
                        type = TYPE_INSURANCE,
                        vehicleId = vehicle.id,
                        recordId = -1L,
                        isOverdue = isOverdue
                    )
                }
            }
        }
    }

    private fun postPersistentNotification(
        context: Context,
        strings: AppStrings,
        notifId: Int,
        title: String,
        body: String,
        type: String,
        vehicleId: Long,
        recordId: Long,
        isOverdue: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Butang "Done / Sudah" -> buka skrin next servis / kemaskini dokumen (notifikasi kekal sehingga Simpan)
        val doneIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_FROM_NOTIFICATION, true)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_VEHICLE_ID, vehicleId)
            putExtra(EXTRA_RECORD_ID, recordId)
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val donePi = PendingIntent.getActivity(
            context,
            notifId * 10 + 1,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Butang "Snooze 3 Days / Tangguh 3 Hari"
        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_VEHICLE_ID, vehicleId)
            putExtra(EXTRA_RECORD_ID, recordId)
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            notifId * 10 + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Jika pengguna swipe notifikasi (Android 14+), paparkan semula secara automatik
        val deleteIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_REDISPLAY
        }
        val deletePi = PendingIntent.getBroadcast(
            context,
            notifId * 10 + 3,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(donePi)
            .setDeleteIntent(deletePi)
            .addAction(0, strings.done, donePi)
            .addAction(0, strings.snooze3Days, snoozePi)

        if (isOverdue) {
            builder.setColor(0xFFDC2626.toInt())
        } else {
            builder.setColor(0xFF0E4D92.toInt())
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }

    private fun daysBetween(nowMillis: Long, targetMillis: Long): Long {
        val diff = targetMillis - nowMillis
        return if (diff >= 0) {
            TimeUnit.MILLISECONDS.toDays(diff + TimeUnit.HOURS.toMillis(12))
        } else {
            -TimeUnit.MILLISECONDS.toDays((-diff) + TimeUnit.HOURS.toMillis(12))
        }
    }
}
