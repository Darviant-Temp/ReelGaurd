package com.darshan.reelguard

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class BlockActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val msg = if (Store(this).asleep()) "Sleep time.\nFeeds are blocked until morning."
        else "Limit reached.\nReels are blocked until tomorrow."
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(0xFFFAFAF7.toInt())
        }
        col.addView(TextView(this).apply {
            setText(msg); textSize = 26f; gravity = Gravity.CENTER; setTextColor(0xFF111111.toInt())
        })
        col.addView(Button(this).apply {
            setText("Back to study"); isAllCaps = false
            setOnClickListener { finish() }
        })
        setContentView(col)
    }
}
