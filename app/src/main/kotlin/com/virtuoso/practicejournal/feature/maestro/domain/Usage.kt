package com.virtuoso.practicejournal.feature.maestro.domain

import kotlinx.serialization.Serializable

/** What can be prepared without a tap. */
enum class Automation { today, homework }
const val MOST_A_DAY = 50
private const val MINUTE = 60_000L

/** Requests a day, and how many of them the automations may make. */
@Serializable data class Limits(val all: Int = 10, val automatic: Int = 4) {
    fun all(n: Int) = Limits(n.coerceIn(1, MOST_A_DAY), minOf(automatic, n.coerceIn(1, MOST_A_DAY)))
    fun automatic(n: Int) = copy(automatic = n.coerceIn(0, all))
}

/** The requests made on `day`, one by one, and until when the provider asked to wait. `refusals`: how many times in a row it did without saying for how long. */
@Serializable data class Usage(val day: String = "", val all: Int = 0, val automatic: Int = 0, val pausedUntil: Long = 0, val refusals: Int = 0) {
    /** A new count on a later day only: a clock set back gives no more requests. */
    fun on(today: String) = if (today > day) copy(day = today, all = 0, automatic = 0) else this
    fun left(limits: Limits, byItself: Boolean) = minOf(limits.all - all, if (byItself) limits.automatic - automatic else Int.MAX_VALUE).coerceAtLeast(0)
    fun paused(now: Long) = pausedUntil > now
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
