package io.github.satoxyan.hyperpull.settings

import android.content.Context
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

object RemotePrefsSync {
    @Volatile
    private var service: XposedService? = null

    fun attach(context: Context) {
        XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
            override fun onServiceBind(service: XposedService) {
                this@RemotePrefsSync.service = service
                syncAll(context)
            }

            override fun onServiceDied(service: XposedService) {
                this@RemotePrefsSync.service = null
            }
        })
    }

    fun push(key: String, value: Any?) {
        val remote = service?.getRemotePreferences(MediaCardConstants.PREF_NAME) ?: return
        val editor = remote.edit()
        when (value) {
            null -> editor.remove(key)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is String -> editor.putString(key, value)
            is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
        }
        editor.apply()
    }

    fun syncAll(context: Context) {
        MediaCardPrefs.local(context).all.forEach { (key, value) -> push(key, value) }
    }
}
