package com.virtuoso.practicejournal.core.domain



// ---------- Results of a session ----------

/** Mark with the highest tempo, carrying its note value. */
fun topMark(marks: List<SegmentMark>): SegmentMark? = marks.filter { it.tempo != null }.maxByOrNull { it.tempo!!.speed }

/** Mean of one rating over the marks that have it. */
fun meanRating(marks: List<SegmentMark>, key: RatingKey): Double? = marks.mapNotNull { key.of(it)?.takeIf { v -> v != 0 } }.meanOrNull()
fun meanConfidence(marks: List<SegmentMark>) = meanRating(marks, RatingKey.confidence)
@JvmName("intMean") private fun List<Int>.meanOrNull() = if (isEmpty()) null else average()
internal fun List<Double>.meanOrNull() = if (isEmpty()) null else average()

/** Ratings a new session still needs on this mark: confidence, plus relaxation when the progression rule counts it; mood and focus are optional. */
fun missingRatings(mark: SegmentMark): List<RatingKey> = listOfNotNull(
    RatingKey.confidence.takeIf { mark.confidence == null }, RatingKey.relaxation.takeIf { mark.progression?.minRelaxation != null && mark.relaxation == null },
)

/** Mean reached/target tempo over the marks that have both (1 = target reached); `goal` overrides the target stored in a mark. */
fun tempoAttainment(marks: List<SegmentMark>, goal: (SegmentMark) -> Tempo? = { null }): Double? = marks.mapNotNull { m ->
    val target = goal(m) ?: m.target
    val reached = m.tempo
    if (reached == null || target == null || target.speed <= 0) null else reached.speed.toDouble() / target.speed
}.meanOrNull()

/** Where some material stands: mean tempo reached against its goals (1 = there) and mean ratings, each absent without results. */
data class Standing(val attained: Double?, val confidence: Double?, val relaxation: Double?, /** No part is left below its target. */ val everywhere: Boolean = false) {
    /** Nothing left to do: a mean at its target is not enough, nor is the tempo without full confidence. */
    val complete get() = everywhere && confidence == 5.0
    /** Faster than the target, whatever the confidence. */
    val beyond get() = attained != null && attained > 1
}
/** The standing of the newest results of each part, as `latest` finds them, against the section's goal tempo, else `goal`, else the target saved with the result. `missing`: whether these tempos leave a part out. */
fun standingOf(segments: List<Segment>, goal: Tempo?, missing: (List<SegmentMark>) -> Boolean, latest: ((SegmentMark) -> Boolean) -> List<SegmentMark>): Standing {
    val tempos = latest { it.bpm != null && it.isClean }
    // A group holds the tempo of each of its sections; one without a target has nothing to reach.
    fun reached(m: SegmentMark) = m.tempo != null && segments.filter { m.covers(it.id) }.map { it.goal ?: goal }.ifEmpty { listOf(goal) }.all { (tempoShortfall(m, it) ?: 0.0) == 0.0 }
    return Standing(
        tempoAttainment(tempos) { m -> segments.find { it.id == m.segmentId }?.goal ?: goal },
        meanConfidence(latest { it.confidence != null }), meanRating(latest { it.relaxation != null }, RatingKey.relaxation),
        tempos.isNotEmpty() && !missing(tempos) && tempos.all(::reached),
    )
}
/** Of several materials together: each weighs the same, and what one lacks is left out; complete only when all of them are. */
fun meanStanding(all: List<Standing>) = Standing(all.mapNotNull { it.attained }.meanOrNull(), all.mapNotNull { it.confidence }.meanOrNull(), all.mapNotNull { it.relaxation }.meanOrNull(), all.isNotEmpty() && all.all { it.complete })

data class SummaryRow(
    val key: String, val label: String, val tempo: Tempo, val previous: Tempo?,
    /** Share of the target tempo reached, rounded; absent without a target. */
    val targetPct: Int?,
    /** Faster than every earlier tempo of this section (and there was at least one). */
    val record: Boolean,
    val confidence: Int?,
) {
    val reachedTarget get() = (targetPct ?: 0) >= 100
    val standing get() = Standing(targetPct?.div(100.0), confidence?.toDouble(), null, reachedTarget)
}

/** One row per logged section that has a tempo, compared with its previous result and its history; tempos compare by normalized speed. */
fun sessionSummary(marks: List<SegmentMark>, previous: List<SegmentMark>, history: List<Session>, label: (SegmentMark) -> String): List<SummaryRow> = marks.mapNotNull { m ->
    val tempo = m.tempo ?: return@mapNotNull null
    val before = lastMarkFor(previous, m)
    val earlier = history.flatMap { it.marks }.filter { it.key == m.key }.mapNotNull { it.tempo?.speed }
    SummaryRow(m.key, label(m), tempo, before?.tempo, m.target?.let { Math.round(tempo.speed.toDouble() / it.speed * 100).toInt() },
        earlier.isNotEmpty() && tempo.speed > earlier.max(), m.confidence)
}

/** What a session is about: the task it was opened from (`taskId` set) or a free choice of subject and content. */
data class SessionTarget(
    val taskId: Int? = null, val subjectId: Int, val linkType: TaskLinkType? = null, val itemId: Int? = null, val collectionId: Int? = null, val title: String,
    val plan: List<SegmentEntry> = emptyList(),
) { val scope get() = linkType ?: if (collectionId != null) TaskLinkType.collection else if (itemId != null) TaskLinkType.item else TaskLinkType.free }
val Task.target get() = SessionTarget(id, subjectId, linkType, itemId, collectionId, title, plan)
