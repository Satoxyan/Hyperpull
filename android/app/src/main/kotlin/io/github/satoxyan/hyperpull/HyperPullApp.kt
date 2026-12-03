package io.github.satoxyan.hyperpull

import android.app.Application
import io.github.satoxyan.hyperpull.settings.RemotePrefsSync

class HyperPullApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RemotePrefsSync.attach(this)
    }
}
