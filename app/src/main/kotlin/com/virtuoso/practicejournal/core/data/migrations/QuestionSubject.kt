package com.virtuoso.practicejournal.core.data.migrations

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

private const val LOST = "{itemId} IS NULL AND {subjectId} IS NULL"
/** Until 0.7.4 a question of a session on no material was kept without a subject, and no lesson asked it. It takes the one of its session or, with that gone, of its task. */
internal val QUESTION_SUBJECT = Step { _, records ->
    fun JsonObject.id(field: String) = (this[field] as? JsonPrimitive)?.intOrNull
    fun subjects(table: String, link: String) = records(table, "id IN (SELECT {$link} FROM helpRequests WHERE $LOST)").associate { it.id("id") to it.id("subjectId") }
    val sessions = subjects("sessions", "sessionId"); val tasks = subjects("tasks", "taskId")
    mapOf("helpRequests" to records("helpRequests", LOST).map { q ->
        // A backup gives every question: the ones that lack nothing stay as they are.
        val subject = if (q.id("itemId") != null || q.id("subjectId") != null) null else sessions[q.id("sessionId")] ?: tasks[q.id("taskId")]
        if (subject == null) q else JsonObject(q + ("subjectId" to JsonPrimitive(subject)))
    })
}
