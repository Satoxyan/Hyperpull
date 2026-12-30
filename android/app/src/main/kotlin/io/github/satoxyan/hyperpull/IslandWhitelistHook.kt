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
 * The real class is loaded by the plugin's own ClassLoader, so hook it directly from the
 * plugin package callback instead of intercepting every ClassLoader.loadClass call.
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

    fun install(module: XposedModule, classLoader: ClassLoader) {
        val target = TARGET_CLASSES.firstNotNullOfOrNull { name ->
            runCatching { classLoader.loadClass(name) }.getOrNull()
        }
        if (target != null && installGate(module, target)) {
            module.log(android.util.Log.INFO, TAG, "island gate hooked in plugin loader")
            return
        }
        installLoadWatcher(module)
    }

    private fun installLoadWatcher(module: XposedModule) {
        val loadClass = runCatching {
            ClassLoader::class.java.getDeclaredMethod(
                "loadClass",
                String::class.java,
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

    private fun installGate(module: XposedModule, clazz: Class<*>): Boolean {
        synchronized(hookedClasses) {
            if (clazz in hookedClasses) return true
        }

        val gate = clazz.declaredMethods.firstOrNull { isGateMethod(it) } ?: return false

        val hooked = runCatching {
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
        }.isSuccess
        if (hooked) synchronized(hookedClasses) { hookedClasses.add(clazz) }
        return hooked
    }

    internal fun isGateMethod(method: Method): Boolean =
        method.name == GATE_METHOD &&
            method.parameterCount == 1 &&
            method.parameterTypes[0] == String::class.java &&
            method.returnType == Boolean::class.javaPrimitiveType
}
