package com.virtuoso.practicejournal.core.domain

import java.util.Locale

/** "♩ = 96" */
fun tempoLabel(noteVal: NoteVal?, bpm: Int) = "${noteVal?.glyph ?: "?"} = $bpm"
val Tempo.label get() = tempoLabel(noteVal, bpm)

/** "4" or "3.5", with the decimal mark of the language. */
fun decimal(value: Double, lang: Lang): String = if (value % 1 == 0.0) value.toLong().toString() else "%.1f".format(Locale.forLanguageTag(lang.locale), value)
/** "★ 4" or "★ 3.5" for a mean confidence. */
fun confidenceLabel(confidence: Double, lang: Lang) = "★ ${decimal(confidence, lang)}"

/** Target tempo of a task plan, when it has one. */
fun planTempoLabel(plan: List<SegmentEntry>): String? = firstTempo(plan)?.let { tempoLabel(it.noteVal, it.bpm!!) }

/** One-line result of a session: top tempo per note value and mean confidence, e.g. "♩ = 96 · ★ 4". */
fun sessionLabel(marks: List<SegmentMark>, lang: Lang): String {
    val played = marks.filter { it.bpm != null }
    val tops = played.filter { it.noteVal != null }.groupBy { it.noteVal }.mapNotNull { (_, same) -> topMark(same)?.tempo?.label }
    return (tops + played.filter { it.noteVal == null }.map { tempoLabel(null, it.bpm!!) } + listOfNotNull(meanConfidence(marks)?.let { confidenceLabel(it, lang) })).joinToString(" · ")
}

/** "Simple · 2", "2+3 · 5" (groups · subdivisions per bar); short gives "Simple", "2+3" for tight triggers. */
fun meterLabel(meter: Meter, t: I18n, short: Boolean = false): String = when {
    meter == Meter.quarterTriplet -> if (short) meter.key else t("meter.quarterTriplet")
    else -> (if (meter.irregular) meter.key else t("meter.${meter.key}")) + if (short) "" else " · ${meter.groups.sum()}"
}

/** "D", "F♯/G♭": a key under all of its names. */
fun keyName(tonic: Pitch, minor: Boolean, t: I18n): String = listOfNotNull(tonic, twinOf(tonic, minor)).joinToString("/") { t("pitch.${it.key}") }

/** "D major scale", "Perfect cadence in B♭/A♯ minor": the title generated from a structured technique. `twins` false: with one name for every key, as until 0.6.4. */
fun techniqueTitle(spec: TechniqueSpec, t: I18n, twins: Boolean = true): String = t(
    "technique.title.${spec.family}", "tonic" to if (twins) keyName(spec.tonic, spec.isMinor, t) else t("pitch.${spec.tonic.key}"), "type" to t("technique.${spec.family}.${spec.type}"),
    "mode" to t(if (spec.minor == true) "technique.minorMode" else "technique.major"),
)

/** "Major scale in all keys, hands separately": one that has a section for each key. */
fun allKeysTitle(spec: TechniqueSpec, t: I18n): String {
    val title = t(if (spec.family == TechniqueFamily.cadence && spec.isMinor) "technique.all.minorCadence" else "technique.all.${spec.family}", "type" to t("technique.${spec.family}.${spec.type}"))
    return (listOf(title.replaceFirstChar { it.uppercase() }) + spec.modifiers.orEmpty()).joinToString(", ").take(ITEM_TITLE)
}

/** "m:ss", or "h:mm:ss" from one hour. */
fun formatClock(ms: Long): String = (ms / 1000).let { s -> if (s >= 3600) "%d:%02d:%02d".format(Locale.ROOT, s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(Locale.ROOT, s / 60, s % 60) }

/** "Today", "Yesterday" or "N days ago" for a day key. */
fun daysAgoLabel(key: String, today: String, t: I18n): String = when (val diff = daysBetween(key, today)) {
    0 -> t("common.today"); 1 -> t("session.lastSessionYesterday"); else -> t("session.lastSessionDaysAgo", "count" to diff)
}

/** The work aspects of a subject; one without its own keeps those of its kind. */
fun layersOf(subject: Subject?): List<String> = subject?.layers ?: subject?.type?.aspects.orEmpty()
/** Only the aspects of the kind are translated; custom names are stored as written. */
fun layerLabel(subject: Subject?, layer: String, t: I18n) = if (subject != null && layer in subject.type.aspects) t("library.mastery.$layer") else layer
