package com.virtuoso.practicejournal.core.domain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// Records as older versions wrote them, brought to what they are now. On their JSON, since the classes no longer have the fields that went; for the database, the backups and the drafts alike.

/** Until 0.6 a session told apart its notes and "What improved?". One text now says how it went, with every character of both. */
fun JsonObject.withOneText(): JsonObject {
    fun text(field: String) = (this[field] as? JsonPrimitive)?.contentOrNull.orEmpty()
    val improved = text("improved"); val notes = text("notes"); val rest = this - "improved"
    return JsonObject(if (improved.isBlank()) rest else rest + ("notes" to JsonPrimitive(if (notes.isBlank()) improved else "$notes\n\n$improved")))
}
