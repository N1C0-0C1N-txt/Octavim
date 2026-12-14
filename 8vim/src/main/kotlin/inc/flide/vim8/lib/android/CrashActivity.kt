package inc.flide.vim8.lib.android

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import inc.flide.vim8.R
import java.io.File

/**
 * Shows the last crash report right after a crash. Runs in its own process (":crash") and uses
 * plain Android views only, so it still works when the app's own initialization is what crashes.
 */
class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = CrashReporter.of(this).lastCrash().orEmpty()
        val padding = (16 * resources.displayMetrics.density).toInt()

        val title = TextView(this).apply {
            setText(R.string.crash__title)
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
        }
        val summary = TextView(this).apply {
            setText(R.string.crash__summary)
            setPadding(0, padding / 2, 0, padding / 2)
        }
        val copy = Button(this).apply {
            setText(R.string.crash__copy)
            setOnClickListener {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Octavim crash report", report))
                Toast.makeText(context, R.string.quick_settings__crash__copied, Toast.LENGTH_SHORT)
                    .show()
            }
        }
        val close = Button(this).apply {
            setText(R.string.crash__close)
            setOnClickListener { finish() }
        }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(copy)
            addView(close)
        }
        val text = TextView(this).apply {
            this.text = report
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextIsSelectable(true)
        }

        setContentView(
            ScrollView(this).apply {
                fitsSystemWindows = true
                addView(
                    LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(padding, padding, padding, padding)
                        addView(title)
                        addView(summary)
                        addView(buttons)
                        addView(
                            HorizontalScrollView(context).apply { addView(text) },
                            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
                        )
                    }
                )
            }
        )
    }

    companion object {
        private const val PROCESS_SUFFIX = ":crash"

        fun start(context: Context) {
            if (isCrashProcess()) return
            context.startActivity(
                Intent(context, CrashActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }

        fun isCrashProcess(): Boolean = currentProcessName().endsWith(PROCESS_SUFFIX)

        private fun currentProcessName(): String =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Application.getProcessName()
            } else {
                try {
                    File("/proc/self/cmdline").readText().trimEnd('\u0000')
                } catch (_: Exception) {
                    ""
                }
            }
    }
}
