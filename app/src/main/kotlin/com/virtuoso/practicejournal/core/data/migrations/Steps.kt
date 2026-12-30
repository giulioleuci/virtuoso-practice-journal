package com.virtuoso.practicejournal.core.data.migrations

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

// Records as older versions wrote them, brought to what they are now. On their JSON, since the classes no longer have the fields that went. Each conversion has a file of its own here.

/** Reads the records of a table that match a condition, each with its `id`. A backup gives the whole table. */
typealias Records = (table: String, where: String) -> List<JsonObject>
/** Brings a journal to its next version: after `schema`, saves the records `change` answers with, by table. */
class Step(val schema: List<String> = emptyList(), val change: (today: String, records: Records) -> Map<String, List<JsonObject>>)
/** A step that changes the records of one table, each by itself. */
fun rewrite(table: String, where: String, change: (JsonObject) -> JsonObject) = Step { _, records -> mapOf(table to records(table, where).map(change)) }

/** What the journal went through since version 1 of the database, which is version 6 of the backups. A new step goes at the end, and both versions rise with it. */
internal val STEPS = listOf(rewrite("sessions", "{improved} IS NOT NULL", JsonObject::withOneText), rewrite("profile", "true", JsonObject::withOneReminder), SERIES, QUESTION_SUBJECT)
private const val FIRST_BACKUP = 6
val BACKUP_VERSION = FIRST_BACKUP + STEPS.size

/** The tables of a backup of an older `version` as they are now. */
fun Map<String, List<JsonObject>>.upToDate(version: Int, today: String): Map<String, List<JsonObject>> {
    // Until version 4 a subject without layers of its own had an empty list, not none.
    val start = if (version > 4) this else this + ("subjects" to this["subjects"].orEmpty().map { if ((it["layers"] as? JsonArray)?.isEmpty() == true) JsonObject(it - "layers") else it })
    return STEPS.drop(maxOf(0, version - FIRST_BACKUP)).fold(start) { data, step -> data + step.change(today) { table, _ -> data[table].orEmpty() } }
}
