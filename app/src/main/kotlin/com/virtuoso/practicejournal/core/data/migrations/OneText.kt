package com.virtuoso.practicejournal.core.data.migrations

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Until 0.6 a session told apart its notes and "What improved?". One text now says how it went, with every character of both. */
fun JsonObject.withOneText(): JsonObject {
    fun text(field: String) = (this[field] as? JsonPrimitive)?.contentOrNull.orEmpty()
    val improved = text("improved"); val notes = text("notes"); val rest = this - "improved"
    return JsonObject(if (improved.isBlank()) rest else rest + ("notes" to JsonPrimitive(if (notes.isBlank()) improved else "$notes\n\n$improved")))
}
