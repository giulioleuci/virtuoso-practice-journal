package com.virtuoso.practicejournal.core.domain

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

/** Note values a tempo can be counted in; dotted ones serve compound meters. `key`: how it is stored and translated, here and below; enums without one are spelled like their stored value. `weight`: length in sixteenths. */
@Serializable
enum class NoteVal(val key: String, val weight: Int, val glyph: String) {
    whole("whole", 16, "\uD834\uDD5D"),
    half("half", 8, "\uD834\uDD5E"),
    quarter("quarter", 4, "\uD834\uDD5F"),
    eighth("eighth", 2, "\uD834\uDD60"),
    sixteenth("sixteenth", 1, "\uD834\uDD61"),
    @SerialName("dotted-half") dottedHalf("dotted-half", 12, "\uD834\uDD5E."),
    @SerialName("dotted-quarter") dottedQuarter("dotted-quarter", 6, "\uD834\uDD5F."),
    @SerialName("dotted-eighth") dottedEighth("dotted-eighth", 3, "\uD834\uDD60.");

    companion object {
        val simple = listOf(whole, half, quarter, eighth, sixteenth)
        val compound = listOf(dottedHalf, dottedQuarter, dottedEighth)
    }
}

const val BPM_MIN = 1
const val BPM_MAX = 400
/** The tempo slider stops here; the step buttons and tap tempo still reach [BPM_MAX]. */
const val SLIDER_BPM_MAX = 200

/** Metronome support ladder, most support to least, then a click that sounds only between the beats. */
@Serializable
enum class ClickLevel(val key: String) {
    all("all"), @SerialName("1-3") oneThree("1-3"), first("first"), bar2("bar2"), bar4("bar4"), none("none"), offbeat("offbeat");
}

/** Beat subdivision: simple (2), compound (3), sixteenths (4), sextuplets (6), quarter-note triplets (3:2) or an irregular bar grouped in 2s and 3s. */
@Serializable
enum class Meter(val key: String, val groups: List<Int>) {
    simple("simple", listOf(2)), compound("compound", listOf(3)), sixteenths("sixteenths", listOf(4)), sextuplets("sextuplets", listOf(6)),
    @SerialName("3:2") quarterTriplet("3:2", listOf(1)),
    @SerialName("2+3") five23("2+3", listOf(2, 3)), @SerialName("3+2") five32("3+2", listOf(3, 2)),
    @SerialName("2+2+3") seven223("2+2+3", listOf(2, 2, 3)), @SerialName("3+2+2") seven322("3+2+2", listOf(3, 2, 2)), @SerialName("2+3+2") seven232("2+3+2", listOf(2, 3, 2));

    val irregular get() = groups.size > 1
}

/** Loudness of one beat; tapping a beat cycles through these in order. */
@Serializable
enum class BeatAccent { strong, medium, weak, mute }

val ACCENT_PATTERNS = with(BeatAccent.entries) {
    val (s, m, w) = this
    linkedMapOf("backbeat" to listOf(w, s, w, s), "waltz" to listOf(s, w, w), "sixEight" to listOf(s, w, w, m, w, w))
}

val BEAT_CHOICES = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 12)

@Serializable
enum class DropoutStrength { light, medium, strong }

/** Silent bars: a fixed on/off cycle of bars, or random bars of a given strength. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("kind")
sealed interface Dropout {
    @Serializable @SerialName("bars") data class Bars(val on: Int, val off: Int) : Dropout
    @Serializable @SerialName("random") data class Random(val strength: DropoutStrength) : Dropout
}

val DROPOUT_BARS = listOf(1 to 1, 2 to 2, 4 to 4, 3 to 1)

@Serializable
enum class Pitch(val key: String) {
    C("C"), @SerialName("C#") Cs("C#"), Db("Db"), D("D"), @SerialName("D#") Ds("D#"), Eb("Eb"), E("E"), F("F"), @SerialName("F#") Fs("F#"),
    Gb("Gb"), G("G"), @SerialName("G#") Gs("G#"), Ab("Ab"), A("A"), @SerialName("A#") As("A#"), Bb("Bb"), B("B");
}

@Serializable
enum class TechniqueFamily(val types: List<String>) {
    scale(listOf("major", "naturalMinor", "harmonicMinor", "melodicMinor", "chromatic", "majorPentatonic", "minorPentatonic", "blues", "wholeTone", "dorian", "mixolydian")),
    arpeggio(listOf("major", "minor", "diminished", "augmented", "dominant7", "major7", "minor7", "halfDiminished7", "diminished7")),
    cadence(listOf("perfect", "plagal", "half", "deceptive")),
}

/** A scale, arpeggio or cadence in a key, with the musician's variants (the subject's practice modifiers). `minor`: cadences only, the key's mode. */
@Serializable
data class TechniqueSpec(val family: TechniqueFamily, val tonic: Pitch, val type: String, val minor: Boolean? = null, val modifiers: List<String>? = null) {
    val isMinor get() = if (family == TechniqueFamily.cadence) minor == true else type in MINOR_TYPES
}

private val MINOR_TYPES = setOf("naturalMinor", "harmonicMinor", "melodicMinor", "minorPentatonic", "minor", "minor7")

/** Circle of fifths from the top, clockwise. Index = steps away from C (major) or A (minor). */
val MAJOR_CIRCLE = listOf(Pitch.C, Pitch.G, Pitch.D, Pitch.A, Pitch.E, Pitch.B, Pitch.Fs, Pitch.Db, Pitch.Ab, Pitch.Eb, Pitch.Bb, Pitch.F)
val MINOR_CIRCLE = listOf(Pitch.A, Pitch.E, Pitch.B, Pitch.Fs, Pitch.Cs, Pitch.Gs, Pitch.Ds, Pitch.Bb, Pitch.F, Pitch.C, Pitch.G, Pitch.D)

/** The second name of the keys that have two, neither with more than seven accidentals. */
private val MAJOR_TWINS = mapOf(Pitch.Fs to Pitch.Gb, Pitch.Db to Pitch.Cs)
private val MINOR_TWINS = mapOf(Pitch.Gs to Pitch.Ab, Pitch.Ds to Pitch.Eb, Pitch.Bb to Pitch.As)
fun twinOf(tonic: Pitch, minor: Boolean): Pitch? = (if (minor) MINOR_TWINS else MAJOR_TWINS)[tonic]
/** The twelve keys, by fifths or, `chromatic`, by semitones from C. */
fun keys(minor: Boolean, chromatic: Boolean): List<Pitch> = (if (minor) MINOR_CIRCLE else MAJOR_CIRCLE).let { if (chromatic) it.sorted() else it }

/** `twin`: the signature under the key's second name. */
data class KeyInfo(val signature: Int, val twin: Int?, val relative: Pitch, val one: Pitch, val four: Pitch, val five: Pitch)

/** Signature (sharps positive, flats negative), relative key and the I-IV-V chords; null for a tonic off the circle. */
fun keyInfo(tonic: Pitch, minor: Boolean): KeyInfo? {
    val circle = if (minor) MINOR_CIRCLE else MAJOR_CIRCLE
    val i = circle.indexOf(tonic)
    if (i < 0) return null
    val signature = if (i <= 6) i else i - 12
    return KeyInfo(signature, twinOf(tonic, minor)?.let { if (signature > 0) signature - 12 else signature + 12 }, (if (minor) MAJOR_CIRCLE else MINOR_CIRCLE)[i], tonic, circle[(i + 11) % 12], circle[(i + 1) % 12])
}
