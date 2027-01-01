package com.sortify.aurora.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SIZE_UNITS = arrayOf("KB", "MB", "GB", "TB")

fun Long.toReadableSize(): String {
    if (this < 0) return "-"
    if (this < 1024) return "$this B"
    var value = this / 1024.0
    var index = 0
    while (value >= 1024 && index < SIZE_UNITS.lastIndex) {
        value /= 1024
        index++
    }
    return DecimalFormat("#,##0.0").format(value) + " " + SIZE_UNITS[index]
}

fun Long?.toDateTime(): String {
    val millis = this
    if (millis == null || millis <= 0L) return AppStrings.get(com.sortify.aurora.R.string.never)
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))
}
