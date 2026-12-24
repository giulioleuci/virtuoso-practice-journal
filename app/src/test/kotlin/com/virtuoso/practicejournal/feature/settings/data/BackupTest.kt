package com.virtuoso.practicejournal.feature.settings.data

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.marksFromPlan
import com.virtuoso.practicejournal.feature.lessons.domain.lessonsOn
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.settings.domain.Sample
import com.virtuoso.practicejournal.fixture
import com.virtuoso.practicejournal.graph
import java.util.zip.GZIPInputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.*
import org.junit.Test

class BackupTest {
    private fun db() = Bench()
    private fun edited(at: JsonElement, path: List<JsonPrimitive>, value: JsonElement?): JsonElement {
        val key = path[0]; val rest = path.drop(1)
        return if (at is JsonArray) JsonArray(at.flatMapIndexed { i, x -> if (i != key.int) listOf(x) else if (rest.isEmpty()) listOfNotNull(value) else listOf(edited(x, rest, value)) })
        else JsonObject(at.jsonObject.mapNotNull { (k, x) -> if (k != key.content) k to x else if (rest.isEmpty()) value?.let { k to it } else k to edited(x, rest, value) }.toMap())
    }
    private fun JsonElement.fileText(version: Int = 6) = """{"version":$version,"exportedAt":1,"data":$this}"""
    private val recorded = json.parseToJsonElement(GZIPInputStream(javaClass.getResourceAsStream("/validation.json.gz")!!).bufferedReader().readText()).jsonObject
    private val base = recorded.getValue("base")

    @Test fun `a damaged backup is refused whenever the TypeScript app refused it`() {
        val db = db()
        db.graph.backup.import(base.fileText())
        val accepted = recorded.getValue("cases").jsonArray.map { it.jsonArray }.filter { !it[3].jsonPrimitive.boolean }.mapNotNull { (path, value, absent) ->
            // A missing field takes its default, a row planned twice is read once, and the only profile needs no id.
            if (absent.jsonPrimitive.boolean || value == JsonObject(emptyMap()) || "$path" in listOf("""["tasks",0,"plan"]""", """["profile",0,"id"]""")) return@mapNotNull null
            try { db.graph.backup.import(edited(base, path.jsonArray.map { it.jsonPrimitive }, value).fileText()); "$path = ${"$value".take(20)}" } catch (_: Exception) { null }
        }
        assertEquals(listOf("""["recordings",0,"id"] = 0"""), accepted) // written by early versions
        // Whatever was refused, the last good data is still there.
        assertEquals(1, db.journal.library.count())
    }
    @Test fun `every plausible value the TypeScript app accepted still is`() {
        val refused = recorded.getValue("cases").jsonArray.map { it.jsonArray }.filter { it[3].jsonPrimitive.boolean && !it[2].jsonPrimitive.boolean }.mapNotNull { (path, value) ->
            try { db().graph.backup.import(edited(base, path.jsonArray.map { it.jsonPrimitive }, value).fileText()); null } catch (e: Exception) { e.message }
        }
        // Rows are typed here: text in place of a number, unknown choices, impossible dates and names without end are refused.
        assertEquals(emptyList(), refused.filterNot { m -> listOf("Failed to parse", "does not contain element", "should be quoted", "serialized body", "could not be parsed", "Invalid value", "are required", "characters").any { it in m } })
    }

    @Test fun `older versions import and unknown ones do not`() {
        for (version in listOf(4, 5, 6)) db().graph.backup.import(base.fileText(version))
        for (version in listOf(1, 3, 7)) assertFailsWith<IllegalArgumentException> { db().graph.backup.import(base.fileText(version)) }
        for (text in listOf("", "not json", "{}", """{"version":6,"data":{"nonsense":[]}}""")) assertFailsWith<IllegalArgumentException> { db().graph.backup.import(text) }
        val theory = db().apply { graph.backup.import("""{"version":4,"data":{"subjects":[{"id":1,"name":"Harmony","type":"theory","layers":[],"createdAt":1}]}}""") }
        assertEquals(SubjectType.theory.aspects, theory.journal.subjects[1]!!.layers)
    }

    @Test fun `a session on several pieces survives a backup`() {
        val db = db().apply { graph.backup.import(base.fileText()) }
        val other = db.graph.library.saveItem(LibraryItem(subjectId = 1, kind = LibraryKind.study, title = "Other", createdAt = 0), listOf(Segment(label = "B", position = 0)))
        val plan = listOf(1, db.journal.segments.ids("{itemId} = ?", other).single()).map { SegmentEntry(it) }
        db.graph.log.logSession(SessionTarget(subjectId = 1, linkType = TaskLinkType.free, title = "Both", plan = plan), SessionInput("2026-10-18", marksFromPlan(plan).map { it.copy(confidence = 4) }))
        val copy = db().apply { graph.backup.import(db.graph.backup.export()) }
        assertEquals(db.graph.backup.export().substringAfter("data"), copy.graph.backup.export().substringAfter("data"))
    }

    @Test fun `the example journals load on today`() {
        for (sample in Sample.entries) db().apply { graph.backup.loadSample(sample) }.let { db ->
            assertTrue(db.journal.library.count() > 10 && db.journal.subjects.count() > 0)
            if (sample == Sample.piano) assertTrue(db.journal.tasks.active("{date} = ?", db.today).isNotEmpty() && db.journal.sessions.texts("date").last() <= db.today)
        }
    }

    @Test fun `the README journal opens on a day without lessons`() {
        val db = db().apply { graph.backup.import(fixture()) }
        assertEquals(emptyList(), lessonsOn(db.journal.recurrences.rows(), db.today))
        assertTrue(db.journal.tasks.active("{date} = ?", db.today).size > 5)
    }
}
