package com.virtuoso.practicejournal.core.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

// Records as older versions wrote them, brought to what they are now. On their JSON, since the classes no longer have the fields that went; for the database, the backups and the drafts alike.

/** Until 0.6 a session told apart its notes and "What improved?". One text now says how it went, with every character of both. */
fun JsonObject.withOneText(): JsonObject {
    fun text(field: String) = (this[field] as? JsonPrimitive)?.contentOrNull.orEmpty()
    val improved = text("improved"); val notes = text("notes"); val rest = this - "improved"
    return JsonObject(if (improved.isBlank()) rest else rest + ("notes" to JsonPrimitive(if (notes.isBlank()) improved else "$notes\n\n$improved")))
}

/** Until 0.6 a profile had a daily reminder with a tone and, at a time of their own, alerts on recurring tasks and on missed days. One reminder a day now tells all of it. */
fun JsonObject.withOneReminder(): JsonObject {
    fun on(field: String) = (this[field] as? JsonPrimitive)?.booleanOrNull
    fun text(field: String) = (this[field] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
    val daily = on("reminderEnabled") != false; val series = on("recurringAlertEnabled") == true; val missed = on("missedAlertEnabled") == true
    val own = if (text("reminderPreset") == "custom") text("reminderCustomTitle").ifEmpty { text("reminderCustomBody") } else ""
    val rest = this - setOf("alertTime", "recurringAlertEnabled", "recurringAlertDays", "reminderPreset", "reminderCustomTitle", "reminderCustomBody") + if (own.isEmpty()) emptyMap() else mapOf("reminderCustomTitle" to JsonPrimitive(own))
    if (daily || !series && !missed) return JsonObject(rest)
    // The reminder was off: it takes the time of the alerts, and tells only what they told.
    val days = (this["recurringAlertDays"] as? JsonArray)?.takeIf { series && it.isNotEmpty() }
    return JsonObject(rest + mapOf("reminderEnabled" to JsonPrimitive(true), "reminderTasks" to JsonPrimitive(series), "reminderEmptyDays" to JsonPrimitive(false), "reminderTime" to JsonPrimitive(text("alertTime").ifEmpty { "09:00" }),
        "reminderFreq" to JsonPrimitive(if (days == null) "daily" else "custom"), "reminderDays" to (days ?: JsonArray(emptyList()))))
}
