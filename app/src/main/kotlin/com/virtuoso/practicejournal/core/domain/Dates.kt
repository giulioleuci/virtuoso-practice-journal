package com.virtuoso.practicejournal.core.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** The time and the day it falls on. It is given to whoever needs it, so that a test can choose it; rules take the day they are about. */
class Clock(private val read: () -> Long = System::currentTimeMillis) {
    fun now(): Long = read()
    fun today(): String = dayOf(now())
}

/** Days are local `YYYY-MM-DD` keys: a session logged at 23:30 belongs to that local day, not the UTC day. */
fun dayOf(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
fun day(key: String): LocalDate = LocalDate.parse(key)
fun shiftDay(key: String, n: Int): String = day(key).plusDays(n.toLong()).toString()
fun daysBetween(from: String, to: String): Int = ChronoUnit.DAYS.between(day(from), day(to)).toInt()
/** 0 = Sunday … 6 = Saturday, as stored in schedules. */
fun weekday(key: String): Int = day(key).dayOfWeek.value % 7

/** First day of the month `n` months after the one holding `key`. */
fun monthStart(key: String, n: Int = 0): String = day(key).withDayOfMonth(1).plusMonths(n.toLong()).toString()

/** Cells of the month holding `key`, in whole weeks; null outside the month. */
fun monthGrid(key: String, weekStartsOn: Int = 1): List<String?> {
    val first = day(monthStart(key))
    val cells = List<String?>((first.dayOfWeek.value - weekStartsOn + 7) % 7) { null } + List(first.lengthOfMonth()) { first.plusDays(it.toLong()).toString() }
    return cells + List((7 - cells.size % 7) % 7) { null }
}

/** `day`: 0 = Sunday to 6 = Saturday, as the journal counts them. */
fun dayOfWeek(day: Int): DayOfWeek = DayOfWeek.SUNDAY + day.toLong()

/** The day the week holding `key` starts on. `weekStartsOn` is 0 = Sunday, 1 = Monday. */
fun weekKey(key: String, weekStartsOn: Int = 1): String =
    day(key).with(TemporalAdjusters.previousOrSame(dayOfWeek(weekStartsOn))).toString()

val Profile?.weekStart get() = this?.weekStartsOn ?: this?.lang?.weekStartsOn ?: 1

/** Easter of the western churches (Meeus, Jones and Butcher). */
fun easter(year: Int): LocalDate {
    val a = year % 19; val b = year / 100; val c = year % 100
    val h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30; val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7
    val n = h + l - 7 * ((a + 11 * h + 22 * l) / 451) + 114
    return LocalDate.of(year, n / 31, n % 31 + 1)
}
fun holidayOn(key: String): Holiday? = when (key.drop(5)) {
    "12-24" -> Holiday.christmasEve; "12-25" -> Holiday.christmas; "12-26" -> Holiday.stStephen; "12-31" -> Holiday.newYearsEve; "01-01" -> Holiday.newYearsDay; "08-15" -> Holiday.assumption
    else -> day(key).let { d -> easter(d.year).let { if (d == it) Holiday.easter else if (d == it.plusDays(1)) Holiday.easterMonday else null } }
}

/** End of the current school year (June 30). School year runs Sep 1 – Aug 31. */
fun schoolYearEnd(from: String): String = day(from).let { "${if (it.monthValue >= 9) it.year + 1 else it.year}-06-30" }

/** Ways of writing a day; the pattern of each is the language's own, so that a style reads the same wherever it appears. */
enum class DateStyle { short, medium, long, weekdayShort, weekdayMedium, weekdayLong, dayMonth, monthYear }

fun formatDate(key: String, lang: Lang, style: DateStyle = DateStyle.short): String =
    day(key).format(DateTimeFormatter.ofPattern(lang.dates[style] ?: Lang.default.dates.getValue(style), Locale.forLanguageTag(lang.locale)))

/** "today", "in 2 days" within 3 days of today, the short date otherwise. */
fun nearDate(key: String, lang: Lang, today: String): String = daysBetween(today, key).let { if (it in -3..3) relativeDay(it, lang) else formatDate(key, lang) }

/** Short by default: "Mon". Where the language has no short form (Portugal: "segunda") it is cut to three letters, as calendars there do. */
fun weekdayName(day: Int, lang: Lang, full: Boolean = false): String =
    dayOfWeek(day).getDisplayName(if (full) java.time.format.TextStyle.FULL else java.time.format.TextStyle.SHORT, Locale.forLanguageTag(lang.locale)).let { if (full || it.length <= 4) it else it.take(3) }

fun relativeDay(days: Int, lang: Lang): String = lang.near.ifEmpty { Lang.default.near }[days] ?: (if (days > 0) lang.ahead ?: Lang.default.ahead!! else lang.ago ?: Lang.default.ago!!).replace("{{days}}", "${kotlin.math.abs(days)}")

val WEEK = listOf(1, 2, 3, 4, 5, 6, 0)
val WORKDAYS = listOf(1, 2, 3, 4, 5)
