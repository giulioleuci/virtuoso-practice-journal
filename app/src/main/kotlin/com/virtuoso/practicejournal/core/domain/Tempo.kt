package com.virtuoso.practicejournal.core.domain

import kotlin.math.floor
import kotlin.math.max

/** A tempo needs both the number and what it counts. */
fun tempoOf(bpm: Int?, note: NoteVal?) = if (bpm != null && note != null) Tempo(bpm, note) else null
/** Beats of the tempo in sixteenths per minute: what makes tempos in different note values comparable. */
val Tempo.speed get() = bpm * noteVal.weight
fun Tempo.inUnits(unit: NoteVal): Double = speed.toDouble() / unit.weight
fun clampBpm(bpm: Int) = bpm.coerceIn(BPM_MIN, BPM_MAX)
infix fun Tempo.isFasterThan(other: Tempo) = speed > other.speed

/** The slowest of `items` (earliest on ties): a missing note value counts as a quarter, a missing tempo as never slowest. */
fun <T> slowest(items: List<T>, tempoOf: (T) -> Pair<Int?, NoteVal?>): T =
    items.minBy { item -> val (bpm, noteVal) = tempoOf(item); bpm?.let { Tempo(it, noteVal ?: NoteVal.quarter).speed } ?: Int.MAX_VALUE }
fun <E : Entry> slowest(items: List<E>): E = slowest(items) { it.bpm to it.noteVal }

/** How much of the target is still missing (0 = reached), against `goal` or else the target saved with the result. */
fun tempoShortfall(mark: SegmentMark, goal: Tempo? = null): Double? {
    val reached = mark.tempo?.speed ?: return null
    val expected = (goal ?: mark.target)?.speed ?: return null
    return if (expected > 0 && reached > 0) max(0.0, 1 - reached.toDouble() / expected) else null
}

/** Every section has a latest result, alone or in a group, holding its target tempo (the section's, else the item's, else the one
 *  planned then) at `minConfidence` or more. */
fun wholePieceReady(sections: List<Segment>, itemGoal: Tempo?, latest: List<SegmentMark>, minConfidence: Int) =
    sections.isNotEmpty() && sections.all { section -> latest.any { mark ->
        mark.isClean && mark.covers(section.id) && (mark.confidence ?: 0) >= minConfidence && tempoShortfall(mark, section.goal ?: itemGoal) == 0.0
    } }

/** A tempo of `bpm` in `unit` one step up or down; null when no note value can hold the result. A percent step is taken on `baseBpm` and stops at `ceiling`. */
fun stepTempo(bpm: Double, unit: NoteVal, step: TempoStep, up: Boolean, baseBpm: Double = bpm, ceiling: Tempo? = null): Tempo? {
    val sign = if (up) 1 else -1
    if (step.kind == StepKind.fixed) return represent(bpm * unit.weight + sign * step.value * step.noteVal!!.weight, unit, step)
    var next = Math.round(bpm + sign * (step.value / 100) * baseBpm).toDouble()
    if (up) next = max(next, floor(bpm) + 1) else if (next == bpm) next--
    if (ceiling != null && next >= ceiling.inUnits(unit)) return ceiling
    return if (next <= 0) null else represent(next * unit.weight, unit, step)
}
fun stepTempo(current: Tempo, step: TempoStep, up: Boolean) = stepTempo(current.bpm.toDouble(), current.noteVal, step, up)

private fun represent(speed: Double, preferred: NoteVal, step: TempoStep): Tempo? {
    if (!speed.isFinite() || speed <= 0) return null
    return (listOf(preferred) + listOfNotNull(step.noteVal.takeIf { step.kind == StepKind.fixed }) + NoteVal.entries).firstNotNullOfOrNull { unit ->
        val bpm = speed / unit.weight
        if (bpm == floor(bpm) && bpm >= BPM_MIN && bpm <= BPM_MAX) Tempo(bpm.toInt(), unit) else null
    }
}

private const val RESET_MS = 2000L
private const val KEEP = 9

/** Tap tempo: adds a tap at `now` (ms). The bpm is the mean of the last 8 intervals; a pause starts a new measurement. */
fun tap(taps: List<Long>, now: Long): Pair<List<Long>, Int?> {
    val next = if (taps.isEmpty() || now - taps.last() > RESET_MS) listOf(now) else (taps + now).takeLast(KEEP)
    if (next.size < 2) return next to null
    return next to clampBpm(Math.round(60000.0 / ((now - next[0]).toDouble() / (next.size - 1))).coerceIn(0, BPM_MAX.toLong()).toInt())
}
