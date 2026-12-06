/*
 * Copyright 2026 juren233
 * Licensed under the Apache License, Version 2.0
 * http://www.apache.org/licenses/LICENSE-2.0
 */

package io.github.satoxyan.hyperpull.mediacard.island

import android.content.Context
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RuntimeShader
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import io.github.satoxyan.hyperpull.BuildConfig
import io.github.satoxyan.hyperpull.settings.MediaCardConstants as RootConstants
import io.github.satoxyan.hyperpull.mediacard.MediaCardRuntime
import io.github.satoxyan.hyperpull.mediacard.SystemUiEnhancementGate
import io.github.satoxyan.hyperpull.mediacard.island.IslandProbeUtils
import io.github.satoxyan.hyperpull.mediacard.MediaAmbientFlowPalette
import io.github.satoxyan.hyperpull.mediacard.MediaAmbientFlowPaletteExtractor
import io.github.satoxyan.hyperpull.mediacard.MediaArtworkSampler
import io.github.satoxyan.hyperpull.mediacard.background.MediaFlowArtwork
import io.github.satoxyan.hyperpull.mediacard.background.MediaFlowBackgroundView
import io.github.satoxyan.hyperpull.mediacard.background.MediaFlowOverlayLayout
import io.github.satoxyan.hyperpull.mediacard.background.MediaFlowTimeline
import io.github.satoxyan.hyperpull.mediacard.background.MediaFlowTone
import io.github.satoxyan.hyperpull.mediacard.island.background.IslandExpandedBackgroundTarget
import io.github.satoxyan.hyperpull.mediacard.island.background.IslandExpandedMediaBackgroundApi
import io.github.satoxyan.hyperpull.mediacard.island.background.IslandExpandedMediaBackgroundController
import io.github.satoxyan.hyperpull.mediacard.island.background.IslandExpandedMediaBackgroundHost
import io.github.satoxyan.hyperpull.mediacard.notification.background.NotificationMediaColorConfig
import io.github.satoxyan.hyperpull.util.HookLogger
import io.github.satoxyan.hyperpull.util.MediaCardDiagnosticLogger
import io.github.libxposed.api.XposedInterface.Chain
import io.github.libxposed.api.XposedInterface.HookHandle
import io.github.libxposed.api.XposedInterface.Hooker
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Executable
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

internal fun IslandExpandedMediaAmbientFlowHooker.refreshCardTheme() {
    val refresh = Runnable {
        val snapshot = synchronized(activeBinders) { activeBinders.toList() }
        snapshot.forEach { binder ->
            runCatching { applyAppearance(binder, allowCoverColor = true) }
                .onFailure { HookLogger.e(TAG, "刷新展开态媒体主题失败", it) }
        }
    }
    if (Looper.myLooper() == Looper.getMainLooper()) refresh.run()
    else Handler(Looper.getMainLooper()).post(refresh)
}

internal fun IslandExpandedMediaAmbientFlowHooker.refreshBackgroundStyle() {
    val refresh = Runnable {
        val snapshot = synchronized(activeBinders) { activeBinders.toList() }
        snapshot.forEach { binder ->
            runCatching { applyAppearance(binder, allowCoverColor = true) }
                .onFailure {
                    HookLogger.e(TAG, "刷新展开态媒体背景失败", it)
                }
        }
    }
    if (Looper.myLooper() == Looper.getMainLooper()) refresh.run()
    else Handler(Looper.getMainLooper()).post(refresh)
}

internal fun IslandExpandedMediaAmbientFlowHooker.refreshAmbientFlow() {
    val refresh = Runnable {
        synchronized(activeBinders) { activeBinders.toList() }.forEach { binder ->
            runCatching { applyMode(binder, allowCoverColor = true) }
                .onFailure { HookLogger.e(TAG, "刷新展开态媒体流光失败", it) }
        }
    }
    if (Looper.myLooper() == Looper.getMainLooper()) refresh.run()
    else Handler(Looper.getMainLooper()).post(refresh)
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyFakeTransitionTheme(fakeContentView: ViewGroup) {
    applyCustomFakeTransitionTheme(fakeContentView)
}

/**
 * 原生过渡动画跑完后，再等这么久再把接管交回模块。
 * 过渡阶段（fake 动画 / 原生接管）模块完全不碰岛背景；这 0.1s 是留给原生动画收尾。
 */
private const val MODULE_TAKEOVER_DELAY_MS = 100L

private val moduleTakeoverHandler by lazy { Handler(Looper.getMainLooper()) }
private val moduleTakeoverTokens = Collections.synchronizedMap(WeakHashMap<View, Long>())
private val moduleTakeoverSequence = java.util.concurrent.atomic.AtomicLong()

private data class CachedAccent(val token: String?, val color: Int?)
private val accentCache = Collections.synchronizedMap(WeakHashMap<Any, CachedAccent>())

internal fun artworkToken(identityHash: Int, constantStateHash: Int?): String =
    "$identityHash:${constantStateHash ?: 0}"

/**
 * 原生阶段结束后恢复模块接管：等 [MODULE_TAKEOVER_DELAY_MS] 后走模块原有的
 * [applyAppearance] 路径（流光 + 卡片主题），即"模块按自己原来的那套逻辑继续渲染"。
 * 不插入任何额外视图、不改动超级岛背景。
 */
internal fun IslandExpandedMediaAmbientFlowHooker.scheduleModuleTakeoverAfterSettle(
    settleView: View,
    binder: Any
) {
    val token = moduleTakeoverSequence.incrementAndGet()
    moduleTakeoverTokens[settleView] = token
    moduleTakeoverHandler.postDelayed({
        if (moduleTakeoverTokens[settleView] != token) return@postDelayed
        moduleTakeoverTokens.remove(settleView)
        runCatching {
            if (!IslandProbeUtils.isHyperIslandEnabled()) return@runCatching
            applyAppearance(binder, allowCoverColor = true)
        }.onFailure { error ->
            HookLogger.e(TAG, "原生阶段结束后恢复模块接管失败", error)
        }
    }, MODULE_TAKEOVER_DELAY_MS)
    if (BuildConfig.DEBUG) {
        HookLogger.d(
            TAG,
            "已排定原生动画结束后 ${MODULE_TAKEOVER_DELAY_MS}ms 恢复模块接管: " +
                "view=@${System.identityHashCode(settleView)} binder=@${System.identityHashCode(binder)}"
        )
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.cancelModuleTakeover(settleView: View) {
    moduleTakeoverTokens.remove(settleView)
}

internal fun IslandExpandedMediaAmbientFlowHooker.reinforceFakeTransition(fakeContentView: ViewGroup): Boolean {
    val api = nativeApi ?: return false
    val target = runCatching { api.findContentBackgroundTarget(fakeContentView) }.getOrNull()
        ?: return false
    return IslandExpandedMediaBackgroundController.reinforceFakeTransition(target.customBackgroundView)
}

/**
 * 从浮窗落回 bar 的收起动画：把模块在拉起阶段接管的封面交还原生，由系统自己
 * 恢复 bar 背景并驱动 morph，避免自绘黑底破坏动画的连续性。
 */
internal fun IslandExpandedMediaAmbientFlowHooker.applyDropBarBackground(fakeContentView: ViewGroup) {
    if (!IslandExpandedMediaBackgroundController.isActive()) return
    val api = nativeApi ?: return
    val target = runCatching { api.findContentBackgroundTarget(fakeContentView) }.getOrNull()
        ?: return
    IslandExpandedMediaBackgroundController.restoreDropBarNativeBackground(target)
}

internal fun IslandExpandedMediaAmbientFlowHooker.restoreFakeTransitionTheme(fakeContentView: ViewGroup) {
    val dataOwner = fakeContentView.javaClass.getMethod("getRealView").invoke(fakeContentView)
    if (!IslandProbeUtils.isMediaIsland(IslandProbeUtils.getCurrentIslandData(dataOwner))) return
    val api = nativeApi ?: return
    val target = api.findContentBackgroundTarget(fakeContentView) ?: return
    val binder = findBinderForContentOwner(dataOwner as? View, api)
    restoreCustomFakeFlow(fakeContentView)
    IslandExpandedMediaBackgroundController.restoreFakeTransition(target, api)
    // 原生阶段结束 → 等 0.1s（原生动画收尾）后把接管交回模块。
    if (binder != null && !IslandExpandedMediaBackgroundController.isActive()) {
        scheduleModuleTakeoverAfterSettle(fakeContentView, binder)
    } else {
        cancelModuleTakeover(fakeContentView)
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyCustomFakeTransitionTheme(fakeContentView: ViewGroup) {
    val dataOwner = fakeContentView.javaClass.getMethod("getRealView").invoke(fakeContentView)
    if (!IslandProbeUtils.isMediaIsland(IslandProbeUtils.getCurrentIslandData(dataOwner))) return
    val api = nativeApi ?: return
    val target = api.findContentBackgroundTarget(fakeContentView) ?: return
    val binder = findBinderForContentOwner(dataOwner as? View, api)

    if (
        !IslandExpandedMediaBackgroundController.isActive() &&
        isCustomMode(currentMode())
    ) {
        binder?.let {
            applyMode(it, allowCoverColor = false)
            applyCardTheme(it)
            IslandExpandedMediaBackgroundController.restoreFakeTransition(target, api)
            applyCustomFakeFlow(fakeContentView, it, target, api)
        }
        applyFakeMediaElements(fakeContentView, binder, api)
        return
    }
    restoreCustomFakeFlow(fakeContentView)
    if (
        IslandExpandedMediaBackgroundController.applyFakeTransition(
            target,
            api.getMiniBar(target),
            api
        )
    ) {
        val binders = binder?.let(::listOf)
            ?: synchronized(activeBinders) { activeBinders.toList() }
        binders.forEach { activeBinder ->
            api.getHolders(activeBinder).forEach { holder ->
                IslandExpandedMediaBackgroundController.applyForeground(
                    activeBinder,
                    holder,
                    api,
                    force = true
                )
            }
        }
    }
    applyFakeMediaElements(fakeContentView, binder, api)
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyCustomFakeFlow(
    fakeContentView: ViewGroup,
    binder: Any,
    target: IslandExpandedBackgroundTarget,
    api: NativeApi
) {
    // 160057：封面流光不再接管 fake 过渡期的背景。
    // 旧实现会置空 fake 根视图 / fake_container 的原生背景、隐藏卡片内的封面流光视图，
    // 再用自绘流光覆盖整片区域；真机结果：只有"封面流光"样式在关小窗/回岛过渡期丢失
    // 超级岛背景（其余样式正常）。这里恢复为完全保留原生背景链与卡片内流光视图，
    // fake 过渡只保留既有的歌词冻结逻辑。
    restoreCustomFakeFlow(fakeContentView)
    cancelModuleTakeover(fakeContentView)
    if (BuildConfig.DEBUG) {
        HookLogger.d(
            TAG,
            "fake 封面流光接管已停用（保留原生岛背景）: binder=@${System.identityHashCode(binder)} " +
                "occluding=${target.transitionOccludingViews.size}"
        )
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.restoreCustomFakeFlow(fakeContentView: ViewGroup) {
    fakeFlowStates[fakeContentView]?.let { restoreCustomFakeFlowState(it) }
}

internal fun IslandExpandedMediaAmbientFlowHooker.restoreCustomFakeFlowState(state: FakeFlowState) {
    if (!state.active) return
    val root = state.flowView.parent as? ViewGroup
    root?.background = state.originalTransitionBackground
    state.originalOccludingBackgrounds.forEach { (view, background) ->
        view.background = background
    }
    state.hiddenHolderFlows.forEach { it.visibility = View.VISIBLE }
    state.flowView.visibility = View.GONE
    runCatching { state.api.restoreNativeBackground(state.target) }
        .onFailure { HookLogger.e(TAG, "恢复自定义 fake 流光原生背景失败", it) }
    state.hiddenHolderFlows = emptyList()
    state.originalOccludingBackgrounds = emptyList()
    state.active = false
}

internal fun IslandExpandedMediaAmbientFlowHooker.removeCustomFakeFlow(fakeContentView: ViewGroup) {
    val state = fakeFlowStates.remove(fakeContentView) ?: return
    restoreCustomFakeFlowState(state)
    (state.flowView.parent as? ViewGroup)?.removeView(state.flowView)
}

internal fun View.isDescendantOf(ancestor: ViewGroup): Boolean {
    var current = parent
    while (current is View) {
        if (current === ancestor) return true
        current = current.parent
    }
    return false
}

internal fun IslandExpandedMediaAmbientFlowHooker.findBinderForContentOwner(owner: View?, api: NativeApi): Any? {
    owner ?: return null
    return synchronized(activeBinders) { activeBinders.toList() }.firstOrNull { binder ->
        api.getHolders(binder).any { holder ->
            api.findExpandedBackgroundTarget(api.getPlayer(holder))?.owner === owner
        }
    }
}

/**
 * 展开态可见时确保模块样式已经应用。部分应用（如 Bitchord）退出后继续同一媒体
 * 会话时只重新 attach binder，不会再次 bindMediaData / 刷新封面，缓存里就没有
 * 该展开视图的目标，[IslandExpandedMediaBackgroundController.onExpandedViewShown]
 * 会直接返回。这里回退到按 binder 重新应用一次完整外观。
 */
internal fun IslandExpandedMediaAmbientFlowHooker.onExpandedMediaViewShown(view: View) {
    if (IslandExpandedMediaBackgroundController.onExpandedViewShown(view)) return
    val api = nativeApi ?: return
    synchronized(activeBinders) { activeBinders.toList() }.forEach { binder ->
        val matches = runCatching {
            api.getHolders(binder).any { holder ->
                api.findExpandedBackgroundTarget(api.getPlayer(holder))?.expandedView === view
            }
        }.getOrDefault(false)
        if (!matches) return@forEach
        runCatching {
            applyAppearance(binder, allowCoverColor = true)
            applyMediaElements(binder)
        }.onFailure { error ->
            HookLogger.e(TAG, "重新应用展开态媒体样式失败", error)
        }
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyContentViewTheme(contentView: View) {
    val isFakeView = contentView.javaClass.name == IslandExpandedMediaAmbientFlowHooker.FAKE_CONTENT_VIEW_CLASS
    val dataOwner = if (isFakeView) {
        contentView.javaClass.methods.firstOrNull {
            it.name == "getRealView" && it.parameterTypes.isEmpty()
        }?.invoke(contentView)
    } else {
        contentView
    }
    if (!IslandProbeUtils.isMediaIsland(IslandProbeUtils.getCurrentIslandData(dataOwner))) return

    val api = nativeApi ?: return
    val target = api.findContentBackgroundTarget(contentView) ?: return
    if (IslandExpandedMediaBackgroundController.isActive()) {
        return
    }
    if (isFakeView) {
        IslandExpandedMediaBackgroundController.restoreFakeTransition(target, api)
    }
    if (!shouldUseLightTheme(contentView.context)) {
        restoreTrackedTheme(contentView, api)
        return
    }

    val notificationContext = findBinderForContentOwner(dataOwner as? View, api)
        ?.let(api::getContext)
        ?: contentView.context.applicationContext
        ?: contentView.context
    applyLightExpandedBackground(
        api,
        target,
        notificationContext.withNightMode(Configuration.UI_MODE_NIGHT_NO)
    )
}

internal fun IslandExpandedMediaAmbientFlowHooker.refreshMediaElements() {
    val refresh = Runnable {
        val snapshot = synchronized(activeBinders) { activeBinders.toList() }
        snapshot.forEach { binder ->
            runCatching { applyMediaElements(binder) }
                .onFailure { HookLogger.e(TAG, "刷新展开态媒体元素失败", it) }
        }
    }
    if (Looper.myLooper() == Looper.getMainLooper()) refresh.run()
    else Handler(Looper.getMainLooper()).post(refresh)
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyCardTheme(binder: Any) {
    val api = nativeApi ?: return
    if (!shouldUseLightTheme(binder)) {
        restoreCardTheme(binder)
        return
    }

    val lightContext = api.getContext(binder).withNightMode(Configuration.UI_MODE_NIGHT_NO)
    val colors = CardColors.from(lightContext, contentAccent(api, binder), islandTintStrength())
    api.getHolders(binder).forEach { holder ->
        val player = api.getPlayer(holder)
        if (!applyLightExpandedBackground(api, player, lightContext)) {
            player.post {
                if (activeBinders.contains(binder) && shouldUseLightTheme(binder)) {
                    runCatching {
                        applyLightExpandedBackground(api, player, lightContext)
                    }.onFailure {
                HookLogger.e(TAG, "应用延后的实时通知背景失败", it)
                    }
                }
            }
        }
        applyLightForeground(api, holder, colors)
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyAppearance(binder: Any, allowCoverColor: Boolean) {
    applyMode(binder, allowCoverColor)
    val api = nativeApi ?: return
    if (IslandExpandedMediaBackgroundController.isActive()) {
        if (allowCoverColor) IslandExpandedMediaBackgroundController.apply(binder, api)
    } else {
        IslandExpandedMediaBackgroundController.restore(binder)
        applyCardTheme(binder)
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.islandTintStrength(): Int =
    MediaCardRuntime.prefs?.getInt(
        RootConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_TINT_STRENGTH,
        RootConstants.MEDIA_TINT_STRENGTH_DEFAULT
    )?.coerceIn(
        RootConstants.MEDIA_TINT_STRENGTH_MIN,
        RootConstants.MEDIA_TINT_STRENGTH_MAX
    ) ?: RootConstants.MEDIA_TINT_STRENGTH_DEFAULT

internal fun IslandExpandedMediaAmbientFlowHooker.contentAccent(
    api: NativeApi,
    binder: Any
): Int? {
    val artwork = api.getArtwork(binder)
    // Sama seperti token cover di scheduleCoverColors: instance Drawable bisa dipakai
    // ulang dengan isi cover baru, jadi constantState ikut jadi bagian identitas.
    val token = artwork?.let {
        artworkToken(System.identityHashCode(it), it.constantState?.hashCode())
    }
    accentCache[binder]?.let { cached ->
        if (cached.token == token) return cached.color
    }
    val color = artwork?.let { MediaArtworkSampler.sample(it) }?.let { bitmap ->
        try {
            MediaAmbientFlowPaletteExtractor.extractCoverMainColor(bitmap)
        } finally {
            bitmap.recycle()
        }
    }
    accentCache[binder] = CachedAccent(token, color)
    return color
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyLightForeground(api: NativeApi, holder: Any, colors: CardColors) {
    val seekBar = api.getSeekBar(holder)
    val state = IslandExpandedMediaAmbientFlowHooker.seekBarThemeStates.getOrPut(seekBar) {
        SeekBarThemeState(
            originalColorFilter = api.getSeekBarShaderColorFilter(seekBar),
            originalHeadGlowAlpha = api.getSeekBarHeadGlowAlpha(seekBar)
        )
    }
    state.suppressHeadGlow = true
    api.applyLightForeground(holder, colors)
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyLightExpandedBackground(
    api: NativeApi,
    player: View,
    notificationLightContext: Context
): Boolean {
    val target = api.findExpandedBackgroundTarget(player) ?: return false
    applyLightExpandedBackground(api, target, notificationLightContext)
    return true
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyLightExpandedBackground(
    api: NativeApi,
    target: IslandExpandedBackgroundTarget,
    notificationLightContext: Context
) {
    val state = themeStates.getOrPut(target.owner) {
        val miniBar = api.getMiniBar(target)
        ViewThemeState(
            target = target,
            miniBar = miniBar,
            originalMiniBarTint = miniBar?.backgroundTintList,
            notificationLightContext = notificationLightContext
        )
    }
    state.notificationLightContext = notificationLightContext
    val islandLightContext = target.expandedView.context.withNightMode(
        Configuration.UI_MODE_NIGHT_NO
    )
    api.applyLiveUpdateBackground(target, islandLightContext, notificationLightContext)
    // 横线标识与前景白色层级统一，恢复路径还原 originalMiniBarTint。
    state.miniBar?.backgroundTintList = ColorStateList.valueOf(
        Color.argb(0x99, 0xFF, 0xFF, 0xFF)
    )
}

internal fun IslandExpandedMediaAmbientFlowHooker.shouldUseLightTheme(binder: Any): Boolean {
    val api = nativeApi ?: return false
    return shouldUseLightTheme(api.getContext(binder))
}

/**
 * 原生 `updateBackgroundBg` 每次执行都会重建深色背景（OS4 上还会重建液态玻璃材质），
 * 浅色主题如果只在 binder 事件后应用一次，会被随后任意内容更新冲掉；
 * 在原生重建背景后立即重放缓存的浅色主题，保证模块总是最后写入。
 */
internal fun IslandExpandedMediaAmbientFlowHooker.reapplyTrackedLightTheme(view: View) {
    if (IslandExpandedMediaBackgroundController.isActive()) return
    val api = nativeApi ?: return
    val state = themeStates.values.firstOrNull { it.target.expandedView === view } ?: return
    applyLightExpandedBackground(api, state.target, state.notificationLightContext)
}

internal fun IslandExpandedMediaAmbientFlowHooker.shouldUseLightTheme(context: Context): Boolean {
    return when (currentCardTheme()) {
        RootConstants.MEDIA_CARD_THEME_ALWAYS_LIGHT -> true
        RootConstants.MEDIA_CARD_THEME_ALWAYS_DARK -> false
        else -> !context.resources.configuration.isNightMode
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.restoreTrackedTheme(view: View, api: NativeApi) {
    themeStates.remove(view)?.let { state ->
        IslandExpandedMediaAmbientFlowHooker.lightBackgroundModes.remove(state.target.expandedView)
        state.miniBar?.backgroundTintList = state.originalMiniBarTint
        api.restoreNativeExpandedBackground(state.target)
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.restoreCardTheme(binder: Any) {
    val api = nativeApi ?: return
    api.getHolders(binder).forEach { holder ->
        val player = api.getPlayer(holder)
        val seekBar = api.getSeekBar(holder)
        api.findExpandedBackgroundTarget(player)?.let { target ->
            restoreTrackedTheme(target.owner, api)
        }
        IslandExpandedMediaAmbientFlowHooker.seekBarThemeStates.remove(seekBar)?.let { state ->
            api.setSeekBarShaderColorFilter(seekBar, state.originalColorFilter)
            api.setSeekBarHeadGlowAlpha(seekBar, state.originalHeadGlowAlpha)
        }
        restoringNativeForeground.set(true)
        try {
            api.applyNativeForeground(binder, holder)
        } finally {
            restoringNativeForeground.remove()
        }
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyMediaElements(binder: Any) {
    val api = nativeApi ?: run {
        MediaCardDiagnosticLogger.log(
            stage = "island_expanded_media",
            event = "media_elements_apply_skipped",
            reason = "native_api_unavailable",
            details = "binder=${MediaCardDiagnosticLogger.identity(binder)}",
        )
        return
    }
    val coverStyle = currentCoverStyle()
    val hideCoverSource = hideCoverSource()
    val hideDeviceSwitch = hideDeviceSwitch()
    val playbackActive = api.isPlaying(binder)
    val holders = api.getHolders(binder)
    MediaCardDiagnosticLogger.log(
        stage = "island_expanded_media",
        event = "media_elements_apply_begin",
        details = "binder=${MediaCardDiagnosticLogger.identity(binder)},holders=${holders.size},coverStyle=$coverStyle,hideCover=$hideCoverSource,hideDevice=$hideDeviceSwitch,playing=$playbackActive",
    )
    holders.forEach { holder ->
        IslandExpandedMediaElementController.apply(
            elements = api.getMediaElements(holder),
            coverStyle = coverStyle,
            hideCoverSource = hideCoverSource,
            hideDeviceSwitch = hideDeviceSwitch,
            playbackActive = playbackActive
        )
    }
    MediaCardDiagnosticLogger.log(
        stage = "island_expanded_media",
        event = "media_elements_apply_complete",
        details = "binder=${MediaCardDiagnosticLogger.identity(binder)},holders=${holders.size},coverStyle=$coverStyle,hideCover=$hideCoverSource,hideDevice=$hideDeviceSwitch,playing=$playbackActive",
    )
}

internal fun IslandExpandedMediaAmbientFlowHooker.restoreMediaElements(binder: Any) {
    val api = nativeApi ?: return
    api.getHolders(binder).forEach { holder ->
        IslandExpandedMediaElementController.restore(api.getMediaElements(holder))
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyFakeMediaElements(
    fakeContentView: ViewGroup,
    binder: Any?,
    api: NativeApi
) {
    val coverStyle = currentCoverStyle()
    val hideCoverSource = hideCoverSource()
    val hideDeviceSwitch = hideDeviceSwitch()
    if (
        coverStyle == RootConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_DEFAULT &&
        !hideCoverSource &&
        !hideDeviceSwitch
    ) {
        logFakeMediaSkip("no_override_requested", fakeContentView, binder)
        return
    }
    val fakeExpandedView = fakeContentView.javaClass.methods.firstOrNull {
        it.name == "getFakeExpandedView" && it.parameterTypes.isEmpty()
    }?.invoke(fakeContentView) as? View ?: run {
        logFakeMediaSkip("fake_expanded_view_unavailable", fakeContentView, binder)
        return
    }
    val activeBinder = binder
        ?: synchronized(activeBinders) { activeBinders.firstOrNull() }
        ?: run {
            logFakeMediaSkip("binder_unavailable", fakeContentView, binder)
            return
        }
    val referenceElements = api.getHolders(activeBinder).firstNotNullOfOrNull { holder ->
        runCatching { api.getMediaElements(holder) }.getOrNull()
    } ?: run {
        logFakeMediaSkip("reference_holder_unavailable", fakeContentView, activeBinder)
        return
    }
    IslandExpandedMediaElementController.applyToFakeView(
        fakeExpandedView = fakeExpandedView,
        referenceElements = referenceElements,
        coverStyle = coverStyle,
        hideCoverSource = hideCoverSource,
        hideDeviceSwitch = hideDeviceSwitch
    )
}

internal fun IslandExpandedMediaAmbientFlowHooker.logFakeMediaSkip(reason: String, contentView: View, binder: Any?) {
    if (!BuildConfig.DEBUG) return
    MediaCardDiagnosticLogger.log(
        stage = "island_fake_media_resolve",
        event = "apply_skipped",
        reason = reason,
        details = "build=${BuildConfig.VERSION_CODE},fake=${MediaCardDiagnosticLogger.view(contentView)}," +
            "binder=${MediaCardDiagnosticLogger.identity(binder)}",
        positionSample = true,
    )
}

internal fun IslandExpandedMediaAmbientFlowHooker.applyMode(binder: Any, allowCoverColor: Boolean) {
    val api = nativeApi ?: return
    val views = api.getMusicBgViews(binder)
    if (views.isEmpty()) return

    if (IslandExpandedMediaBackgroundController.isActive()) {
        removeCustomFlow(binder)
        binderStates[binder]?.request?.incrementAndGet()
        views.forEach { view -> hideAmbientFlow(view, api) }
        return
    }

    when (currentMode()) {
        RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DISABLED -> {
            removeCustomFlow(binder)
            binderStates[binder]?.request?.incrementAndGet()
            views.forEach { view -> hideAmbientFlow(view, api) }
        }

        RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_COVER_COLOR -> {
            removeCustomFlow(binder)
            views.forEach { restoreViewAlpha(it) }
            if (allowCoverColor) scheduleCoverColors(binder, views.first(), api)
        }

        RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_CUSTOM_FULL -> {
            views.forEach { view -> hideAmbientFlow(view, api) }
            val state = binderStates.getOrPut(binder) { BinderState() }
            val customViews = syncCustomFlowViews(state, views)
            if (customViews.isEmpty()) return
            customViews.forEach { configureCustomFlowView(binder, state, it, api) }
            if (allowCoverColor) scheduleCustomFlowColors(binder, state, api)
        }

        else -> {
            removeCustomFlow(binder)
            binderStates[binder]?.request?.incrementAndGet()
            views.forEach { restoreViewAlpha(it) }
        }
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.syncCustomFlowViews(
    state: BinderState,
    anchors: List<View>
): List<MediaFlowBackgroundView> {
    val currentAnchors = anchors.toSet()
    state.customViews.keys.filter { it !in currentAnchors }.forEach { staleAnchor ->
        state.customViews.remove(staleAnchor)?.let { staleView ->
            (staleView.parent as? ViewGroup)?.removeView(staleView)
        }
    }
    return anchors.mapNotNull { anchor -> ensureCustomFlowView(state, anchor) }
}

internal fun IslandExpandedMediaAmbientFlowHooker.ensureCustomFlowView(
    state: BinderState,
    anchor: View
): MediaFlowBackgroundView? {
    state.customViews[anchor]?.takeIf { it.parent === anchor.parent }?.let { return it }
    state.customViews.remove(anchor)?.let { staleView ->
        (staleView.parent as? ViewGroup)?.removeView(staleView)
    }
    val parent = anchor.parent as? ViewGroup ?: return null
    val ownedViews = state.customViews.values.toSet()
    for (index in parent.childCount - 1 downTo 0) {
        val child = parent.getChildAt(index)
        if (child.tag == CUSTOM_FLOW_VIEW_TAG && child !in ownedViews) {
            parent.removeViewAt(index)
        }
    }
    val layoutParams = MediaFlowOverlayLayout.copyForOverlay(anchor.layoutParams) ?: return null
    val view = MediaFlowBackgroundView(anchor.context, state.customTimeline, appleMusicStyle = true).apply {
        tag = CUSTOM_FLOW_VIEW_TAG
        outlineProvider = anchor.outlineProvider
        clipToOutline = anchor.clipToOutline
    }
    val index = (parent.indexOfChild(anchor) + 1).coerceAtMost(parent.childCount)
    parent.addView(view, index, layoutParams)
    state.customViews[anchor] = view
    return view
}

internal fun IslandExpandedMediaAmbientFlowHooker.configureCustomFlowView(
    binder: Any,
    state: BinderState,
    view: MediaFlowBackgroundView,
    api: NativeApi
) {
    view.visibility = if (state.customArtwork != null) View.VISIBLE else View.INVISIBLE
    view.update(
        artwork = state.customArtwork,
        tone = if (shouldUseLightTheme(binder)) MediaFlowTone.LIGHT else MediaFlowTone.DARK,
        playing = api.isPlaying(binder) && state.customArtwork != null
    )
}

internal fun IslandExpandedMediaAmbientFlowHooker.scheduleCustomFlowColors(
    binder: Any,
    state: BinderState,
    api: NativeApi
) {
    val drawable = api.getArtwork(binder) ?: return
    val token = "${System.identityHashCode(drawable)}:${drawable.constantState?.hashCode() ?: 0}"
    if (state.customColorToken == token && state.customArtwork != null) {
        state.customViews.values.toList().forEach {
            configureCustomFlowView(binder, state, it, api)
        }
        return
    }
    val bitmap = MediaArtworkSampler.sample(drawable) ?: return
    state.customColorToken = token
    // Keep the displayed artwork while the next request is prepared.
    val request = state.request.incrementAndGet()
    runCatching {
        colorExecutor.execute {
            if (binderStates[binder] !== state || state.request.get() != request) {
                bitmap.recycle()
                return@execute
            }
            val artwork = runCatching { MediaFlowArtwork.prepare(bitmap, blur = false) }
                .onFailure { HookLogger.e(TAG, "提取展开态媒体柔光颜色失败", it) }
                .getOrNull()
            bitmap.recycle()
            Handler(Looper.getMainLooper()).post {
                if (binderStates[binder] !== state || state.request.get() != request) return@post
                if (!isCustomMode(currentMode()) || artwork == null) {
                    if (artwork == null) state.customColorToken = null
                    return@post
                }
                state.customArtwork = artwork
                state.customViews.values.toList().forEach {
                    configureCustomFlowView(binder, state, it, api)
                }
            }
        }
    }.onFailure { error ->
        bitmap.recycle()
        HookLogger.e(TAG, "调度展开态媒体柔光取色失败", error)
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.removeCustomFlow(binder: Any) {
    synchronized(fakeFlowStates) {
        fakeFlowStates.filterValues { it.binder === binder }.keys.toList()
    }.forEach { removeCustomFakeFlow(it) }
    val state = binderStates[binder] ?: return
    state.customViews.values.toList().forEach { view ->
        view.update(
            tone = MediaFlowTone.DARK,
            playing = false
        )
        (view.parent as? ViewGroup)?.removeView(view)
    }
    state.customViews.clear()
    state.customColorToken = null
    state.customArtwork = null
}

internal fun IslandExpandedMediaAmbientFlowHooker.scheduleCoverColors(binder: Any, primaryView: View, api: NativeApi) {
    val drawable = api.getArtwork(binder) ?: return
    val token = "${System.identityHashCode(drawable)}:${drawable.constantState?.hashCode() ?: 0}"
    val state = binderStates.getOrPut(binder) { BinderState() }
    if (state.colorToken == token) {
        if (BuildConfig.DEBUG) {
            HookLogger.d(
                TAG,
                "流光取色: token未变 重放=${state.palette?.mainColor?.let { "#%06X".format(it) } ?: "null"}"
            )
        }
        state.palette?.let { palette ->
            api.setGradientColor(primaryView, palette.mainColor, palette.colors)
        }
        return
    }
    if (BuildConfig.DEBUG) {
        HookLogger.d(
            TAG,
            "流光取色: 新token old=${state.colorToken} new=$token " +
                "drawable=${drawable.javaClass.simpleName}@${System.identityHashCode(drawable)}"
        )
    }
    val bitmap = MediaArtworkSampler.sample(drawable) ?: return
    state.colorToken = token
    state.palette = null
    val request = state.request.incrementAndGet()

    runCatching {
        colorExecutor.execute {
            if (binderStates[binder] !== state || state.request.get() != request) {
                bitmap.recycle()
                return@execute
            }
            val palette = runCatching {
                MediaAmbientFlowPaletteExtractor.extractCoverMainColor(bitmap)
                    ?.let(api::createPalette)
            }
                .onFailure { HookLogger.e(TAG, "提取展开态媒体颜色失败", it) }
                .getOrNull()
            bitmap.recycle()
            primaryView.post {
                val current = binderStates[binder]
                if (current !== state || current.request.get() != request) return@post
                if (palette == null) {
                    current.colorToken = null
                    return@post
                }
                if (currentMode() !=
                    RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_COVER_COLOR
                ) return@post
                val currentPrimary = api.getMusicBgViews(binder).firstOrNull() ?: return@post
                current.palette = palette
                if (BuildConfig.DEBUG) {
                    HookLogger.d(TAG, "流光取色应用: mainColor=#%06X".format(palette.mainColor))
                }
                api.setGradientColor(currentPrimary, palette.mainColor, palette.colors)
            }
        }
    }.onFailure { error ->
        bitmap.recycle()
        HookLogger.e(TAG, "调度展开态媒体取色任务失败", error)
    }
}

internal fun IslandExpandedMediaAmbientFlowHooker.cleanupBinder(binder: Any) {
    activeBinders.remove(binder)
    accentCache.remove(binder)
    IslandExpandedMediaBackgroundController.restore(binder)
    restoreCardTheme(binder)
    restoreMediaElements(binder)
    removeCustomFlow(binder)
    binderStates.remove(binder)?.request?.incrementAndGet()
    nativeApi?.getMusicBgViews(binder)?.forEach { restoreViewAlpha(it) }
}

internal fun IslandExpandedMediaAmbientFlowHooker.restoreViewAlpha(view: View) {
    val original = view.getTag(ORIGINAL_ALPHA_TAG_KEY) as? Float ?: return
    view.setTag(ORIGINAL_ALPHA_TAG_KEY, null)
    if (view.alpha == 0f) view.alpha = original
}

internal fun IslandExpandedMediaAmbientFlowHooker.hideAmbientFlow(view: View, api: NativeApi) {
    val alreadyHidden = view.getTag(ORIGINAL_ALPHA_TAG_KEY) != null && view.alpha == 0f
    if (alreadyHidden) return
    if (view.getTag(ORIGINAL_ALPHA_TAG_KEY) == null) {
        view.setTag(ORIGINAL_ALPHA_TAG_KEY, view.alpha)
    }
    view.alpha = 0f
    api.pause(view)
}

internal fun IslandExpandedMediaAmbientFlowHooker.isExpandedIslandView(view: View): Boolean {
    var current: View? = view
    repeat(8) {
        val parent = current?.parent ?: return false
        if (parent.javaClass.name.contains(".notification.mediaisland.")) return true
        current = parent as? View ?: return false
    }
    return false
}

internal fun IslandExpandedMediaAmbientFlowHooker.currentMode(): Int {
    if (!SystemUiEnhancementGate.isEnabled()) {
        return RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DEFAULT
    }
    return prefs?.getInt(
        RootConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE,
        RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE
    )?.coerceIn(
        RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DEFAULT,
        RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_CUSTOM_FULL
    ) ?: RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE
}

internal fun IslandExpandedMediaAmbientFlowHooker.isCustomMode(mode: Int): Boolean =
    mode == RootConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_CUSTOM_FULL

internal fun IslandExpandedMediaAmbientFlowHooker.currentCardTheme(): Int {
    if (!SystemUiEnhancementGate.isEnabled()) {
        return RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME
    }
    return prefs?.getInt(
        RootConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME,
        RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME
    )?.coerceIn(
        RootConstants.MEDIA_CARD_THEME_FOLLOW_SYSTEM,
        RootConstants.MEDIA_CARD_THEME_ALWAYS_DARK
    ) ?: RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME
}

internal fun IslandExpandedMediaAmbientFlowHooker.currentCoverStyle(): Int {
    if (!SystemUiEnhancementGate.isEnabled()) {
        return RootConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_DEFAULT
    }
    return prefs?.getInt(
        RootConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE,
        RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE
    )?.coerceIn(
        RootConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_DEFAULT,
        RootConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_HIDDEN
    ) ?: RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE
}

internal fun IslandExpandedMediaAmbientFlowHooker.hideCoverSource(): Boolean {
    if (!SystemUiEnhancementGate.isEnabled()) return false
    return prefs?.getBoolean(
        RootConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE,
        RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE
    ) ?: RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE
}

internal fun IslandExpandedMediaAmbientFlowHooker.hideDeviceSwitch(): Boolean {
    if (!SystemUiEnhancementGate.isEnabled()) return false
    return prefs?.getBoolean(
        RootConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH,
        RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH
    ) ?: RootConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH
}

internal val Configuration.isNightMode: Boolean
    get() = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

internal fun Context.withNightMode(nightMode: Int): Context {
    val configuration = Configuration(resources.configuration).apply {
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
    }
    return createConfigurationContext(configuration)
}
