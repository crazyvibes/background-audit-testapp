package io.github.crazyvibes.backgroundaudit.testapp

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import io.github.crazyvibes.backgroundaudit.BackgroundAudit
import io.github.crazyvibes.backgroundaudit.Finding
import io.github.crazyvibes.backgroundaudit.Severity

class MainActivity : ComponentActivity() {

    private lateinit var container: LinearLayout

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            results.forEach { (permission, granted) ->
                AppLog.add("$permission -> ${if (granted) "granted" else "denied"}")
            }
            refresh()
        }

    private val settingsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            AppLog.add("Returned from settings")
            refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        setContentView(ScrollView(this).apply { addView(container) })
    }

    override fun onResume() {
        super.onResume()
        // Covers both the initial launch (onResume always follows onCreate) and every
        // return from a permission dialog or settings screen.
        refresh()
    }

    private fun refresh() {
        container.removeAllViews()

        val report = BackgroundAudit.inspect(this)
        // report.toReportString() is the SDK's own raw text dump — log it verbatim so
        // the log popup always has the exact output the library produced, not just a
        // summary of what the card UI re-renders.
        AppLog.add("Audit run:\n${report.toReportString()}")

        container.addView(headerCard(report.device.toString(), report.severity))
        container.addView(actionsRow())
        container.addView(sectionHeader("Findings (${report.findings.size})"))

        if (report.findings.isEmpty()) {
            container.addView(emptyStateCard("No restrictions detected."))
        } else {
            report.findings.forEach { finding -> container.addView(findingCard(finding)) }
        }

        container.addView(sectionHeader("Permissions & toggles"))
        permissionCatalog()
            .filter { Build.VERSION.SDK_INT >= it.minSdk }
            .forEach { row -> container.addView(permissionRowCard(row)) }
    }

    // ---- section builders ---------------------------------------------------------

    private fun headerCard(deviceLine: String, severity: Severity): View =
        card {
            addView(
                textView(deviceLine, sizeSp = 13f, color = Color.parseColor("#616161")),
            )
            addView(
                textView("Overall: ${severity.name}", sizeSp = 18f, bold = true, color = severityColor(severity)),
                marginTop = 8,
            )
        }

    private fun actionsRow(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(12) }

            addView(
                MaterialButton(this@MainActivity).apply {
                    text = "Re-run audit"
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        .apply { marginEnd = dp(8) }
                    setOnClickListener {
                        AppLog.add("Re-run audit tapped")
                        refresh()
                    }
                },
            )
            addView(
                outlinedButton("View logs").apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener { showLogDialog(this@MainActivity) { refresh() } }
                },
            )
        }

    private fun findingCard(finding: Finding): View =
        card {
            addView(badge(finding.severity))
            addView(textView(finding.title, sizeSp = 15f, bold = true), marginTop = 8)
            addView(
                textView(finding.detail, sizeSp = 13f, color = Color.parseColor("#424242")),
                marginTop = 4,
            )

            val remediation = finding.remediation
            if (remediation != null) {
                addView(
                    outlinedButton("Fix: ${remediation.userAction}").apply {
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ).apply { topMargin = dp(10) }
                        setOnClickListener { fixFinding(finding) }
                    },
                )
            }
        }

    private fun fixFinding(finding: Finding) {
        val remediation = finding.remediation
        val intent = remediation?.settingsIntent(this)
        if (intent != null) {
            AppLog.add("Fix tapped: ${finding.id} -> opening resolved settings screen")
            settingsLauncher.launch(intent)
            return
        }

        AppLog.add("Fix tapped: ${finding.id} -> no resolvable screen, falling back to app details")
        settingsLauncher.launch(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
        )
    }

    private fun permissionRowCard(row: PermissionRow): View {
        val status = row.status(this)
        return card {
            addView(textView(row.label, sizeSp = 15f, bold = true))
            addView(
                textView(status.display, sizeSp = 13f, color = statusColor(status)),
                marginTop = 4,
            )
            addView(
                outlinedButton(row.actionLabel).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = dp(10) }
                    setOnClickListener { performRowAction(row) }
                },
            )
        }
    }

    private fun performRowAction(row: PermissionRow) {
        when (val action = row.action) {
            is RowAction.RequestPermissions -> {
                AppLog.add("Requesting ${action.permissions.joinToString()} for '${row.label}'")
                permissionLauncher.launch(action.permissions)
            }
            is RowAction.OpenSettings -> {
                AppLog.add("Opening settings for '${row.label}'")
                settingsLauncher.launch(action.intentProvider(this))
            }
        }
    }

    // ---- small view factories -------------------------------------------------------

    private fun sectionHeader(text: String): View =
        textView(text, sizeSp = 16f, bold = true).apply {
            (layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(20)
            setPadding(0, dp(20), 0, dp(4))
        }

    private fun emptyStateCard(text: String): View = card {
        addView(textView(text, sizeSp = 14f, color = Color.parseColor("#2E7D32")))
    }

    private fun card(build: LinearLayout.() -> Unit): MaterialCardView =
        MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(10) }
            radius = dp(10).toFloat()
            cardElevation = dp(2).toFloat()
            useCompatPadding = true

            addView(
                LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16), dp(16), dp(16), dp(16))
                    build()
                },
            )
        }

    private fun badge(severity: Severity): View =
        TextView(this).apply {
            text = severity.name
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setBackgroundColor(severityColor(severity))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

    private fun textView(
        text: String,
        sizeSp: Float,
        bold: Boolean = false,
        color: Int = Color.parseColor("#212121"),
    ): TextView =
        TextView(this).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun ViewGroup.addView(view: View, marginTop: Int) {
        val params = (view.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.topMargin = dp(marginTop)
        view.layoutParams = params
        addView(view)
    }

    private fun outlinedButton(label: String): MaterialButton =
        MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = label
        }

    private fun severityColor(severity: Severity): Int = when (severity) {
        Severity.INFO -> Color.parseColor("#2E7D32")
        Severity.DEGRADED -> Color.parseColor("#F9A825")
        Severity.RESTRICTED -> Color.parseColor("#EF6C00")
        Severity.BLOCKED -> Color.parseColor("#C62828")
    }

    private fun statusColor(status: RowStatus): Int = when (status) {
        RowStatus.GRANTED -> Color.parseColor("#2E7D32")
        RowStatus.DENIED -> Color.parseColor("#C62828")
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
