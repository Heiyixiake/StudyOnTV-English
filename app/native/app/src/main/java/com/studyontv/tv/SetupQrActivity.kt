package com.studyontv.tv

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.WebView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * First-run setup screen for the USB / retail flow.
 *
 * Shows a QR code that opens the Parent app download (GitHub Release, fixed URL),
 * a short 3-step guide, and two focusable options:
 *   - "Scan & install Parent app" (highlighted, opens the download URL on device)
 *   - "Skip, configure permissions" (continues to the original permission guide)
 *
 * The QR is rendered by a small WebView using the bundled qrcode.min.js. If the
 * device has no WebView (stripped TV firmware), we degrade to a tappable text link.
 * UI is native (TvUi) so remote / D-pad navigation always works.
 */
class SetupQrActivity : Activity() {
    companion object {
        // Fixed download URL for the Parent app. Keep in sync with the en-build release.
        const val PARENT_APK_URL =
            "https://github.com/Heiyixiake/StudyOnTV-English/releases/download/en-build/QuizFirst-Parent.apk"
        const val RELEASE_PAGE_URL =
            "https://github.com/Heiyixiake/StudyOnTV-English/releases/tag/en-build"
    }

    private val tv get() = DeviceBridge.isTv(this)
    private fun dp(v: Int) = TvUi.dp(this, v)

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DeviceRuntime.ensure(this)
        if (tv) requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        val p = TvUi.palette(this)
        window.decorView.setBackgroundColor(p.bg)

        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        left.addView(TvUi.text(this, "SETUP · 1 OF 2", if (tv) 15f else 13f, p.text2, true))
        left.addView(TvUi.text(this, "Install the Parent app", if (tv) 34f else 26f, p.text, true).apply {
            setLineSpacing(0f, 1.12f)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        left.addView(TvUi.text(this,
            "Scan the code with your phone to download the Parent app. " +
            "Use it to grant permissions and control this TV — no computer needed.",
            if (tv) 16f else 14f, p.text2).apply { setLineSpacing(0f, 1.3f) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })

        val steps = listOf(
            "1. Scan the QR code with your phone camera.",
            "2. Install the downloaded Parent app (allow unknown sources).",
            "3. Open it, find this TV, then fix permissions & remote-control."
        )
        val stepsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply { setColor(p.surface); cornerRadius = dp(14).toFloat() }
        }
        steps.forEach { s ->
            stepsBox.addView(TvUi.text(this, s, if (tv) 14f else 13f, p.text),
                LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
        left.addView(stepsBox, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(22) })

        val scanBtn = TvUi.button(this, "Open download page", true) { openDownload() }
            .apply { minHeight = dp(54); minimumHeight = dp(54) }
        val skipBtn = TvUi.button(this, "Skip for now · set up permissions") { continueToPermissions() }
            .apply { minHeight = dp(54); minimumHeight = dp(54) }
        left.addView(scanBtn, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        left.addView(skipBtn, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        // Right: QR code card (WebView) with graceful text fallback
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = GradientDrawable().apply { setColor(p.surface); cornerRadius = dp(18).toFloat() }
        }
        right.addView(TvUi.text(this, "Parent app", if (tv) 18f else 16f, p.text, true))
        val qrHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val qrView = buildQrView(PARENT_APK_URL, p)
        if (qrView != null) {
            qrHolder.addView(qrView, LinearLayout.LayoutParams(dp(280), dp(280)).apply { topMargin = dp(16) })
        } else {
            val link = TvUi.text(this, RELEASE_PAGE_URL, if (tv) 14f else 12f, p.text2).apply {
                setTextIsSelectable(true)
                setOnClickListener { openDownload() }
            }
            qrHolder.addView(link, LinearLayout.LayoutParams(dp(300), -2).apply { topMargin = dp(20) })
        }
        right.addView(qrHolder)
        right.addView(TvUi.text(this, "Scan with any phone camera", if (tv) 13f else 12f, p.text2)
            .apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        val root: View = if (tv || resources.configuration.screenWidthDp >= 840) {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(64), dp(28), dp(64), dp(28))
                addView(ScrollView(this@SetupQrActivity).apply {
                    isVerticalScrollBarEnabled = false; clipToPadding = false
                    addView(left)
                }, LinearLayout.LayoutParams(0, -2, 0.5f))
                addView(right, LinearLayout.LayoutParams(0, -2, 0.5f).apply { leftMargin = dp(48) })
            }
        } else {
            ScrollView(this).apply {
                isFillViewport = true
                addView(LinearLayout(this@SetupQrActivity).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(28), dp(20), dp(24))
                    addView(left)
                    addView(right, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
                })
            }
        }
        setContentView(root)
        scanBtn.requestFocus()
    }

    /** Render a QR code via a tiny inline HTML page using the bundled qrcode.min.js. */
    private fun buildQrView(url: String, p: TvUi.Palette): View? {
        val js = try {
            assets.open("web/assets/js/qrcode.min.js").bufferedReader().use { it.readText() }
        } catch (_: Throwable) { return null }
        val hex = { c: Int -> String.format("#%06X", 0xFFFFFF and c) }
        val html = """<!doctype html><html><head><meta charset="utf-8">
<style>html,body{margin:0;background:${hex(p.surface)};}#q{display:flex;justify-content:center;align-items:center;height:100vh;}#q img{width:280px;height:280px;}</style>
<script>$js</script></head><body><div id="q"></div>
<script>
try { var qr = window.qrcode(0, 'M'); qr.addData(${jsString(url)}); qr.make();
  document.getElementById('q').innerHTML = qr.createImgTag(8, 8); }
catch(e) { document.getElementById('q').innerText = ${jsString(url)}; }
</script></body></html>"""
        return try {
            WebView(this).apply {
                setBackgroundColor(p.surface)
                isFocusable = false
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            }
        } catch (_: Throwable) { null }
    }

    private fun jsString(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

    private fun openDownload() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PARENT_APK_URL)))
        } catch (_: Throwable) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASE_PAGE_URL))) }
            catch (_: Throwable) { Toast.makeText(this, RELEASE_PAGE_URL, Toast.LENGTH_LONG).show() }
        }
    }

    private fun continueToPermissions() {
        startActivity(Intent(this, OnboardingActivity::class.java))
        finish()
    }
}
