package io.github.satoxyan.hyperpull.mediacard.island

import android.view.View
import android.view.ViewGroup
import io.github.satoxyan.hyperpull.mediacard.SystemUiHookLifetime
import io.github.satoxyan.hyperpull.util.HookLogger
import io.github.libxposed.api.XposedInterface.Chain
import io.github.libxposed.api.XposedInterface.Hooker
import io.github.libxposed.api.XposedModule
import java.util.Collections
import java.util.WeakHashMap

/**
 * Installs the island-view hooks that need the `miui.systemui.plugin` class loader:
 * fake-view transition theming plus the mini-bar/background/visibility callbacks that
 * the expanded media card uses to re-apply its theme.
 */
internal object IslandExpandedMediaViewHooker {
    private const val TAG = "IslandExpandedMediaViewHooker"

    private val hookedClassLoaders = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<ClassLoader, Boolean>())
    )

    fun install(module: XposedModule, cl: ClassLoader) {
        if (!hookedClassLoaders.add(cl)) return
        installFakeTransition(module, cl)
        installMiniBar(module, cl)
    }

    /**
     * `miui.systemui.plugin` is loaded as a dex plugin inside the SystemUI process, so it
     * usually has no `PackageLoaded` callback of its own. Catch every plugin class loader
     * once the fake island view class becomes resolvable.
     */
    fun installOnClassLoaderCreation(module: XposedModule) {
        runCatching {
            val classLoaderClass = Class.forName("dalvik.system.BaseDexClassLoader")
            classLoaderClass.declaredConstructors.forEach { constructor ->
                module.deoptimize(constructor)
                module.hook(constructor).intercept(ClassLoaderCreatedHook(module))
            }
            HookLogger.d(TAG, "已 Hook BaseDexClassLoader 构造，用于捕捉岛插件")
        }.onFailure { error ->
            HookLogger.w(TAG, "跳过岛插件类加载 Hook: ${error.message}")
        }
    }

    private class ClassLoaderCreatedHook(private val module: XposedModule) : Hooker {
        override fun intercept(chain: Chain): Any? {
            if (SystemUiHookLifetime.retired) return chain.proceed()
            val result = chain.proceed()
            val cl = chain.thisObject as? ClassLoader ?: return result
            if (cl in hookedClassLoaders) return result
            if (runCatching { cl.loadClass(IslandExpandedMediaAmbientFlowHooker.FAKE_CONTENT_VIEW_CLASS) }.isFailure) return result
            runCatching { install(module, cl) }.onFailure { error ->
                HookLogger.w(TAG, "岛插件类加载后安装 Hook 失败: ${error.message}")
            }
            return result
        }
    }

    private fun installFakeTransition(module: XposedModule, cl: ClassLoader) {
        runCatching {
            val fakeViewClass = cl.loadClass(
                IslandExpandedMediaAmbientFlowHooker.FAKE_CONTENT_VIEW_CLASS
            )
            fakeViewClass.declaredMethods
                .filter { it.name == "onTrackingFakeViewStart" && it.parameterCount == 0 }
                .forEach { method ->
                    method.isAccessible = true
                    module.deoptimize(method)
                    module.hook(method).intercept(TrackingStartHook())
                    HookLogger.d(TAG, "已 Hook fake.onTrackingFakeViewStart: $method")
                }
            fakeViewClass.methods
                .filter { it.name == "updateViewStateWhenOpenAnimStart" && it.parameterCount == 0 }
                .forEach { method ->
                    module.deoptimize(method)
                    module.hook(method).intercept(PrepareVisibleHook())
                    HookLogger.d(TAG, "已 Hook fake.updateViewStateWhenOpenAnimStart: $method")
                }
            fakeViewClass.methods
                .filter {
                    it.name == "setVisibility" &&
                        it.parameterCount == 1 &&
                        it.declaringClass.name ==
                        IslandExpandedMediaAmbientFlowHooker.FAKE_CONTENT_VIEW_CLASS
                }
                .forEach { method ->
                    module.deoptimize(method)
                    module.hook(method).intercept(VisibilityHook())
                    HookLogger.d(TAG, "已 Hook fake.setVisibility: $method")
                }
        }.onFailure { error ->
            HookLogger.w(TAG, "跳过 fake 过渡 Hook: ${error.message}")
        }
    }

    private fun installMiniBar(module: XposedModule, cl: ClassLoader) {
        runCatching {
            cl.loadClass(IslandExpandedMediaAmbientFlowHooker.BASE_CONTENT_VIEW_CLASS)
                .declaredMethods
                .filter { it.name == "updateMiniBar" && it.parameterCount == 1 }
                .forEach { method ->
                    method.isAccessible = true
                    module.deoptimize(method)
                    module.hook(method).intercept(
                        IslandExpandedMediaAmbientFlowHooker.MiniBarUpdateHook()
                    )
                    HookLogger.d(TAG, "已 Hook updateMiniBar: $method")
                }
        }.onFailure { error ->
            HookLogger.w(TAG, "跳过 MiniBar Hook: ${error.message}")
        }

        runCatching {
            val backgroundMethod = cl.loadClass(
                IslandExpandedMediaAmbientFlowHooker.BASE_CONTENT_VIEW_CLASS
            ).declaredMethods.single {
                it.name == "updateBackgroundBg" &&
                    it.parameterCount == 2 &&
                    it.parameterTypes[0] == View::class.java &&
                    it.parameterTypes[1] == Boolean::class.javaPrimitiveType
            }.apply { isAccessible = true }
            module.deoptimize(backgroundMethod)
            module.hook(backgroundMethod).intercept(
                IslandExpandedMediaAmbientFlowHooker.BackgroundUpdateHook()
            )
            HookLogger.d(TAG, "已 Hook updateBackgroundBg: $backgroundMethod")
        }.onFailure { error ->
            HookLogger.w(TAG, "跳过展开态背景 Hook: ${error.message}")
        }

        runCatching {
            val visibilityMethod = cl.loadClass(
                IslandExpandedMediaAmbientFlowHooker.EXPANDED_VIEW_CLASS
            ).getDeclaredMethod(
                "onVisibilityChanged",
                View::class.java,
                Int::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.deoptimize(visibilityMethod)
            module.hook(visibilityMethod).intercept(
                IslandExpandedMediaAmbientFlowHooker.ExpandedVisibilityHook()
            )
            HookLogger.d(TAG, "已 Hook onVisibilityChanged: $visibilityMethod")
        }.onFailure { error ->
            HookLogger.w(TAG, "跳过展开态可见性 Hook: ${error.message}")
        }

        runCatching {
            val closingMethod = cl.loadClass(
                IslandExpandedMediaAmbientFlowHooker.FAKE_CONTENT_VIEW_CLASS
            ).getDeclaredMethod(
                "setClosingToExpanded",
                Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.deoptimize(closingMethod)
            module.hook(closingMethod).intercept(
                IslandExpandedMediaAmbientFlowHooker.ClosingToExpandedHook()
            )
            HookLogger.d(TAG, "已 Hook setClosingToExpanded: $closingMethod")
        }.onFailure { error ->
            HookLogger.w(TAG, "跳过过渡视图 Hook: ${error.message}")
        }
    }

    private class TrackingStartHook : Hooker {
        override fun intercept(chain: Chain): Any? {
            if (SystemUiHookLifetime.retired) return chain.proceed()
            val result = chain.proceed()
            runCatching {
                val fakeView = chain.thisObject as? ViewGroup ?: return@runCatching
                IslandExpandedMediaAmbientFlowHooker.applyFakeTransitionTheme(fakeView)
            }.onFailure { error ->
                HookLogger.e(TAG, "应用 fake 过渡主题失败", error)
            }
            return result
        }
    }

    private class PrepareVisibleHook : Hooker {
        override fun intercept(chain: Chain): Any? {
            if (SystemUiHookLifetime.retired) return chain.proceed()
            val result = chain.proceed()
            runCatching {
                val fakeView = chain.thisObject as? ViewGroup ?: return@runCatching
                IslandExpandedMediaAmbientFlowHooker.restoreFakeTransitionTheme(fakeView)
            }.onFailure { error ->
                HookLogger.e(TAG, "恢复 fake 过渡主题失败", error)
            }
            return result
        }
    }

    private class VisibilityHook : Hooker {
        override fun intercept(chain: Chain): Any? {
            if (SystemUiHookLifetime.retired) return chain.proceed()
            val visibility = (chain.args.getOrNull(0) as? Number)?.toInt()
            if (visibility == View.VISIBLE) {
                runCatching {
                    val fakeView = chain.thisObject as? ViewGroup ?: return@runCatching
                    IslandExpandedMediaAmbientFlowHooker.restoreFakeTransitionTheme(fakeView)
                }.onFailure { error ->
                    HookLogger.e(TAG, "过渡视图显示前恢复主题失败", error)
                }
            }
            val result = chain.proceed()
            if (visibility == View.INVISIBLE) {
                runCatching {
                    val fakeView = chain.thisObject as? ViewGroup ?: return@runCatching
                    IslandExpandedMediaAmbientFlowHooker.restoreFakeTransitionTheme(fakeView)
                }.onFailure { error ->
                    HookLogger.e(TAG, "过渡视图隐藏后恢复主题失败", error)
                }
            }
            return result
        }
    }
}
