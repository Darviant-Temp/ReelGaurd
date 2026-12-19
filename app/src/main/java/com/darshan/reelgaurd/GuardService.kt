package com.darshan.reelguard

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import android.widget.Toast

class GuardService : AccessibilityService() {
    private val ids = mapOf(
        "com.instagram.android" to listOf("clips_viewer_view_pager", "clips_swipe_refresh_container"),
        "com.google.android.youtube" to listOf("reel_recycler", "reel_player_page_container"),
    )
    private val tracked = setOf(
        "com.instagram.android", "com.instagram.lite", "com.google.android.youtube",
        "com.facebook.katana", "com.facebook.lite", "com.snapchat.android",
    )
    private val labels = listOf("Reels", "Shorts", "Spotlight")
    private var pill: TextView? = null
    private var lastCheck = 0L
    private var lastCount = 0L
    private var lastBlock = 0L
    private val wm: WindowManager get() = getSystemService(WINDOW_SERVICE) as WindowManager

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg !in tracked) {
            if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) hide()
            return
        }
        val scroll = e.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED
        if (!scroll && e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastCheck < 350) return
        lastCheck = now
        val root = rootInActiveWindow ?: return
        if (!inReel(root, pkg)) { hide(); return }
        val s = Store(this)
        s.rollover()
        if (s.blocked()) { block(); return }
        if (scroll && now - lastCount > 800) { lastCount = now; s.count = s.count + 1 }
        show("${s.count} / ${s.activeLimit}")
        if (s.blocked()) block()
    }

    private fun inReel(root: AccessibilityNodeInfo, pkg: String): Boolean {
        ids[pkg]?.forEach {
            if (root.findAccessibilityNodeInfosByViewId("$pkg:id/$it").isNotEmpty()) return true
        }
        return selectedTab(root, 0)
    }

    // Fallback: a selected tab labelled Reels / Shorts / Spotlight.
    private fun selectedTab(n: AccessibilityNodeInfo?, depth: Int): Boolean {
        if (n == null || depth > 14) return false
        if (n.isSelected) {
            val t = (n.contentDescription ?: n.text)?.toString() ?: ""
            if (labels.any { t.startsWith(it, ignoreCase = true) }) return true
        }
        for (i in 0 until n.childCount) if (selectedTab(n.getChild(i), depth + 1)) return true
        return false
    }

    private fun block() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBlock < 700) return
        performGlobalAction(if (now - lastBlock < 4000) GLOBAL_ACTION_HOME else GLOBAL_ACTION_BACK)
        lastBlock = now
        hide()
        Toast.makeText(this, "Reels blocked. Go study.", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, BlockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun show(t: String) {
        if (pill == null) {
            pill = TextView(this).apply {
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(36, 14, 36, 14)
                background = GradientDrawable().apply { setColor(0xCC111111.toInt()); cornerRadius = 60f }
            }
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.TOP or Gravity.END; x = 24; y = 200 }
            wm.addView(pill, lp)
        }
        pill?.text = t
    }

    private fun hide() {
        pill?.let { runCatching { wm.removeView(it) } }
        pill = null
    }

    override fun onUnbind(intent: Intent?): Boolean { hide(); return super.onUnbind(intent) }
    override fun onInterrupt() {}
}
