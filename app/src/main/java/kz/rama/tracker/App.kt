package kz.rama.tracker

import android.app.Application
import kz.rama.tracker.work.Notifications
import kz.rama.tracker.work.RateCheckWorker

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannel(this)
        RateCheckWorker.schedule(this)
    }
}
