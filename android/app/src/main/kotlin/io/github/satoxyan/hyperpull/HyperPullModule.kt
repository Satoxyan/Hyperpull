package io.github.satoxyan.hyperpull

import android.content.SharedPreferences
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import io.github.libxposed.api.XposedModuleInterface.SystemServerStartingParam
import io.github.satoxyan.hyperpull.mediacard.MediaCardRefreshPolicy
import io.github.satoxyan.hyperpull.mediacard.MediaCardRuntime
import io.github.satoxyan.hyperpull.mediacard.island.IslandExpandedMediaAmbientFlowHooker
import io.github.satoxyan.hyperpull.mediacard.island.IslandExpandedMediaViewHooker
import io.github.satoxyan.hyperpull.mediacard.notification.NotificationMediaAmbientFlowHooker
import io.github.satoxyan.hyperpull.mediacard.notification.NotificationMediaCoverStyleHooker
import io.github.satoxyan.hyperpull.settings.MediaCardConstants
import io.github.satoxyan.hyperpull.util.HookLogger

class HyperPullModule : XposedModule() {

    override fun onPackageLoaded(param: PackageLoadedParam) {
        val islandPlugin = param.packageName == "miui.systemui.plugin"
        if (!islandPlugin && param.packageName != "com.android.systemui") return
        HookLogger.module = this

        runCatching {
            val prefs = getRemotePreferences(MediaCardConstants.PREF_NAME)
            MediaCardRuntime.prefs = prefs
            MediaCardRuntime.prefListener?.let(prefs::unregisterOnSharedPreferenceChangeListener)
            MediaCardRuntime.prefListener =
                SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    MediaCardRefreshPolicy.onPreferenceChanged(key)
                }.also(prefs::registerOnSharedPreferenceChangeListener)
        }.onFailure {
            HookLogger.w("HyperPull", "remote preferences unavailable: ${it.message}")
        }

        log(android.util.Log.INFO, "HyperPull", "loaded in ${param.packageName}")

        if (islandPlugin) {
            runCatching {
                IslandWhitelistHook.install(this, param.defaultClassLoader)
            }.onFailure {
                HookLogger.e("HyperPull", "island whitelist hook failed: ${it.message}")
            }
            runCatching {
                IslandExpandedMediaViewHooker.install(this, param.defaultClassLoader)
            }.onFailure {
                HookLogger.e("HyperPull", "island expanded media view hooks failed: ${it.message}")
            }
            return
        }

        MiniWindowWhitelistHook.install(this, param.defaultClassLoader)
        NotificationMediaCoverStyleHooker.hook(this, param.defaultClassLoader)
        NotificationMediaAmbientFlowHooker.hook(this, param.defaultClassLoader)
        runCatching {
            IslandExpandedMediaAmbientFlowHooker.hook(this, param.defaultClassLoader)
        }.onFailure {
            HookLogger.e("HyperPull", "island expanded media hooks failed: ${it.message}")
        }
        IslandExpandedMediaViewHooker.installOnClassLoaderCreation(this)
    }

    override fun onSystemServerStarting(param: SystemServerStartingParam) {
        log(android.util.Log.INFO, "HyperPull", "loaded in system_server")
        FreeformLimitHook.install(this, param.classLoader)
    }
}
