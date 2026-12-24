package com.virtuoso.practicejournal.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** The clock of the whole app; tests stop it. */
var clock: () -> Long = System::currentTimeMillis
fun now(): Long = clock()

/** Days are local `YYYY-MM-DD` keys: a session logged at 23:30 belongs to that local day, not the UTC day. */
fun dayOf(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
fun today(): String = dayOf(now())
fun day(key: String): LocalDate = LocalDate.parse(key)
fun shiftDay(key: String, n: Int): String = day(key).plusDays(n.toLong()).toString()
fun daysBetween(from: String, to: String): Int = ChronoUnit.DAYS.between(day(from), day(to)).toInt()
/** 0 = Sunday … 6 = Saturday, as stored in schedules. */
fun weekday(key: String): Int = day(key).dayOfWeek.value % 7

/** First day of the month `n` months after the one holding `key`. */
fun monthStart(key: String, n: Int = 0): String = day(key).withDayOfMonth(1).plusMonths(n.toLong()).toString()

/** Monday-first cells of the month holding `key`, in whole weeks; null outside the month. */
fun monthGrid(key: String): List<String?> {
    val first = day(monthStart(key))
    val cells = List<String?>(first.dayOfWeek.value - 1) { null } + List(first.lengthOfMonth()) { first.plusDays(it.toLong()).toString() }
    return cells + List((7 - cells.size % 7) % 7) { null }
}

/** The day the week holding `key` starts on. `weekStartsOn` is 0 = Sunday, 1 = Monday. */
fun weekKey(key: String, weekStartsOn: Int = 1): String =
    day(key).with(TemporalAdjusters.previousOrSame(DayOfWeek.of(if (weekStartsOn == 0) 7 else weekStartsOn))).toString()

/** First day of the week a language expects. */
val Lang.weekStartsOn get() = if (this == Lang.en) 0 else 1
val Profile?.weekStart get() = this?.weekStartsOn ?: this?.lang?.weekStartsOn ?: 1

/** End of the current school year (June 30). School year runs Sep 1 – Aug 31. */
fun schoolYearEnd(from: String = today()): String = day(from).let { "${if (it.monthValue >= 9) it.year + 1 else it.year}-06-30" }

/** Date styles, one pattern per language (en, it, es, de), so that a style reads the same wherever it appears. */
enum class DateStyle(vararg val patterns: String) {
    short("MM/dd/yyyy", "dd/MM/yyyy", "dd/MM/yyyy", "dd.MM.yyyy"),
    medium("MMM d, yyyy", "d MMM yyyy", "d MMM yyyy", "d. MMM yyyy"),
    long("EEEE, MMMM d, yyyy", "EEEE d MMMM yyyy", "EEEE, d 'de' MMMM 'de' yyyy", "EEEE, d. MMMM yyyy"),
    weekdayShort("EEE, MMM d", "EEE d MMM", "EEE, d MMM", "EEE, d. MMM"),
    weekdayMedium("EEE, MMM d, yyyy", "EEE d MMM yyyy", "EEE, d MMM yyyy", "EEE, d. MMM yyyy"),
    weekdayLong("EEEE, MMMM d", "EEEE d MMMM", "EEEE, d 'de' MMMM", "EEEE, d. MMMM"),
    dayMonth("MMM dd", "dd MMM", "dd MMM", "dd. MMM"),
    monthYear("MMMM yyyy", "MMMM yyyy", "MMMM 'de' yyyy", "MMMM yyyy"),
}

fun formatDate(key: String, lang: Lang, style: DateStyle = DateStyle.short): String =
    day(key).format(DateTimeFormatter.ofPattern(style.patterns[lang.ordinal], Locale.forLanguageTag(lang.locale)))

/** "today", "in 2 days" within 3 days of today, the short date otherwise. */
fun nearDate(key: String, lang: Lang): String = daysBetween(today(), key).let { if (it in -3..3) relativeDay(it, lang) else formatDate(key, lang) }

fun weekdayName(day: Int, lang: Lang, full: Boolean = false): String =
    DayOfWeek.of(if (day == 0) 7 else day).getDisplayName(if (full) java.time.format.TextStyle.FULL else java.time.format.TextStyle.SHORT, Locale.forLanguageTag(lang.locale))

private val NEAR = mapOf(
    Lang.en to mapOf(-1 to "yesterday", 0 to "today", 1 to "tomorrow"),
    Lang.it to mapOf(-2 to "l’altro ieri", -1 to "ieri", 0 to "oggi", 1 to "domani", 2 to "dopodomani"),
    Lang.es to mapOf(-2 to "anteayer", -1 to "ayer", 0 to "hoy", 1 to "mañana", 2 to "pasado mañana"),
    Lang.de to mapOf(-2 to "vorgestern", -1 to "gestern", 0 to "heute", 1 to "morgen", 2 to "übermorgen"),
)
fun relativeDay(days: Int, lang: Lang): String = NEAR.getValue(lang)[days] ?: when (lang) {
    Lang.en -> if (days > 0) "in $days days" else "${-days} days ago"
    Lang.it -> if (days > 0) "tra $days giorni" else "${-days} giorni fa"
    Lang.es -> if (days > 0) "dentro de $days días" else "hace ${-days} días"
    Lang.de -> if (days > 0) "in $days Tagen" else "vor ${-days} Tagen"
}
