package com.darshan.reelguard

import android.content.Context
import java.time.LocalDate
import java.time.LocalTime

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("guard", Context.MODE_PRIVATE)
    private fun i(k: String, d: Int) = p.getInt(k, d)
    private fun put(k: String, v: Int) = p.edit().putInt(k, v).apply()

    var count: Int
        get() = i("count", 0)
        set(v) = put("count", v)
    var activeLimit: Int
        get() = i("active", 30)
        set(v) = put("active", v)
    var nextLimit: Int
        get() = i("next", 30)
        set(v) = put("next", v)
    var sleepStart: Int
        get() = i("ss", 23 * 60)
        set(v) = put("ss", v)
    var sleepEnd: Int
        get() = i("se", 7 * 60)
        set(v) = put("se", v)
    private var day: String
        get() = p.getString("day", "") ?: ""
        set(v) = p.edit().putString("day", v).apply()

    // New day: reset the count and adopt the limit saved yesterday.
    fun rollover() {
        val today = LocalDate.now().toString()
        if (day != today) {
            day = today
            count = 0
            activeLimit = nextLimit
        }
    }

    fun asleep(): Boolean {
        val n = LocalTime.now().let { it.hour * 60 + it.minute }
        return if (sleepStart <= sleepEnd) n in sleepStart until sleepEnd
        else n >= sleepStart || n < sleepEnd
    }

    fun limitHit() = count >= activeLimit
    fun blocked() = asleep() || limitHit()
}
