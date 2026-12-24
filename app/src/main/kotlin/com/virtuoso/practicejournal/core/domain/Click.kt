package com.virtuoso.practicejournal.core.domain

import kotlin.random.Random

/** Position on the support ladder; the off-beat click is not on it and counts as full support. */
val ClickLevel?.rank get() = if (this == null || this == ClickLevel.offbeat) 0 else ordinal

/** Does the metronome sound on this beat? `beat` is 0-based from the start. */
fun audible(beat: Int, beatsPerBar: Int, level: ClickLevel?): Boolean {
    val pos = beat % beatsPerBar
    return when (level) {
        ClickLevel.oneThree -> pos == 0 || (beatsPerBar == 4 && pos == 2)
        ClickLevel.first -> pos == 0
        ClickLevel.bar2 -> beat % (beatsPerBar * 2) == 0
        ClickLevel.bar4 -> beat % (beatsPerBar * 4) == 0
        ClickLevel.none, ClickLevel.offbeat -> false
        else -> true
    }
}

/** One step along the ladder towards less click; null = no step. */
fun lessClick(level: ClickLevel?): ClickLevel? = when (level ?: ClickLevel.all) {
    ClickLevel.all, ClickLevel.oneThree -> ClickLevel.first
    ClickLevel.first -> ClickLevel.bar2
    ClickLevel.bar2 -> ClickLevel.bar4
    ClickLevel.bar4 -> ClickLevel.none
    else -> null
}

/** One step back towards more click; null = no step. */
fun moreClick(level: ClickLevel?, beatsPerBar: Int?): ClickLevel? = when (level) {
    ClickLevel.none -> ClickLevel.bar4
    ClickLevel.bar4 -> ClickLevel.bar2
    ClickLevel.bar2 -> ClickLevel.first
    ClickLevel.first -> if (beatsPerBar == 4) ClickLevel.oneThree else ClickLevel.all
    ClickLevel.oneThree -> ClickLevel.all
    else -> null
}

/** An irregular meter fixes the bar to its groups; otherwise the chosen beats per bar apply. */
fun barBeats(meter: Meter?, beatsPerBar: Int) = if (meter?.irregular == true) meter.groups.size else beatsPerBar

/** Subdivisions of beat `beat` (0-based). */
fun beatSubdivisions(meter: Meter?, beat: Int): Int = (meter ?: Meter.simple).groups.let { it[beat.mod(it.size)] }

/** Seconds of beat `beat`. BPM counts beats; in irregular bars it counts the two-subdivision beat, so a group of three lasts one and a half. */
fun beatSeconds(meter: Meter?, beat: Int, bpm: Int): Double = beatSubdivisions(meter, beat) * 60.0 / bpm / (if (meter?.irregular == true) 2 else (meter ?: Meter.simple).groups[0])

/** Loudness of beat `beat`; accents that do not match the bar fall back to a strong downbeat over weak beats. */
fun accentAt(beat: Int, beatsPerBar: Int, accents: List<BeatAccent>?): BeatAccent =
    if (accents?.size == beatsPerBar) accents[beat % beatsPerBar] else if (beat % beatsPerBar == 0) BeatAccent.strong else BeatAccent.weak

val BeatAccent.next get() = BeatAccent.entries[(ordinal + 1) % BeatAccent.entries.size]

/** Beats of a count-in: whole bars, or four beats when the bar has a single beat. */
fun countInBeats(bars: Int, beatsPerBar: Int) = if (bars <= 0) 0 else if (beatsPerBar == 1) 4 else bars * beatsPerBar

private val DropoutStrength.preset get() = when (this) { DropoutStrength.light -> Triple(0.2, 1, 3); DropoutStrength.medium -> Triple(0.35, 2, 2); DropoutStrength.strong -> Triple(0.5, 3, 1) }

/** Whether each bar is silent; call once per bar, in order. Random mode never mutes bar 0, caps a run of silent bars and plays a minimum gap between runs. */
fun dropoutDecider(dropout: Dropout?, rand: () -> Double = Random::nextDouble): (Int) -> Boolean = when (dropout) {
    null -> { _ -> false }
    is Dropout.Bars -> { bar -> bar % (dropout.on + dropout.off) >= dropout.on }
    is Dropout.Random -> {
        val (probability, maxRun, minGap) = dropout.strength.preset
        var run = 0
        var gap = Int.MAX_VALUE // no gap is required before the first run
        { bar ->
            val muted = bar > 0 && run < maxRun && (run > 0 || gap >= minGap) && rand() < probability
            if (muted) { run++; gap = 0 } else { gap = if (run > 0) 1 else if (gap == Int.MAX_VALUE) gap else gap + 1; run = 0 }
            muted
        }
    }
}

data class TunerReading(val noteIndex: Int, val octave: Int, val cents: Double, val frequency: Double)

/** Hertz of the A4 every tuner starts from, the ones it can be moved to, and those with a place in history (named by `tuner.pitch.<hertz>`). */
const val CONCERT_A = 440
val PITCH_RANGE = 380..480
val HISTORIC_PITCHES = listOf(392, 415, 430, 432, 435, CONCERT_A, 442, 452, 466)
/** The names of the twelve notes from C, with sharps. */
val CHROMATIC = Pitch.entries.filter { 'b' !in it.key }

/** Equal temperament on the A4 given; no instrument-specific tuning. */
fun nearestNote(frequency: Double, a4: Int = CONCERT_A): TunerReading? {
    if (!frequency.isFinite() || frequency <= 0) return null
    val position = 69 + 12 * kotlin.math.log2(frequency / a4)
    val midi = Math.round(position).toInt()
    return TunerReading(midi.mod(12), midi.floorDiv(12) - 1, (position - midi) * 100, frequency)
}

/** Timed practice: a block or a break of section `index` in `round`, or null once everything is over. */
data class BlockPhase(val isBreak: Boolean, val index: Int, val round: Int)

/** After a block comes a break (when there is one) and then the next section's block, round after round; nothing follows the very last block. */
fun nextPhase(phase: BlockPhase, count: Int, rounds: Int, breakMinutes: Int): BlockPhase? {
    val advance = if (phase.index + 1 < count) BlockPhase(false, phase.index + 1, phase.round) else BlockPhase(false, 0, phase.round + 1)
    return if (phase.isBreak) advance else if (phase.index == count - 1 && phase.round == rounds - 1) null
    else if (breakMinutes > 0) phase.copy(isBreak = true) else advance
}

/** What the metronome plays now; a change is picked up on the next beat. */
data class ClickSettings(
    val bpm: Int, val beatsPerBar: Int, val muted: Boolean = false, val click: ClickLevel = ClickLevel.all, val meter: Meter = Meter.simple, val subdivisionClicks: Boolean = false,
    val accents: List<BeatAccent>? = null, val dropout: Dropout? = null, val polyBeats: Int? = null, val countIn: Int = 0,
)
/** The first three follow [BeatAccent]. */
enum class ClickSound { strong, medium, weak, subdivision, poly, count, cue }
interface ClickOutput {
    fun play(at: Double, sound: ClickSound)
    /** From `at` the display shows a count-in number, or (`count` 0) beat `pulse`, 1-based. */
    fun show(at: Double, count: Int, pulse: Int)
}
/** The beats of one run of the metronome, laid out on the clock of the sound itself (seconds), so that nothing can make them drift. */
class ClickTrack(first: ClickSettings, start: Double, private val rand: () -> Double = Random::nextDouble) {
    private val begin = barBeats(first.meter, first.beatsPerBar).let { -countInBeats(first.countIn, it) }
    private val countBar = barBeats(first.meter, first.beatsPerBar).let { if (it == 1) 4 else it }
    private var beat = begin
    private var next = start
    private var last = start - 60.0 / first.bpm
    private var bpm = first.bpm
    private var meter = first.meter
    private var dropout = first.dropout
    private var silent = dropoutDecider(dropout, rand)
    private var barSilent = false

    /** Hands `out` every beat that starts before `horizon`. */
    fun advance(now: Double, horizon: Double, s: ClickSettings, out: ClickOutput) {
        if (s.dropout != dropout) { dropout = s.dropout; silent = dropoutDecider(dropout, rand) }
        val bar = barBeats(s.meter, s.beatsPerBar)
        // The beat in flight keeps the length it was laid out with; a new meter starts on its next downbeat.
        if (s.meter != meter) { beat = -(-beat).floorDiv(bar) * bar; meter = s.meter } else if (s.bpm != bpm) next = maxOf(last + beatSeconds(meter, beat - 1, s.bpm), now)
        bpm = s.bpm
        while (next < horizon) {
            val length = beatSeconds(meter, beat, bpm)
            if (beat < 0) {
                if (!s.muted) out.play(next, ClickSound.count)
                out.show(next, (beat - begin) % countBar + 1, 0)
            } else {
                if (beat % bar == 0) barSilent = silent(beat / bar)
                if (!s.muted && !barSilent) sound(s, bar, length, out)
                out.show(next, 0, beat + 1)
            }
            last = next; next += length; beat++
        }
    }
    private fun sound(s: ClickSettings, bar: Int, length: Double, out: ClickOutput) {
        val accent = accentAt(beat, bar, s.accents)
        if (accent != BeatAccent.mute) {
            val sounds = audible(beat, bar, s.click); val parts = beatSubdivisions(meter, beat); val offbeat = s.click == ClickLevel.offbeat
            if (sounds) out.play(next, ClickSound.entries[accent.ordinal])
            if (offbeat || sounds && s.subdivisionClicks) for (k in 1 until parts) out.play(next + k * length / parts, if (offbeat) ClickSound.weak else ClickSound.subdivision)
        }
        if (meter == Meter.quarterTriplet && beat % 2 == 0) for (k in 0..2) out.play(next + k * 2 * length / 3, ClickSound.poly)
        if (s.polyBeats != null && beat % s.polyBeats == 0) out.play(next, ClickSound.poly)
    }
}
