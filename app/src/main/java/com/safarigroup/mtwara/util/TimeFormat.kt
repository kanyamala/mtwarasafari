package com.safarigroup.mtwara.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeFormat {
    private val time = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val day = SimpleDateFormat("EEE, d MMM", Locale.getDefault())

    fun time(millis: Long): String = time.format(Date(millis))

    fun dayLabel(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return when {
            sameDay(cal, today) -> "Today"
            sameDay(cal, yesterday) -> "Yesterday"
            else -> day.format(Date(millis))
        }
    }

    fun listLabel(millis: Long): String {
        if (millis == 0L) return ""
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return if (sameDay(cal, Calendar.getInstance())) time(millis) else dayLabel(millis)
    }

    fun duration(ms: Long): String {
        val total = (ms / 1000).toInt()
        return "%d:%02d".format(total / 60, total % 60)
    }

    fun sameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    fun sameDay(a: Long, b: Long) =
        sameDay(Calendar.getInstance().apply { timeInMillis = a }, Calendar.getInstance().apply { timeInMillis = b })
}
