package com.virtuoso.practicejournal.core.data.migrations

import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

class MigrationsTest {
    private fun merged(notes: String?, improved: String?) = JsonObject(mapOf("id" to JsonPrimitive(1), "notes" to JsonPrimitive(notes), "improved" to JsonPrimitive(improved)).filterValues { it != JsonNull }).withOneText()

    @Test fun `two texts of a session become one, and lose nothing`() {
        val long = " a🎹\n".repeat(400)
        assertEquals("notes\n\nbetter", merged("notes", "better").getValue("notes").jsonPrimitive.content)
        assertEquals("$long\n\n$long", merged(long, long).getValue("notes").jsonPrimitive.content)
        for (none in listOf(null, "", " \n")) { assertEquals(" better ", merged(none, " better ").getValue("notes").jsonPrimitive.content); assertEquals(setOf("id", "notes"), merged("notes", none).keys); assertEquals("notes", merged("notes", none).getValue("notes").jsonPrimitive.content) }
        assertEquals(setOf("id"), merged(null, null).keys)
    }

    private fun reminder(vararg fields: Pair<String, Any?>) = JsonObject((listOf<Pair<String, Any?>>("name" to "A", "reminderTime" to "18:00", "reminderFreq" to "weekdays", "reminderDays" to listOf(1, 2)) + fields).associate { (key, value) ->
        key to when (value) { is Boolean -> JsonPrimitive(value); is Int -> JsonPrimitive(value); is List<*> -> JsonArray(value.map { JsonPrimitive(it as Int) }); else -> JsonPrimitive(value as String) } }).withOneReminder()
    private val alerts = arrayOf("recurringAlertEnabled" to true, "recurringAlertDays" to listOf(0, 6), "alertTime" to "07:30")
    @Test fun `the reminder and the alerts become one reminder`() {
        fun JsonObject.told() = listOf("reminderEnabled", "reminderTasks", "reminderEmptyDays", "missedAlertEnabled", "reminderTime", "reminderFreq", "reminderDays").map { this[it]?.toString()?.replace("\"", "") }
        // Both on: the time and the days are those of the reminder. An absent switch was on.
        assertEquals(listOf("true", null, null, null, "18:00", "weekdays", "[1,2]"), reminder("reminderEnabled" to true, *alerts).told()); assertEquals(listOf(null, null, null, "true", "18:00", "weekdays", "[1,2]"), reminder("missedAlertEnabled" to true, "missedAlertAfter" to 5, *alerts).told())
        // Only alerts: their time and days, and nothing they did not tell.
        val off = "reminderEnabled" to false; assertEquals(listOf("true", "true", "false", null, "07:30", "custom", "[0,6]"), reminder(off, *alerts).told()); assertEquals(listOf("true", "true", "false", "true", "07:30", "custom", "[0,6]"), reminder(off, "missedAlertEnabled" to true, *alerts).told())
        assertEquals(listOf("true", "true", "false", null, "09:00", "daily", "[]"), reminder(off, "recurringAlertEnabled" to true).told())
        assertEquals(listOf("true", "false", "false", "true", "09:00", "daily", "[]"), reminder(off, "missedAlertEnabled" to true, "recurringAlertDays" to listOf(1)).told())
        assertEquals(listOf("false", null, null, "false", "18:00", "weekdays", "[1,2]"), reminder(off, "missedAlertEnabled" to false).told())
        assertEquals("5", reminder("missedAlertEnabled" to true, "missedAlertAfter" to 5)["missedAlertAfter"].toString()); assertEquals(setOf("name", "reminderTime", "reminderFreq", "reminderDays", "reminderEnabled"), reminder(off, "recurringAlertDays" to listOf(1), "alertTime" to "07:30").keys)
    }
    @Test fun `only words of one's own are kept`() {
        fun title(vararg fields: Pair<String, Any?>) = reminder(*fields).also { assertEquals(null, it["reminderCustomBody"] ?: it["reminderPreset"]) }["reminderCustomTitle"]?.jsonPrimitive?.content
        val custom = "reminderPreset" to "custom"; assertEquals("Go", title(custom, "reminderCustomTitle" to " Go ", "reminderCustomBody" to "Now")); assertEquals("Now", title(custom, "reminderCustomTitle" to " ", "reminderCustomBody" to "Now")); assertEquals(null, title(custom))
        assertEquals(null, title("reminderPreset" to "playful", "reminderCustomTitle" to "Go")); assertEquals("true", reminder("reminderIncludeContext" to true)["reminderIncludeContext"].toString())
    }
}
