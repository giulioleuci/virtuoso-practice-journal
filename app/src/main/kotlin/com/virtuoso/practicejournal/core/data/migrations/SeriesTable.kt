package com.virtuoso.practicejournal.core.data.migrations

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** What the first task of a series held for all of it. */
private val OF_SERIES = setOf("tempoRule", "tempoRuleRevision", "skipLevels", "skipWindow", "skipRunDays")
private val PLANNED = setOf("subjectId", "linkType", "itemId", "collectionId", "title", "importance", "plan", "executionNotes")
/** Until 0.7.1 a series was held by its first task, and went on as its last one not edited by hand. Out of all the tasks and homework, the tables as they are now; a series has the id of that first task, so that its tempo progressions still name it. */
fun withSeries(tasks: List<JsonObject>, assignments: List<JsonObject>, today: String): Map<String, List<JsonObject>> {
    fun JsonObject.value(field: String) = (this[field] as? JsonPrimitive)?.contentOrNull
    fun JsonObject.has(field: String) = this[field].let { it != null && it != JsonNull }
    /** Fails on what is no number, or a damaged link would go unnoticed. */
    fun JsonObject.id(field: String) = if (has(field)) getValue(field).jsonPrimitive.int else null
    fun JsonObject.only(fields: Set<String>) = filterKeys { it in fields }
    fun JsonObject.series() = id("recurrenceTaskId") ?: id("id").takeIf { has("recurrence") }
    val first = tasks.filter { it.has("recurrence") && !it.has("recurrenceTaskId") }.associateBy { it.id("id") }
    val days = tasks.groupBy { it.series() }
    val series = first.map { (id, root) ->
        val live = days.getValue(id).filter { it.value("deletedAt") == null }.sortedBy { it.value("date") }
        val last = live.lastOrNull { it.value("customized") != "true" } ?: live.lastOrNull() ?: root
        val rule = root.getValue("recurrence").jsonObject; val written = live.lastOrNull()?.value("date")
        // Without its first task a series went on only while a day of it was ahead, or a pause: it must not wake up now.
        val over = root.value("deletedAt") != null && live.none { it.value("date")!! >= today } && (rule["pauses"] as? JsonArray).orEmpty().none { it.jsonObject.value("to")!! >= today }
        // The repetitions chosen for the days to come were kept apart from the plan.
        val repeated = (root["seriesRepetitions"] as? JsonArray).orEmpty().map { it.jsonObject }.takeIf { listOf("subjectId", "itemId", "collectionId").all { root[it] == last[it] } }.orEmpty().associateBy { it.id("segmentId") }
        val plan = (last["plan"] as? JsonArray).orEmpty().map { entry -> entry.jsonObject.let { e -> repeated[e.id("segmentId")]?.takeIf { (e["with"] as? JsonArray).isNullOrEmpty() }?.let { JsonObject(e - "repetitions" - "methods" + it.only(setOf("repetitions", "methods"))) } ?: e } }
        JsonObject(last.only(PLANNED) + root.only(OF_SERIES + setOf("id", "subtaskOrder", "createdAt")) + mapOf(
            "plan" to JsonArray(plan), "rule" to if (over && written != null) JsonObject(rule + ("endDate" to JsonPrimitive(minOf(written, rule.value("endDate") ?: written)))) else rule,
            "materializedUntil" to (root["materializedUntil"] ?: JsonPrimitive(written)), "deletedAt" to (root["deletedAt"].takeIf { over && written == null } ?: JsonNull),
        ))
    }
    return mapOf(
        "tasks" to tasks.map { t -> JsonObject(t - OF_SERIES - setOf("recurrence", "recurrenceTaskId", "seriesRepetitions", "materializedUntil") + listOfNotNull(t.series()?.let { "seriesId" to JsonPrimitive(it) })) },
        "series" to series,
        "assignments" to assignments.map { a -> val (whole, single) = (a["taskIds"] as? JsonArray ?: return@map a).partition { (it as? JsonPrimitive)?.intOrNull in first }; if (whole.isEmpty()) a else JsonObject(a + mapOf("taskIds" to JsonArray(single), "seriesIds" to JsonArray(whole))) },
    )
}

/** The table of the series, and the index of their days in place of the ones on what the first task held. */
internal val SERIES = Step(listOf(
    "CREATE TABLE IF NOT EXISTS series (id INTEGER PRIMARY KEY AUTOINCREMENT, data TEXT NOT NULL)", """DROP INDEX IF EXISTS "tasks.recurrenceTaskId"""", """DROP INDEX IF EXISTS "tasks.recurrence.kind"""",
    """CREATE INDEX IF NOT EXISTS "tasks.seriesId" ON tasks ({seriesId})""",
)) { today, records -> withSeries(records("tasks", "{recurrence} IS NOT NULL OR {recurrenceTaskId} IS NOT NULL"), records("assignments", "true"), today) }
