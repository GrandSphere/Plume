package com.grandsphere.plume.stats

import java.time.DateTimeException
import java.time.LocalDate

sealed class FieldParse<out T> {
    data object Empty : FieldParse<Nothing>()
    data object Incomplete : FieldParse<Nothing>()
    data class Ok<T>(val value: T) : FieldParse<T>()
    data object Invalid : FieldParse<Nothing>()
}

data class DayMonth(val day: Int, val month: Int)

private val dateSeparators = charArrayOf('/', '-', '.', ' ')

/** Day and month. `2601` is 26 January. A separator may be `/`, `-`, `.`, or a space. */
fun parseDayMonth(raw: String): FieldParse<DayMonth> {
    val text = raw.trim()
    if (text.isEmpty()) return FieldParse.Empty
    if (text.any { it in dateSeparators }) {
        val parts = text.split(*dateSeparators).filter { it.isNotEmpty() }
        if (parts.size == 1) return FieldParse.Incomplete
        if (parts.size != 2) return FieldParse.Invalid
        if (parts.any { part -> part.any { !it.isDigit() } }) return FieldParse.Invalid
        val day = parts[0].toIntOrNull() ?: return FieldParse.Invalid
        val month = parts[1].toIntOrNull() ?: return FieldParse.Invalid
        return dayMonth(day, month)
    }
    if (text.any { !it.isDigit() }) return FieldParse.Invalid
    return when (text.length) {
        1, 2, 3 -> FieldParse.Incomplete
        4 -> dayMonth(text.substring(0, 2).toInt(), text.substring(2).toInt())
        else -> FieldParse.Invalid
    }
}

private fun dayMonth(day: Int, month: Int): FieldParse<DayMonth> {
    if (day !in 1..31 || month !in 1..12) return FieldParse.Invalid
    return FieldParse.Ok(DayMonth(day, month))
}

/** One or two digits mean 20xx. Three digits are still being typed. Four digits must be 1900–2100. */
fun parseYear(raw: String): FieldParse<Int> {
    val text = raw.trim()
    if (text.isEmpty()) return FieldParse.Empty
    if (text.any { !it.isDigit() } || text.length > 4) return FieldParse.Invalid
    if (text.length == 3) return FieldParse.Incomplete
    val n = text.toIntOrNull() ?: return FieldParse.Invalid
    val year = if (text.length <= 2) 2000 + n else n
    if (year !in 1900..2100) return FieldParse.Invalid
    return FieldParse.Ok(year)
}

fun isRealDate(year: Int, month: Int, day: Int): Boolean = try {
    LocalDate.of(year, month, day)
    true
} catch (_: DateTimeException) {
    false
}

/** 24-hour time. `1430` is 14:30. `930` is 09:30. Separators are `:`, `/`, and `-`. */
fun parseTime(raw: String): FieldParse<Int> {
    val text = raw.trim()
    if (text.isEmpty()) return FieldParse.Empty
    if (text.any { it == ':' || it == '/' || it == '-' }) {
        val parts = text.split(':', '/', '-').filter { it.isNotEmpty() }
        if (parts.size == 1) return FieldParse.Incomplete
        if (parts.size != 2) return FieldParse.Invalid
        if (parts.any { part -> part.any { !it.isDigit() } }) return FieldParse.Invalid
        val hour = parts[0].toIntOrNull() ?: return FieldParse.Invalid
        val minute = parts[1].toIntOrNull() ?: return FieldParse.Invalid
        return clock(hour, minute)
    }
    if (text.any { !it.isDigit() }) return FieldParse.Invalid
    return when (text.length) {
        1, 2 -> FieldParse.Incomplete
        3 -> clock(text.substring(0, 1).toInt(), text.substring(1).toInt())
        4 -> clock(text.substring(0, 2).toInt(), text.substring(2).toInt())
        else -> FieldParse.Invalid
    }
}

private fun clock(hour: Int, minute: Int): FieldParse<Int> {
    if (hour !in 0..23 || minute !in 0..59) return FieldParse.Invalid
    return FieldParse.Ok(hour * 60 + minute)
}

/** Blank is empty. `.` and `,` are both decimal separators. */
fun parseDecimal(raw: String): FieldParse<Double> {
    val text = raw.trim().replace(',', '.')
    if (text.isEmpty()) return FieldParse.Empty
    if (text == "." || text.endsWith(".") || text.count { it == '.' } > 1) return FieldParse.Incomplete
    if (text.any { it != '.' && !it.isDigit() }) return FieldParse.Invalid
    val value = text.toDoubleOrNull() ?: return FieldParse.Invalid
    if (value < 0) return FieldParse.Invalid
    return FieldParse.Ok(value)
}

fun parseWhole(raw: String): FieldParse<Int> {
    val text = raw.trim()
    if (text.isEmpty()) return FieldParse.Empty
    if (text.any { !it.isDigit() } || text.length > 3) return FieldParse.Invalid
    return FieldParse.Ok(text.toInt())
}
