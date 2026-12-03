package com.muzrc.myservis

import android.app.Application
import com.muzrc.myservis.updater.ApkDownloadService
import com.muzrc.myservis.worker.ReminderNotificationHelper
import com.muzrc.myservis.worker.ReminderScheduler

class MyServisApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.createChannel(this)
        ApkDownloadService.createChannel(this)
        ReminderScheduler.scheduleAll(this)
    }
}
