package com.app.mindfulwork.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatDuration(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "0m"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes.toString().padStart(2, '0')}m"
        hours > 0 -> "${hours}h 00m"
        else -> "${minutes}m"
    }
}

fun formatLimit(minutes: Int?): String {
    return if (minutes == null || minutes < 0) "None" else formatDuration(minutes)
}

fun formatPercentDelta(today: Int, yesterday: Int): Pair<String, Boolean> {
    if (yesterday <= 0) return if (today > 0) "+100% vs yesterday" to true else "0% vs yesterday" to false
    val delta = ((today - yesterday).toFloat() / yesterday.toFloat() * 100f).toInt()
    val sign = if (delta >= 0) "+" else ""
    return "${sign}${delta}% vs yesterday" to (delta >= 0)
}

fun formatHomeDate(date: LocalDate): String {
    return date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())).uppercase(Locale.getDefault())
}
