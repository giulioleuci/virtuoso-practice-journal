package com.virtuoso.practicejournal.core.domain

import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

class ConversionsTest {
    private fun merged(notes: String?, improved: String?) = JsonObject(mapOf("id" to JsonPrimitive(1), "notes" to JsonPrimitive(notes), "improved" to JsonPrimitive(improved)).filterValues { it != JsonNull }).withOneText()

    @Test fun `two texts of a session become one, and lose nothing`() {
        val long = " a🎹\n".repeat(400)
        assertEquals("notes\n\nbetter", merged("notes", "better").getValue("notes").jsonPrimitive.content)
        assertEquals("$long\n\n$long", merged(long, long).getValue("notes").jsonPrimitive.content)
        for (none in listOf(null, "", " \n")) { assertEquals(" better ", merged(none, " better ").getValue("notes").jsonPrimitive.content); assertEquals(setOf("id", "notes"), merged("notes", none).keys); assertEquals("notes", merged("notes", none).getValue("notes").jsonPrimitive.content) }
        assertEquals(setOf("id"), merged(null, null).keys)
    }
}
