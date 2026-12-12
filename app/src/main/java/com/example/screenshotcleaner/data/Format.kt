package com.example.screenshotcleaner.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ru: Locale = Locale.forLanguageTag("ru")
private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", ru)
private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", ru)

fun plural(n: Int, one: String, few: String, many: String): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1 && mod100 != 11 -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
}

fun screenshotsWord(n: Int) = plural(n, "скриншот", "скриншота", "скриншотов")

fun formatDate(millis: Long): String =
    dateFormatter.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun formatShortDate(millis: Long): String =
    shortDateFormatter.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun formatTime(hour: Int, minute: Int) = "%02d:%02d".format(hour, minute)

fun retentionLabel(s: Settings): String = when (s.mode) {
    RetentionMode.DAYS -> "Старше ${s.days} ${plural(s.days, "дня", "дней", "дней")}"
    RetentionMode.DATE -> if (s.cutoffDate > 0) "До ${formatDate(s.cutoffDate)}" else "Дата не выбрана"
}

fun formatSize(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f ГБ".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.1f МБ".format(bytes / (1L shl 20).toDouble())
    else -> "${bytes / 1024} КБ"
}
