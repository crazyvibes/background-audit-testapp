package io.github.crazyvibes.backgroundaudit.testapp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** In-memory action log for this run — every permission request, settings round-trip
 * and audit re-run, newest first. Not persisted; it exists to make a test session
 * legible, not to survive process death. */
internal object AppLog {
    private val entries = mutableListOf<String>()
    private val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun add(message: String) {
        entries.add(0, "${formatter.format(Date())}  $message")
    }

    fun clear() = entries.clear()

    fun text(): String = if (entries.isEmpty()) "No log entries yet." else entries.joinToString("\n")
}

internal fun showLogDialog(context: Context, onCleared: () -> Unit) {
    val textView = TextView(context).apply {
        text = AppLog.text()
        textSize = 13f
        typeface = Typeface.MONOSPACE
        setPadding(48, 32, 48, 32)
    }

    MaterialAlertDialogBuilder(context)
        .setTitle("Activity log")
        .setView(ScrollView(context).apply { addView(textView) })
        .setPositiveButton("Copy") { _, _ ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("BackgroundAudit log", AppLog.text()))
        }
        .setNeutralButton("Clear") { _, _ ->
            AppLog.clear()
            onCleared()
        }
        .setNegativeButton("Close", null)
        .show()
}
