package inc.flide.vim8.lib.android

import android.content.Context
import android.os.Build
import inc.flide.vim8.BuildConfig
import java.io.File

/**
 * Stores the stack trace of the last uncaught exception in a file, so it can be copied
 * from the keyboard's quick settings and shared, without needing adb/logcat.
 */
class CrashReporter(
    private val file: File,
    private val header: () -> String = ::deviceHeader
) {
    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                file.writeText(format(thread.name, throwable))
            } catch (_: Exception) {
                // Never let the crash reporter itself hide the original crash.
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun format(threadName: String, throwable: Throwable): String = buildString {
        appendLine(header())
        appendLine("Thread: $threadName")
        appendLine()
        append(throwable.stackTraceToString())
    }

    fun lastCrash(): String? = file.takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }

    fun clear() {
        file.delete()
    }

    companion object {
        private const val FILE_NAME = "last_crash.txt"

        fun of(context: Context): CrashReporter = CrashReporter(File(context.filesDir, FILE_NAME))

        private fun deviceHeader(): String =
            "Octavim ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), " +
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), " +
                "${Build.MANUFACTURER} ${Build.MODEL}"
    }
}
