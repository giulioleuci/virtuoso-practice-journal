package com.virtuoso.practicejournal.core.data

import com.virtuoso.practicejournal.core.domain.*
import com.virtuoso.practicejournal.core.domain.Collection
import kotlinx.serialization.json.JsonObject

/**
 * What the journal is made of: every table of the app, in the schema of the React Native app (`user_version` 1), whose file this one opens in place and brings up to date (`STEPS`).
 * Each table belongs to one feature, whose repositories are given it and are alone in using it: only the wiring of the app and the backups see them all.
 */
class Journal(path: String) {
    val db = Db(path, CONSTRAINTS + RESULTS, STEPS)
    /** Null until the onboarding ends. */
    val profile = db.single<Profile>("profile")

    val subjects = db.table<Subject>("subjects")
    val techniques = db.table<Technique>("techniques", "subjectId")
    val library = db.table<LibraryItem>("library", "subjectId", "kind")
    val segments = db.table<Segment>("segments", "itemId")
    val tasks = db.table<Task>("tasks", "date", "itemId", "studyRoutineId", "recurrenceTaskId", "recurrence.kind")
    val sessions = db.table<Session>("sessions", "taskId", "date", "itemId", "*tempoProgressionIds", "*tempoSegmentIds")
    val recordings = db.table<Recording>("recordings", "sessionId")
    val helpRequests = db.table<HelpRequest>("helpRequests", "itemId")
    val recurrences = db.table<LessonRecurrence>("recurrences")
    val lessons = db.table<Lesson>("lessons", "date")
    val assignments = db.table<Assignment>("assignments", "lessonId")
    val collections = db.table<Collection>("collections")
    val collectionItems = db.table<CollectionItem>("collectionItems", "collectionId", "itemId")
    val studyRoutines = db.table<StudyRoutine>("studyRoutines")
    val performances = db.table<PerformanceEvent>("performances")
    val performanceItems = db.table<PerformanceItem>("performanceItems", "eventId", "itemId")
    val tempoProgressions = db.table<TempoProgression>("tempoProgressions", "owner.id")
}

private val STEPS = listOf(Step("sessions", "{improved} IS NOT NULL", JsonObject::withOneText), Step("profile", "true", JsonObject::withOneReminder))

private val CONSTRAINTS = listOf(
    """CREATE UNIQUE INDEX "recordings.uid" ON recordings ({uid})""", """CREATE UNIQUE INDEX "tempoProgressions.context" ON tempoProgressions ({owner.kind}, {owner.id}, {contextKey})""",
)

/** Every result of every session, by the subtask it is of with what it holds (`subtask`), and by its ratings and way of studying (`detail`): finds the newest of each without opening years of sessions. Kept by triggers. */
private const val ADD_RESULTS = """INSERT INTO sessions_results SELECT new.data ->> '$.itemId',
  json_array(value ->> '$.segmentId', value ->> '$.with', value ->> '$.assisted', value ->> '$.bpm' IS NULL, value ->> '$.confidence' IS NULL, value ->> '$.relaxation' IS NULL),
  json_array(value ->> '$.noteVal', value ->> '$.confidence', value ->> '$.relaxation', value ->> '$.layers', value ->> '$.techniques'),
  (new.data ->> '$.date') || printf('%015d%015d', new.data ->> '$.createdAt', new.id), new.id FROM json_each(new.data, '$.marks');"""
private const val DROP_RESULTS = "DELETE FROM sessions_results WHERE id = old.id;"
private val RESULTS = listOf(
    "CREATE TABLE sessions_results (itemId, subtask, detail, moment, id)", """CREATE INDEX "sessions_results.item" ON sessions_results (itemId, subtask, detail, moment, id)""",
    """CREATE INDEX "sessions_results.id" ON sessions_results (id)""",
) + triggers("sessions", "sessions_results", ADD_RESULTS, DROP_RESULTS)
