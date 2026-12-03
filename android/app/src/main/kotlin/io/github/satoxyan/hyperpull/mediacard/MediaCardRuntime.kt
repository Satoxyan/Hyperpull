package io.github.satoxyan.hyperpull.mediacard

import android.content.SharedPreferences

object MediaCardRuntime {
    @Volatile var prefs: SharedPreferences? = null
    @Volatile var prefListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
}
