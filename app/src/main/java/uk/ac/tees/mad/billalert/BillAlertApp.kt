package uk.ac.tees.mad.billalert

import android.app.Application

class BillAlertApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // WorkManager initializes via Jetpack Startup automatically
    }
}