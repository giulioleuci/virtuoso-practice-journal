package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.shiftDay
import kotlinx.serialization.Serializable

/** What can be prepared without a tap. */
enum class Automation { today, homework }
const val MOST_A_DAY = 50
/** Seconds an answer is waited for: as chosen, and never less than [PAGES_WAIT] for the pages of a score. */
val WAITS = 30..600
const val PAGES_WAIT = 300
fun patience(seconds: Int, pages: Boolean) = if (pages) maxOf(seconds, PAGES_WAIT) else seconds
private const val MINUTE = 60_000L
/** A day of 25 hours, when the clocks change. */
private const val LONGEST = 25 * 60 * MINUTE

/** Requests a day, how many of them the automations may make, and the seconds each is waited for. */
@Serializable data class Limits(val all: Int = 10, val automatic: Int = 4, val wait: Int = 120) {
    fun all(n: Int) = copy(all = n.coerceIn(1, MOST_A_DAY), automatic = minOf(automatic, n.coerceIn(1, MOST_A_DAY)))
    fun automatic(n: Int) = copy(automatic = n.coerceIn(0, all))
    fun wait(seconds: Int) = copy(wait = seconds.coerceIn(WAITS))
}

/** Quick decisions a day: as many as OpenRouter gives to its free models. They cost next to nothing and do not count among the requests. */
const val MOST_QUICK = 50

/** The requests made on `day`, one by one, the `quick` decisions apart, and until when the provider asked to wait. `refusals`: how many times in a row it did without saying for how long. */
@Serializable data class Usage(val day: String = "", val all: Int = 0, val automatic: Int = 0, val pausedUntil: Long = 0, val refusals: Int = 0, val quick: Int = 0) {
    /** A new count on a later day: a clock set back by a day gives no more requests, one that had run far ahead does not stop them for years. */
    fun on(today: String) = if (today > day || day > shiftDay(today, 1)) copy(day = today, all = 0, automatic = 0, quick = 0) else this
    fun left(limits: Limits, byItself: Boolean) = minOf(limits.all - all, if (byItself) limits.automatic - automatic else Int.MAX_VALUE).coerceAtLeast(0)
    /** No pause is longer than a day: a later one comes from a clock that was wrong. */
    fun paused(now: Long) = pausedUntil - now in 1..LONGEST
    /** One more, written before it is sent; `by` -1 takes back one that never left the phone. */
    fun counted(byItself: Boolean, by: Int = 1) = copy(all = maxOf(all + by, 0), automatic = maxOf(automatic + if (byItself) by else 0, 0))
    /** After a refusal for quota: until `retryAt`, for a minute and then an hour when no time was given, not at all when time does not help. */
    fun refused(retryAt: Long?, now: Long) = when (retryAt) {
        null -> copy(pausedUntil = 0, refusals = 0)
        SOON -> copy(pausedUntil = now + if (refusals == 0) MINUTE else 60 * MINUTE, refusals = refusals + 1)
        else -> copy(pausedUntil = retryAt, refusals = 0)
    }
    fun answered() = copy(pausedUntil = 0, refusals = 0)
}
