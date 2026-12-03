package io.github.satoxyan.hyperpull

import io.github.libxposed.api.XposedModule
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Unlocks the media Super Island's pull-to-floating-window whitelist.
 *
 * HyperOS keeps the gate in the SystemUI *plugin* APK:
 * `miui.systemui.notification.NotificationSettingsManager#mediaIslandSupportMiniWindow(pkg)`
 * answers true only for packages listed in
 * `config_dynamic_island_miniwindow_media_whitelist` (Spotify and a few others).
 * The real class is loaded by the plugin's own ClassLoader, while the module's
 * default SystemUI loader only sees a shell class without that method, so the
 * load watcher below attaches the hook when the plugin loads the class.
 */
internal object IslandWhitelistHook {

    private const val TAG = "HyperPull"
    private const val GATE_METHOD = "mediaIslandSupportMiniWindow"

    internal val TARGET_CLASSES = setOf(
        "miui.systemui.notification.NotificationSettingsManager",
        "com.miui.systemui.notification.NotificationSettingsManager",
    )

    private val hookedClasses = Collections.newSetFromMap(WeakHashMap<Class<*>, Boolean>())
    private val busy = ThreadLocal<Boolean>()
    private val allowed = AtomicInteger()

    fun install(module: XposedModule) {
        val loadClass = runCatching {
            ClassLoader::class.java.getDeclaredMethod(
                "loadClass",
                String::class.java,
                Boolean::class.javaPrimitiveType,
            )
        }.getOrNull()

        if (loadClass == null) {
            module.log(android.util.Log.INFO, TAG, "ClassLoader.loadClass not found")
            return
        }

        runCatching {
            module.deoptimize(loadClass)
            module.hook(loadClass).intercept { chain ->
                val result = chain.proceed()
                if (result is Class<*> && result.name in TARGET_CLASSES && busy.get() != true) {
                    busy.set(true)
                    try {
                        installGate(module, result)
                    } finally {
                        busy.set(false)
                    }
                }
                result
            }
            module.log(android.util.Log.INFO, TAG, "island gate watcher armed")
        }.onFailure {
            module.log(android.util.Log.INFO, TAG, "hook loadClass failed — ${it.message}")
        }
    }

    private fun installGate(module: XposedModule, clazz: Class<*>) {
        synchronized(hookedClasses) {
            if (!hookedClasses.add(clazz)) return
        }

        val gate = clazz.declaredMethods.firstOrNull { isGateMethod(it) } ?: return

        runCatching {
            module.deoptimize(gate)
            module.hook(gate).intercept { chain ->
                val packageName = chain.args.firstOrNull() as? String
                val count = allowed.incrementAndGet()
                if (count <= 5) {
                    module.log(android.util.Log.INFO, TAG, "island pull allowed for $packageName")
                }
                true
            }
            module.log(android.util.Log.INFO, TAG, "island pull unlocked (${clazz.classLoader})")
        }.onFailure {
            module.log(android.util.Log.INFO, TAG, "hook island gate failed — ${it.message}")
        }
    }

    internal fun isGateMethod(method: Method): Boolean =
        method.name == GATE_METHOD &&
            method.parameterCount == 1 &&
            method.parameterTypes[0] == String::class.java &&
            method.returnType == Boolean::class.javaPrimitiveType
}
