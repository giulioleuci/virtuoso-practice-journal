package com.virtuoso.practicejournal.feature.maestro.domain

import kotlinx.serialization.Serializable

// What the requests cost: as OpenRouter says of each, or worked out from the tokens and the prices of `resources/models`.

/** What a provider says a request took; `usd` when it also says what it cost. */
class Used(val input: Int = 0, val output: Int = 0, val usd: Double? = null)

/** Dollars of one `month` (`yyyy-mm`). A clock set back does not empty it. */
@Serializable data class Spend(val month: String = "", val usd: Double = 0.0) {
    fun on(today: String) = today.take(7).let { if (it > month) Spend(it) else this }
}
/** The most the musician wants to spend in a month, in dollars. */
val CAPS = 1..1000
const val CAP = 2
/** From this share of it on, the musician is warned and asked. */
const val WARN = 0.8

/** Rough: three characters and a half a token, a page of a score some 2500. */
val Ask.tokens get() = (system.length + guide.length + user.length + "$schema".length + turns.sumOf { t -> "${t.said}".length + t.found.sumOf { it.second.length } }) * 2 / 7 + images.size * 2500

/** Tokens in and out of a request of a job, as measured on the models of the ranking: to say beforehand what one costs. */
fun typical(job: Job) = when (job) { Job.main, Job.spare -> 5000 to 2000; Job.score -> 14000 to 6000; Job.quick, Job.quickSpare -> 3000 to 0 }
