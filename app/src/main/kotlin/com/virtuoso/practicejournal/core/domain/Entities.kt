package com.virtuoso.practicejournal.core.domain

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Everything stored: the JSON of these classes is the record in the database and in backups. Days are local `YYYY-MM-DD` keys, instants epoch milliseconds, an id of 0 is not saved yet. */
interface Row<T> { val id: Int; fun withId(id: Int): T }

/** A record deleted softly: history keeps pointing at it. */
interface Deletable { val deletedAt: Long? }
val Deletable.active get() = deletedAt == null

@Serializable data class Tempo(val bpm: Int, val noteVal: NoteVal)
@Serializable data class TempoProgressionRef(val id: Int, val cycle: Int, val minConfidence: Int, val minRelaxation: Int? = null)
@Serializable enum class StepKind { fixed, percent }
@Serializable enum class TempoIncreaseBase { gap, target, reached }
/** A fixed step carries its note value; a percent increase may say what it is a percentage of. */
@Serializable data class TempoStep(val kind: StepKind, val value: Double, val noteVal: NoteVal? = null, val base: TempoIncreaseBase? = null)

/**
 * What sets one kind of subject apart. Screens and rules read these and never ask which kind it is: to add one, add its entry and its texts
 * (`onb.subjects.*.<name>`, `preset.*`, `library.mastery.*`). `color`: the one it has until another is chosen. `presets`: names offered for it at first
 * launch; a kind without any is not offered for new subjects. `aspects`: work aspects it starts with, by the key of their text; a task plans them and
 * a session shows them open. `tempo`: whether its sessions reach a tempo, when no material says so.
 */
@Serializable enum class SubjectType(val color: ColorKey, val presets: List<String> = emptyList(), val aspects: List<String> = emptyList(), val tempo: Boolean = true) {
    instrument(ColorKey.terracotta, listOf("piano", "guitar", "flute", "ensemble", "violin", "singing")),
    theory(ColorKey.blue, listOf("harmony", "earTraining", "solfeggio", "history"), listOf("conceptual", "analytical", "aural", "compositional", "reading"), tempo = false),
    composition(ColorKey.gold), other(ColorKey.sage);

    /** The kind whose list it is shown in. */
    val group get() = if (this in offered) this else offered.last()
    companion object { val offered = entries.filter { it.presets.isNotEmpty() } }
}
/** Kinds of material, told apart as [SubjectType] is. `startTempo`: it has a tempo to start from; `structured`: it can be described as a scale, an arpeggio or a cadence; `memorized`: it is to be played from memory, unless it says otherwise. */
@Serializable enum class LibraryKind(val performable: Boolean = false, val tempo: Boolean = true, val startTempo: Boolean = false, val structured: Boolean = false, val memorized: Boolean = false) {
    piece(performable = true, memorized = true), study(performable = true, memorized = true), technique(startTempo = true, structured = true), exercise(structured = true), theory(tempo = false)
}
@Serializable enum class CollectionKind { manual, collection }
@Serializable enum class ColorKey { terracotta, sage, gold, blue, plum, coral, amber, teal, indigo, slate }
@Serializable enum class ReminderFreq { daily, weekdays, custom }

interface SkipSettings {
    /** Skipped occurrences in a row that raise the notice to level 1, 2 and 3; absent = 1, 3, 5. */
    val skipLevels: List<Int>?
    /** Days looked back for skips made up for, or not planned today; absent = 7, 0 = off. */
    val skipWindow: Int?
    /** Days back a run of skips still counts (the loud notice). */
    val skipRunDays: Int?
}
data class SkipChoice(override val skipLevels: List<Int>? = null, override val skipWindow: Int? = null, override val skipRunDays: Int? = null) : SkipSettings

/** `fragment` is empty for the whole section, otherwise a musician-entered label, e.g. bars 12–14, left hand. */
@Serializable
data class PracticeRepetition(
    val id: String, val fragment: String, val count: Int, val bpm: Int? = null, val noteVal: NoteVal? = null,
    @EncodeDefault val modifiers: List<String> = emptyList(), val targetCount: Int? = null,
)

/** The sections a subtask covers: its own and the ones studied together with it. No section at all is the whole task. */
interface EntryRef { val segmentId: Int?; val with: List<Int>? }
@Serializable data class SectionRef(override val segmentId: Int? = null, override val with: List<Int>? = null) : EntryRef

interface Entry : EntryRef {
    val bpm: Int?; val noteVal: NoteVal?
    val layers: List<String>; val techniques: List<Int>; val methods: List<String>?
    val repetitions: List<PracticeRepetition>?; val progression: TempoProgressionRef?
}
val Entry.tempo get() = tempoOf(bpm, noteVal)

/** What is planned on one section. */
@Serializable
data class SegmentEntry(
    override val segmentId: Int? = null, override val with: List<Int>? = null,
    override val bpm: Int? = null, override val noteVal: NoteVal? = null,
    /** Planned click level; absent means every beat. */
    val click: ClickLevel? = null,
    /** Minutes this subtask lasts in a timed block (practice mode moves on when they are up). */
    val minutes: Int? = null,
    @EncodeDefault override val layers: List<String> = emptyList(), @EncodeDefault override val techniques: List<Int> = emptyList(),
    /** Study methods (names from `Subject.practiceModifiers`): they change how the section is played and are dropped in performance. */
    override val methods: List<String>? = null,
    override val repetitions: List<PracticeRepetition>? = null, override val progression: TempoProgressionRef? = null,
) : Entry

/** Result of practicing one section: reached tempo, four 1-5 ratings and the planned target at that time. */
@Serializable
data class SegmentMark(
    override val segmentId: Int? = null, override val with: List<Int>? = null,
    override val bpm: Int? = null, override val noteVal: NoteVal? = null,
    /** Level actually played. */
    val click: ClickLevel? = null,
    val minutes: Int? = null,
    @EncodeDefault override val layers: List<String> = emptyList(), @EncodeDefault override val techniques: List<Int> = emptyList(),
    override val methods: List<String>? = null,
    override val repetitions: List<PracticeRepetition>? = null, override val progression: TempoProgressionRef? = null,
    /** The tempo and confidence were reached with `methods`. Absent or false: a clean result, even with `methods` listed. */
    val assisted: Boolean? = null,
    val confidence: Int? = null, val mood: Int? = null, val focus: Int? = null, val relaxation: Int? = null,
    /** Played without the score; absent: not said. */
    val fromMemory: Boolean? = null,
    val notes: String? = null, val targetBpm: Int? = null, val targetNoteVal: NoteVal? = null,
    val beatsPerBar: Int? = null, val meter: Meter? = null,
    /** Loudness per beat of the bar; absent or a different length = strong downbeat, weak beats. */
    val accents: List<BeatAccent>? = null,
    val dropout: Dropout? = null,
    /** A second voice sounding every N beats (2-12). */
    val polyBeats: Int? = null,
    /** Section's own metronome choices; absent = the profile default. */
    val subdivisionPulse: Boolean? = null, val subdivisionClicks: Boolean? = null,
    /** In a session on several materials, the one a result on no section is of. */
    val itemId: Int? = null,
) : Entry {
    val target get() = tempoOf(targetBpm, targetNoteVal)
    /** A result reached without study methods: the only kind that counts toward readiness and tempo progression. */
    val isClean get() = assisted != true
}

/** The four per-section ratings in display order; each is an integer 1-5. */
enum class RatingKey(val of: (SegmentMark) -> Int?, val set: SegmentMark.(Int?) -> SegmentMark) {
    mood({ it.mood }, { copy(mood = it) }), focus({ it.focus }, { copy(focus = it) }),
    relaxation({ it.relaxation }, { copy(relaxation = it) }), confidence({ it.confidence }, { copy(confidence = it) }),
}

@Serializable
data class Subject(
    override val id: Int = 0, val name: String, val type: SubjectType, val layers: List<String>? = null, val practiceModifiers: List<String>? = null,
    val color: ColorKey? = null, val customColor: String? = null, val createdAt: Long, override val deletedAt: Long? = null,
) : Row<Subject>, Deletable { override fun withId(id: Int) = copy(id = id) }

@Serializable
data class Technique(override val id: Int = 0, val subjectId: Int, val name: String, val createdAt: Long, override val deletedAt: Long? = null) : Row<Technique>, Deletable {
    override fun withId(id: Int) = copy(id = id)
}

@Serializable
data class LibraryItem(
    override val id: Int = 0, val subjectId: Int, val kind: LibraryKind, val title: String, val composer: String? = null, val catalog: String? = null,
    val notes: String? = null, val startBpm: Int? = null, val targetBpm: Int? = null, val noteVal: NoteVal? = null, val techniqueIds: List<Int>? = null,
    val technique: TechniqueSpec? = null, val tags: List<String>? = null, val isFavorite: Boolean? = null,
    /** Explicit "to keep" flag: the material is permanently part of the repertoire. */
    val inRepertoire: Boolean? = null, val repertoireAddedAt: Long? = null,
    /** The musician declined the "study the whole piece" suggestion; it is not offered again. */
    val wholeHintDismissed: Boolean? = null,
    /** Pairs of subtasks (`entryKey|entryKey`) the musician chose not to merge. */
    val mergeHintsDismissed: List<String>? = null,
    /** Whether it is to be played from memory; absent: as its kind is. */
    val toMemorize: Boolean? = null,
    val createdAt: Long, override val deletedAt: Long? = null,
) : Row<LibraryItem>, Deletable {
    override fun withId(id: Int) = copy(id = id)
    /** The target tempo stored on the material, when complete. */
    val goal get() = tempoOf(targetBpm, noteVal)
    val memorized get() = toMemorize ?: kind.memorized
}

@Serializable
data class Segment(
    override val id: Int = 0, val itemId: Int = 0, val label: String, val position: Int, val barStart: Int? = null, val barEnd: Int? = null,
    val notes: String? = null, val targetBpm: Int? = null, val noteVal: NoteVal? = null, @EncodeDefault val layers: List<String> = emptyList(),
    val techniqueIds: List<Int>? = null, /** Whether it is to be played from memory; absent: as its material is. */ val toMemorize: Boolean? = null, val createdAt: Long = 0, override val deletedAt: Long? = null,
) : Row<Segment>, Deletable {
    override fun withId(id: Int) = copy(id = id)
    val goal get() = tempoOf(targetBpm, noteVal)
}

@Serializable enum class RecurrenceKind { weekdays, interval }
@Serializable
data class TaskRecurrence(
    val kind: RecurrenceKind, val days: List<Int>? = null, val everyXDays: Int? = null, val startDate: String, val endDate: String? = null, val occurrences: Int? = null,
    /** Days left out one by one; like the days off, they do not count among the `occurrences`. */
    val excluded: List<String>? = null,
    /** Nothing on the days off of the profile. */
    val skipHolidays: Boolean? = null,
    val pauses: List<Pause>? = null,
    /** It is over as soon as all it plans has been studied once, counting from this day; each day plans only what is left. */
    val once: String? = null,
    /** The day it was over before its end: declared by hand, or reached by `once`. */
    val finished: String? = null,
    /** Days chosen by hand, there whatever the pattern, a pause or the days off say; they count among the `occurrences`. */
    val included: List<String>? = null,
)

/** Practice order in a day, most urgent first; a task without one counts as "medium". */
@Serializable enum class TaskImportance { preparation, warmup, technique, high, medium, low }
@Serializable enum class TaskLinkType { free, item, collection }
@Serializable enum class SubtaskOrder { library, furthest, alphabetical, custom }

/** What an entry of a routine repeats on one section. */
@Serializable
data class SectionRepetitions(override val segmentId: Int? = null, val repetitions: List<PracticeRepetition>? = null, val methods: List<String>? = null) : EntryRef { override val with: List<Int>? get() = null }

@Serializable
data class Task(
    override val id: Int = 0, val date: String, val subjectId: Int, val linkType: TaskLinkType? = null, val itemId: Int? = null, val collectionId: Int? = null,
    val title: String, val importance: TaskImportance? = null,
    /** Per-section targets; one entry without `segmentId` when the task has no sections. */
    @EncodeDefault val plan: List<SegmentEntry> = emptyList(),
    val subtaskOrder: SubtaskOrder? = null, @EncodeDefault val done: Boolean = false,
    /** Edited by hand after a routine generated it; regeneration keeps it. */
    val customized: Boolean? = null,
    val skipped: Boolean? = null, val executionNotes: String? = null,
    /** The series it is a day of. */
    val seriesId: Int? = null,
    val studyRoutineId: Int? = null,
    /** What its routine drew it from, by the keys of the pool; only where the plan alone would say something else. */
    val drawn: List<String>? = null,
    /** The groups of its routine it is the one task of, by id: they stay the same when renamed or merged. */
    val groups: List<String>? = null,
    val createdAt: Long = 0, override val deletedAt: Long? = null,
) : Row<Task>, Deletable { override fun withId(id: Int) = copy(id = id) }

/** What is studied again and again, and when: its tasks are written a stretch ahead, each as the series is then. */
@Serializable
data class Series(
    override val id: Int = 0, val subjectId: Int, val linkType: TaskLinkType? = null, val itemId: Int? = null, val collectionId: Int? = null, val title: String, val importance: TaskImportance? = null,
    @EncodeDefault val plan: List<SegmentEntry> = emptyList(), val subtaskOrder: SubtaskOrder? = null, val executionNotes: String? = null,
    val rule: TaskRecurrence,
    /** Last date written to the DB. */
    val materializedUntil: String? = null,
    val tempoRule: TempoProgressionRule? = null, val tempoRuleRevision: Int? = null,
    override val skipLevels: List<Int>? = null, override val skipWindow: Int? = null, override val skipRunDays: Int? = null,
    val createdAt: Long = 0, override val deletedAt: Long? = null,
) : Row<Series>, Deletable, SkipSettings { override fun withId(id: Int) = copy(id = id) }

@Serializable data class TempoDecrease(val failures: Int, val step: TempoStep)
@Serializable
data class TempoProgressionRule(
    val enabled: Boolean,
    /** Offer to wean off the metronome once the target tempo holds; absent = keep the click. */
    val releaseClick: Boolean? = null,
    val successes: Int, val window: Int? = null, val minConfidence: Int,
    /** Also needs this much relaxation (1-5); absent = relaxation does not count. */
    val minRelaxation: Int? = null,
    val increase: TempoStep, val decrease: TempoDecrease? = null,
)
@Serializable enum class OwnerKind { routine, recurrence }
@Serializable data class TempoOwner(val kind: OwnerKind, val id: Int)
@Serializable
data class TempoContext(
    val itemId: Int, override val segmentId: Int? = null, override val with: List<Int>? = null,
    @EncodeDefault val layers: List<String> = emptyList(), @EncodeDefault val techniques: List<Int> = emptyList(),
) : EntryRef
@Serializable
data class TempoProgression(
    override val id: Int = 0, val owner: TempoOwner, val context: TempoContext, val contextKey: String, val tempo: Tempo, val click: ClickLevel? = null,
    val cycle: Int, val startedAt: Long, val ruleRevision: Int,
) : Row<TempoProgression> { override fun withId(id: Int) = copy(id = id) }

@Serializable data class SnapshotSegment(val id: String, val label: String, val barStart: Int? = null, val barEnd: Int? = null)
/** Immutable copy of the context a session was logged in. */
@Serializable
data class SessionSnapshot(
    val taskTitle: String, val subjectName: String, val itemTitle: String? = null, val itemComposer: String? = null, val segments: List<SnapshotSegment>? = null,
    val collectionName: String? = null, val techniqueNames: List<String>? = null,
)

@Serializable
data class Session(
    override val id: Int = 0,
    /** Set only when the session was opened from a planned task. */
    val taskId: Int? = null,
    /** Absent only on legacy sessions whose task no longer exists. */
    val subjectId: Int? = null,
    val linkType: TaskLinkType? = null, val itemId: Int? = null, val collectionId: Int? = null, val date: String, val notes: String? = null,
    /** Time actually spent practicing, from the practice clock or edited by hand. */
    val durationMs: Long? = null,
    val nextFocus: String? = null,
    /** One entry per studied section, or a single whole-scope entry. */
    @EncodeDefault val marks: List<SegmentMark> = emptyList(),
    /** Sections of the task's plan declared not studied in this session. */
    val notStudied: List<Int>? = null,
    val snapshot: SessionSnapshot? = null, val tempoProgressionIds: List<Int>? = null, val tempoSegmentIds: List<Int>? = null, val createdAt: Long,
) : Row<Session> {
    override fun withId(id: Int) = copy(id = id)
    /** `marks` with the ids the database finds the session by: its sections, and as `-itemId` a material a mark names. */
    fun withMarks(marks: List<SegmentMark>) = copy(
        marks = marks, tempoProgressionIds = marks.mapNotNull { it.progression?.id }.distinct().sorted(), tempoSegmentIds = marks.flatMap { it.members + listOfNotNull(it.itemId?.let { id -> -id }) }.distinct().sorted(),
    )
}

/** Metadata of a device-local audio clip; the audio itself lives outside every backup and is found by `uid`. */
@Serializable
data class Recording(
    override val id: Int = 0, val uid: String, val sessionId: Int, val segmentId: Int? = null, val date: String, val title: String? = null, val mimeType: String,
    /** Clip length for the player; never study time. */
    val durationMs: Double, val createdAt: Long,
    /** Of one on no section made in a session on several materials: the one it is of. */
    val itemId: Int? = null,
) : Row<Recording> { override fun withId(id: Int) = copy(id = id) }

/** A clip whose audio is already stored on the device while its metadata waits for the session save. */
@Serializable data class AudioDraft(val uid: String, val mimeType: String, val durationMs: Double, val segmentId: Int? = null, val title: String? = null,
    /** Of one on no section made in a session on several materials: the one it is of. */
    val itemId: Int? = null,
)

@Serializable
data class HelpRequest(
    override val id: Int = 0, val sessionId: Int? = null, val taskId: Int? = null, val itemId: Int? = null, val segmentId: Int? = null, /** Of one asked on no material. */ val subjectId: Int? = null, val question: String,
    val answer: String? = null, val answeredAt: Long? = null, @EncodeDefault val resolved: Boolean = false, val createdAt: Long,
) : Row<HelpRequest> { override fun withId(id: Int) = copy(id = id) }

@Serializable enum class LessonFrequency { weekly, biweekly, monthly }
@Serializable data class LessonScheduleSlot(val dayOfWeek: Int, val startTime: String, val endTime: String, val frequency: LessonFrequency)
@Serializable
data class LessonRecurrence(
    override val id: Int = 0, val subjectId: Int, val teacher: String, @EncodeDefault val schedules: List<LessonScheduleSlot> = emptyList(), val startDate: String,
    val endDate: String? = null, val color: ColorKey, val createdAt: Long, override val deletedAt: Long? = null,
) : Row<LessonRecurrence>, Deletable { override fun withId(id: Int) = copy(id = id) }

@Serializable data class LessonSnapshot(val subjectName: String, val teacher: String? = null, val frequency: LessonFrequency? = null)
@Serializable data class LessonNote(val id: String, val text: String)
/** Rows written before notes became a list hold one string: it reads as the note "legacy", so writes keep it. */
object LessonNotes : JsonTransformingSerializer<List<LessonNote>>(ListSerializer(LessonNote.serializer())) {
    override fun transformDeserialize(element: JsonElement) = if (element !is JsonPrimitive) element else buildJsonArray {
        if (element.isString && element.content.isNotBlank()) add(buildJsonObject { put("id", "legacy"); put("text", element.content.trim()) })
    }
}
@Serializable
data class Lesson(
    override val id: Int = 0, val recurrenceId: Int? = null, val subjectId: Int, val date: String, @Serializable(LessonNotes::class) val notes: List<LessonNote> = emptyList(),
    val piecesPlayed: List<Int>? = null, val piecesPlayedTitles: List<String>? = null, val snapshot: LessonSnapshot? = null, val createdAt: Long,
) : Row<Lesson> { override fun withId(id: Int) = copy(id = id) }

/** Homework of a lesson. `taskIds`, `seriesIds`: what was planned for it. */
@Serializable
data class Assignment(
    override val id: Int = 0, val lessonId: Int, val text: String, @EncodeDefault val taskIds: List<Int> = emptyList(), val seriesIds: List<Int>? = null, val ignored: Boolean? = null,
    /** The materials it is about, each once with its sections. */ val about: List<Picked>? = null, val createdAt: Long,
) : Row<Assignment> { override fun withId(id: Int) = copy(id = id) }

@Serializable
data class Collection(
    override val id: Int = 0, val kind: CollectionKind, val name: String, val composer: String? = null, val catalog: String? = null, val edition: String? = null,
    val notes: String? = null, val color: ColorKey? = null, val defaultSubjectId: Int? = null, val createdAt: Long = 0, val updatedAt: Long = 0, override val deletedAt: Long? = null,
) : Row<Collection>, Deletable { override fun withId(id: Int) = copy(id = id) }

@Serializable
data class CollectionItem(
    override val id: Int = 0, val collectionId: Int, val itemId: Int, val position: Int, val reference: String? = null, val pageStart: Int? = null, val pageEnd: Int? = null,
    val createdAt: Long,
) : Row<CollectionItem> { override fun withId(id: Int) = copy(id = id) }

/** Concerts, exams and auditions a repertoire item can be prepared for. */
@Serializable enum class PerformanceKind { concert, exam, audition }
@Serializable
data class PerformanceEvent(
    override val id: Int = 0, val name: String, val kind: PerformanceKind, val date: String, val subjectId: Int? = null, val venue: String? = null, val notes: String? = null,
    val createdAt: Long = 0, override val deletedAt: Long? = null,
    /** What is asked only in part, as at an exam; absent = the whole programme is played. */
    val draws: List<ProgrammeDraw>? = null,
) : Row<PerformanceEvent>, Deletable { override fun withId(id: Int) = copy(id = id) }
/** Of these materials of a programme, whole or by the section, only `count` are played, drawn by lot at each rehearsal. A material may be in several, as the scales of which some keys are major. */
@Serializable data class ProgrammeDraw(val name: String, val count: Int, val from: List<Picked>)
/** Join between a performance event and a library item in its programme. */
@Serializable
data class PerformanceItem(
    override val id: Int = 0, val eventId: Int, val itemId: Int, val createdAt: Long,
    /** Its place in the programme; absent = after the ones that have one, in the order they were added. */
    val position: Int? = null,
    /** The sections played of it; absent = the whole material. Of one that is drawn, the draw says them. */
    val segmentIds: List<Int>? = null,
) : Row<PerformanceItem> { override fun withId(id: Int) = copy(id = id) }

@Serializable enum class PoolType { item, segment, collection }
/** `with`: other sections drawn together with section `id` as one subtask. `methods`: planned on every section this entry draws. */
@Serializable
data class StudyPoolEntry(val type: PoolType, val id: Int, val with: List<Int>? = null, val repetitions: List<SectionRepetitions>? = null, val methods: List<String>? = null)
@Serializable
data class StudyGroup(
    val id: String, val name: String, @EncodeDefault val pool: List<StudyPoolEntry> = emptyList(),
    /** Optional per-group weekly repetition cap, overriding the routine cap. */
    val repetitionCap: Int? = null,
    /** Fold everything the group draws on a day into one task whose sections span several library items. */
    val combine: Boolean? = null,
    val importance: TaskImportance? = null,
    /** Everything drawn is a task of its own, also the sections of one piece; never with `combine`. */
    val perSection: Boolean? = null,
    /** Takes what was given least recently instead of drawing. */
    val rotate: Boolean? = null,
    /** The performance it follows: it stops the day before, and lets go of the pieces taken out of the programme. */
    val eventId: Int? = null,
    /** Only with `combine`: the groups with this name fold what they draw into one task, called like it. */
    val mergeInto: String? = null,
)
/** How strongly the draw favours entries that need more practice. */
@Serializable enum class StudyAdaptivity { uniform, balanced, aggressive, obsessive }

/** Weekday (0 = Sunday) to group id to how many entries it draws. */
typealias Matrix = Map<String, Map<String, Int>>
/** Days without tasks, both included. At most one of a series or routine is not over yet; the past ones still say which days asked for nothing. */
@Serializable data class Pause(val from: String, val to: String) { operator fun contains(date: String) = date in from..to }
/** A day of a routine that does not go like its week: how many entries each group draws; with none the day is excluded. It holds in a pause and on a day off too. */
@Serializable data class RoutineDay(val date: String, @EncodeDefault val counts: Map<String, Int> = emptyMap())

@Serializable
data class StudyRoutine(
    override val id: Int = 0, val name: String? = null, val parentTaskId: Int? = null, val subjectId: Int, @EncodeDefault val groups: List<StudyGroup> = emptyList(),
    @EncodeDefault val matrix: Matrix = emptyMap(), val weeksAhead: Int, val repetitionCap: Int, val subtaskOrder: SubtaskOrder? = null,
    /** Legacy flag, superseded by `adaptivity`. */
    val useSpacedRepetition: Boolean? = null,
    val adaptivity: StudyAdaptivity? = null,
    /** Avoid drawing the same entry two days in a row. */
    val avoidBackToBack: Boolean? = null,
    val startDate: String,
    val exceptions: List<RoutineDay>? = null,
    /** Nothing on the days off of the profile, except those among the `exceptions`. */
    val skipHolidays: Boolean? = null,
    val pauses: List<Pause>? = null,
    /** Last date (inclusive) whose tasks are written to the DB. */
    val materializedUntil: String? = null,
    val tempoRule: TempoProgressionRule? = null, val tempoRuleRevision: Int? = null,
    override val skipLevels: List<Int>? = null, override val skipWindow: Int? = null, override val skipRunDays: Int? = null,
    val createdAt: Long = 0, override val deletedAt: Long? = null,
) : Row<StudyRoutine>, Deletable, SkipSettings {
    override fun withId(id: Int) = copy(id = id)
    /** The draw's adaptivity, accepting the legacy flag. */
    val draws get() = adaptivity ?: if (useSpacedRepetition == true) StudyAdaptivity.balanced else StudyAdaptivity.uniform
}

/** The free metronome's whole setup (tempo aside), remembered between visits and saved in presets. */
@Serializable
data class MetronomeConfig(
    val beatsPerBar: Int = 4, val meter: Meter = Meter.simple, val click: ClickLevel = ClickLevel.all, val accents: List<BeatAccent>? = null, val dropout: Dropout? = null,
    val polyBeats: Int? = null,
)
/** A saved metronome setup with its tempo, kept in the profile so backups carry it. */
@Serializable
data class MetronomePreset(
    val id: String, val name: String, val bpm: Int, val beatsPerBar: Int, val meter: Meter, val click: ClickLevel, val accents: List<BeatAccent>? = null,
    val dropout: Dropout? = null, val polyBeats: Int? = null,
) { val config get() = MetronomeConfig(beatsPerBar, meter, click, accents, dropout, polyBeats) }

/** A concert pitch the musician saved for the tuner: the hertz of its A4. */
@Serializable data class TunerPreset(val name: String, val hz: Int)


/** Parts of the app a musician may do without: one switched off leaves the screens, and all it holds stays in the journal. `optIn`: off until it is switched on. */
@Serializable enum class Feature(val optIn: Boolean = false) { performances, /** With the questions for the teacher. */ lessons, /** What is played without the score. */ memory, /** Advice from a language model, with the musician's own key. */ maestro(optIn = true) }
/** Longest name the musician can give to Maestro AI. */
const val MAESTRO_NAME = 40

/** Days off: what goes unpracticed on them is not skipped, unless the musician wants it counted. `holidayOn` says when they fall. */
@Serializable enum class Holiday { christmasEve, christmas, stStephen, newYearsEve, newYearsDay, easter, easterMonday, assumption }

/** The paper the app is drawn on. */
@Serializable enum class ThemeMode { light, dark }

@Serializable
data class Profile(
    @EncodeDefault val id: String = "me", val name: String, val lang: Lang, @EncodeDefault val reminderTime: String = "18:00", @EncodeDefault val reminderFreq: ReminderFreq = ReminderFreq.daily, @EncodeDefault val reminderDays: List<Int> = emptyList(),
    val reminderEnabled: Boolean? = null,
    /** The first words of the reminder; absent = the usual ones. */
    val reminderCustomTitle: String? = null,
    /** Adds the days of continuity to the reminder. */
    val reminderIncludeContext: Boolean? = null,
    /** What it tells: the tasks to do, and that nothing is planned. Absent = on. */
    val reminderTasks: Boolean? = null, val reminderEmptyDays: Boolean? = null,
    /** And that `missedAlertAfter` planned practice days in a row went without practice. */
    val missedAlertEnabled: Boolean? = null, val missedAlertAfter: Int? = null,
    @EncodeDefault val lateRecoveryDays: Int = 3, val carryoverDays: Int? = null, @EncodeDefault val graceDay: Boolean = true, val hideHeroQuote: Boolean? = null,
    /** Metronome defaults; a section practiced with its own choice keeps it. */
    val metronomeSubdivisionPulse: Boolean? = null, val metronomeSubdivisionClicks: Boolean? = null,
    /** Bars counted in before the metronome starts (0, 1 or 2); absent = 1. */
    val metronomeCountIn: Int? = null,
    /** The notification that controls the metronome; absent = shown. */
    val metronomeControls: Boolean? = null,
    val metronomePresets: List<MetronomePreset>? = null, val tunerPresets: List<TunerPreset>? = null, val hideSessionSummary: Boolean? = null,
    /** 0 = Sunday; absent = as the language does. */
    val weekStartsOn: Int? = null, @EncodeDefault val onboarded: Boolean = false, val introSeen: Boolean? = null,
    override val skipLevels: List<Int>? = null, override val skipWindow: Int? = null, override val skipRunDays: Int? = null, val createdAt: Long = 0,
    /** Of the parts that start on, the ones switched off; absent = none. */
    val hiddenFeatures: List<Feature>? = null,
    /** Of the parts that start off, the ones switched on; absent = none. */
    val shownFeatures: List<Feature>? = null,
    /** What the musician calls Maestro AI; absent = its own name. */
    val maestroName: String? = null,
    /** Holidays that count like any other day; absent = none. */
    val countedHolidays: List<Holiday>? = null,
    /** Of the app and of the widget, each on its own; absent = light, whatever the phone uses. */
    val theme: ThemeMode? = null, val widgetTheme: ThemeMode? = null,
) : SkipSettings {
    fun shows(feature: Feature) = if (feature.optIn) feature in shownFeatures.orEmpty() else feature !in hiddenFeatures.orEmpty()
    fun show(feature: Feature, on: Boolean) = if (feature.optIn) copy(shownFeatures = shownFeatures.with(feature, on)) else copy(hiddenFeatures = hiddenFeatures.with(feature, !on))
    private fun List<Feature>?.with(feature: Feature, there: Boolean) = (orEmpty() - feature + listOfNotNull(feature.takeIf { there })).ifEmpty { null }
    /** The weekdays of the reminder. */
    val reminderWeek get() = when (reminderFreq) { ReminderFreq.daily -> WEEK; ReminderFreq.weekdays -> WORKDAYS; ReminderFreq.custom -> reminderDays.ifEmpty { WEEK } }
    fun isOff(holiday: Holiday) = holiday !in countedHolidays.orEmpty()
    fun isOff(date: String) = holidayOn(date)?.let(::isOff) == true
    fun setOff(holiday: Holiday, on: Boolean) = copy(countedHolidays = (countedHolidays.orEmpty() - holiday + listOfNotNull(holiday.takeIf { !on })).ifEmpty { null })
}
