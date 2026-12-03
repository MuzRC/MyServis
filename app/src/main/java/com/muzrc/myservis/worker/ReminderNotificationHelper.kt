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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

    private val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale("ms", "MY"))

    fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Peringatan Servis & Dokumen",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi 2 minggu sebelum servis, lewat tempoh, roadtax & insurans."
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
                val title = if (isOverdue) {
                    "SERVIS LEWAT: ${vehicle.name} (${vehicle.plateNumber})"
                } else {
                    "Peringatan Servis: ${vehicle.name} (${vehicle.plateNumber})"
                }

                val parts = mutableListOf<String>()
                if (daysLeft != null) {
                    val dateStr = dateFmt.format(Date(record.nextServiceDateMillis))
                    when {
                        daysLeft < 0 -> parts.add("Lewat ${-daysLeft} hari ($dateStr)")
                        daysLeft == 0L -> parts.add("Tarikh servis HARI INI ($dateStr)")
                        else -> parts.add("Baki $daysLeft hari ($dateStr)")
                    }
                }
                if (kmLeft != null) {
                    if (kmLeft <= 0) {
                        parts.add("Melebihi sasaran ${-kmLeft} km (Sasaran ${record.nextServiceOdometerKm} km)")
                    } else {
                        parts.add("Baki $kmLeft km (Sasaran ${record.nextServiceOdometerKm} km)")
                    }
                }
                val body = "${record.title} • ${parts.joinToString(" | ")}"

                postPersistentNotification(
                    context = context,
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
                    val title = if (isOverdue) {
                        "ROADTAX TAMAT: ${vehicle.name} (${vehicle.plateNumber})"
                    } else {
                        "Roadtax Hampir Tamat: ${vehicle.name}"
                    }
                    val detail = when {
                        daysLeft < 0 -> "Roadtax tamat ${-daysLeft} hari lepas (${dateFmt.format(Date(exp))})."
                        daysLeft == 0L -> "Roadtax tamat HARI INI (${dateFmt.format(Date(exp))})."
                        else -> "Roadtax tamat dalam $daysLeft hari (${dateFmt.format(Date(exp))})."
                    }
                    postPersistentNotification(
                        context = context,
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
                    val title = if (isOverdue) {
                        "INSURANS TAMAT: ${vehicle.name} (${vehicle.plateNumber})"
                    } else {
                        "Insurans Hampir Tamat: ${vehicle.name}"
                    }
                    val detail = when {
                        daysLeft < 0 -> "Insurans tamat ${-daysLeft} hari lepas (${dateFmt.format(Date(exp))})."
                        daysLeft == 0L -> "Insurans tamat HARI INI (${dateFmt.format(Date(exp))})."
                        else -> "Insurans tamat dalam $daysLeft hari (${dateFmt.format(Date(exp))})."
                    }
                    postPersistentNotification(
                        context = context,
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

        // Butang "Sudah" -> buka skrin next servis / kemaskini dokumen (notifikasi kekal sehingga Simpan)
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

        // Butang "Tangguh 3 Hari"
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
            .addAction(0, "Sudah", donePi)
            .addAction(0, "Tangguh 3 Hari", snoozePi)

        if (isOverdue) {
            builder.setColor(0xFFDC2626.toInt())
        } else {
            builder.setColor(0xFF0F4C81.toInt())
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
