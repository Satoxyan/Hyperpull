package io.github.satoxyan.hyperpull.util

import android.util.Log
import io.github.libxposed.api.XposedModule

object HookLogger {
    private const val TAG = "HyperPull"

    @Volatile
    var module: XposedModule? = null

    fun d(tag: String, message: String) = write(Log.DEBUG, tag, message, null)
    fun i(tag: String, message: String) = write(Log.INFO, tag, message, null)
    fun w(tag: String, message: String, throwable: Throwable? = null) =
        write(Log.WARN, tag, message, throwable)
    fun e(tag: String, message: String, throwable: Throwable? = null) =
        write(Log.ERROR, tag, message, throwable)

    private fun write(priority: Int, tag: String, message: String, throwable: Throwable?) {
        val line = "$tag: $message"
        runCatching { Log.println(priority, TAG, line) }
        runCatching { module?.log(priority, null, line, throwable) }
    }
}
