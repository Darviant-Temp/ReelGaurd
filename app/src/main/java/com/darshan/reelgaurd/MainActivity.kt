package com.darshan.reelguard

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var svc: TextView
    private lateinit var limitBox: EditText
    private lateinit var sStart: Button
    private lateinit var sEnd: Button
    private val s by lazy { Store(this) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 120, 56, 56)
            setBackgroundColor(0xFFFAFAF7.toInt())
        }
        fun label(t: String, sp: Float, bold: Boolean = false) = TextView(this).apply {
            setText(t); textSize = sp; setTextColor(0xFF111111.toInt())
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 16, 0, 16)
        }.also { col.addView(it) }
        fun btn(t: String, go: () -> Unit) = Button(this).apply {
            setText(t); isAllCaps = false; setTextColor(Color.WHITE)
            background = GradientDrawable().apply { setColor(0xFF111111.toInt()); cornerRadius = 32f }
            setOnClickListener { go() }
        }.also { col.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = 20 }) }

        label("ReelGuard", 30f, true)
        status = label("", 18f)
        svc = label("", 14f)
        btn("1. Allow restricted settings (App info)") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
        btn("2. Turn on accessibility") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        btn("3. Battery: set to Unrestricted") { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        label("Daily reel limit (a new limit applies from tomorrow)", 14f)
        limitBox = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER; setTextColor(0xFF111111.toInt()) }
        col.addView(limitBox)
        btn("Save limit") {
            s.nextLimit = limitBox.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: s.nextLimit
            Toast.makeText(this, "Saved. Applies from tomorrow.", Toast.LENGTH_SHORT).show()
            refresh()
        }
        label("Sleep window (feeds blocked)", 14f)
        sStart = btn("") { pick(true) }
        sEnd = btn("") { pick(false) }
        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)

    private fun pick(start: Boolean) {
        val cur = if (start) s.sleepStart else s.sleepEnd
        TimePickerDialog(this, { _, h, m ->
            if (start) { s.sleepStart = h * 60 + m } else { s.sleepEnd = h * 60 + m }
            refresh()
        }, cur / 60, cur % 60, true).show()
    }

    private fun refresh() {
        s.rollover()
        val on = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains(packageName) == true
        svc.text = if (on) "Accessibility: ON" else "Accessibility: OFF. Use steps 1 to 3 below."
        status.text = "Today: ${s.count} / ${s.activeLimit} reels" + when {
            s.asleep() -> "\nSleep time: feeds blocked"
            s.limitHit() -> "\nLimit hit: blocked until tomorrow"
            else -> ""
        }
        limitBox.setText(s.nextLimit.toString())
        sStart.text = "Sleep starts: ${fmt(s.sleepStart)}"
        sEnd.text = "Sleep ends: ${fmt(s.sleepEnd)}"
    }
}
