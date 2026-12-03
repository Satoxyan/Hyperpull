package io.github.satoxyan.hyperpull.settings

import android.content.Context
import android.content.SharedPreferences

object MediaCardPrefs {
    fun local(context: Context): SharedPreferences =
        context.getSharedPreferences(MediaCardConstants.PREF_NAME, Context.MODE_PRIVATE)

    fun getInt(context: Context, key: String, default: Int): Int =
        local(context).getInt(key, default)

    fun getBoolean(context: Context, key: String, default: Boolean): Boolean =
        local(context).getBoolean(key, default)

    fun putInt(context: Context, key: String, value: Int) {
        local(context).edit().putInt(key, value).apply()
        RemotePrefsSync.push(key, value)
    }

    fun putBoolean(context: Context, key: String, value: Boolean) {
        local(context).edit().putBoolean(key, value).apply()
        RemotePrefsSync.push(key, value)
    }
}
