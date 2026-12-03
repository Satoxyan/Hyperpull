package io.github.satoxyan.hyperpull.util

import android.view.View
import io.github.satoxyan.hyperpull.BuildConfig
import java.util.concurrent.atomic.AtomicLong

object MediaCardDiagnosticLogger {
    private const val TAG = "MediaCardDiag"
    private const val PREFIX = "[MEDIA_CARD_DIAG]"
    private const val MAX_TEXT_CHARS = 80
    private val sequence = AtomicLong(0)

    inline fun logLazy(
        stage: String,
        event: String,
        reason: String? = null,
        positionSample: Boolean = false,
        details: () -> String,
    ) {
        if (!BuildConfig.DEBUG) return
        log(stage, event, reason, details(), positionSample)
    }

    fun log(
        stage: String,
        event: String,
        reason: String? = null,
        details: String = "",
        positionSample: Boolean = false,
    ) {
        if (!BuildConfig.DEBUG) return
        val message = buildString {
            append(PREFIX)
            append(" seq=").append(sequence.incrementAndGet())
            append(" stage=").append(sanitize(stage))
            append(" event=").append(sanitize(event))
            reason?.takeIf(String::isNotBlank)?.let { append(" reason=").append(sanitize(it)) }
            if (details.isNotBlank()) append(" ").append(details.trim())
        }
        runCatching { HookLogger.i(TAG, message) }
    }

    fun view(view: View?): String {
        if (view == null) return "null"
        return "${view.javaClass.simpleName}@${System.identityHashCode(view)}" +
            "{visibility=${view.visibility},shown=${view.isShown},attached=${view.isAttachedToWindow}," +
            "alpha=${view.alpha},size=${view.width}x${view.height}}"
    }

    fun identity(value: Any?): String = value?.let {
        "${it.javaClass.simpleName}@${System.identityHashCode(it)}"
    } ?: "null"

    fun sanitize(value: Any?): String = value?.toString()
        ?.replace(Regex("\\s+"), " ")
        ?.trim()
        ?.take(MAX_TEXT_CHARS)
        ?.replace(',', ';')
        .orEmpty()
}
