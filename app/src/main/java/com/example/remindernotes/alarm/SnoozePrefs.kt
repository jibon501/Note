package com.example.remindernotes.alarm

import android.content.Context

/** স্নুজের মিনিট (নোটিফিকেশন, অ্যালার্ম স্ক্রিন ও নোট কার্ড একই মান ব্যবহার করে) */
object SnoozePrefs {
    const val FILE = "snooze"
    const val STEP = 5
    private const val MIN = 5
    private const val MAX = 120
    private const val DEFAULT = 10
    private const val KEY = "minutes"

    fun get(ctx: Context): Int =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY, DEFAULT)

    fun change(ctx: Context, delta: Int): Int {
        val v = (get(ctx) + delta).coerceIn(MIN, MAX)
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY, v).apply()
        return v
    }
}
