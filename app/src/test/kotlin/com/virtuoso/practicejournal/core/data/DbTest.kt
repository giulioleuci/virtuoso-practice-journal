package com.virtuoso.practicejournal.core.data

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.virtuoso.practicejournal.core.data.migrations.rewrite
import com.virtuoso.practicejournal.core.data.migrations.withOneText
import com.virtuoso.practicejournal.core.data.migrations.withSeries
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.feature.settings.data.Backup
import com.virtuoso.practicejournal.fixture
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DbTest {
    @get:Rule val folder = TemporaryFolder()
    private fun open(file: File) = Journal(file.path)
    private fun schema(file: File): List<String> = BundledSQLiteDriver().open(file.path).run {
        val rows = prepare("SELECT name, sql FROM sqlite_schema WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%'").run { buildList { while (step()) add(getText(0) + ": " + getText(1).replace(Regex("[\\s()]+"), " ").replace(" ,", ",").trim()) }.also { close() } }
        close(); rows.sorted()
    }
    private val piano = Subject(name = "Piano", type = SubjectType.instrument, createdAt = 1)

    @Test fun `opens the database the React Native app left behind`() {
        val file = folder.root.resolve("virtuoso.db").apply { writeBytes(DbTest::class.java.getResourceAsStream("/react-native.db.gz")!!.let(::GZIPInputStream).readBytes()) }
        val journal = open(file)
        assertTrue(journal.profile.value!!.onboarded)
        assertTrue(journal.library.count() > 5 && journal.sessions.count() > 5)
        for (table in journal.db.tables) assertEquals(table.count(), table.rows().size)
        val before = journal.subjects.ids().max(); assertTrue(journal.subjects.add(piano) > before)
        Backup(journal, ClipStore(folder.root), Clock()).run { import(export()) }
        // A database made here is the same, so what is written now does not depend on where the journal started.
        val fresh = folder.root.resolve("fresh.db"); open(fresh).subjects.count()
        assertEquals(emptyList(), schema(file) - schema(fresh).toSet()); assertEquals(emptyList(), schema(fresh) - schema(file).toSet())
    }

    @Test fun `moves the data of the versions that kept every record in one table`() {
        val file = folder.root.resolve("old.db")
        BundledSQLiteDriver().open(file.path).run {
            execSQL("CREATE TABLE rows (store TEXT, key TEXT, value TEXT NOT NULL, PRIMARY KEY (store, key))"); execSQL("CREATE TABLE meta (name TEXT PRIMARY KEY, value TEXT)")
            execSQL("""INSERT INTO rows VALUES ('subjects', '10', '{"id":10,"name":"Piano","type":"instrument","createdAt":1}'), ('subjects', '9', '{"id":9,"name":"Cello","type":"instrument","createdAt":1}')""")
            execSQL("""INSERT INTO rows VALUES ('profile', '"me"', '{"id":"me","name":"Ada","lang":"en","reminderTime":"18:00","reminderFreq":"daily","onboarded":true,"createdAt":1}'), ('sessions', '4', '{"id":4,"date":"2026-01-01","marks":[],"tempoSegmentIds":[7],"createdAt":1}')""")
            execSQL("INSERT INTO meta VALUES ('schema', '{}'), ('next:subjects', '12')"); close()
        }
        val journal = open(file)
        assertEquals("Ada", journal.profile.value?.name)
        assertEquals(listOf(9 to "Cello", 10 to "Piano"), journal.subjects.rows().map { it.id to it.name })
        assertEquals(listOf(4), journal.sessions.holding("tempoSegmentIds", listOf(7)).map { it.id })
        assertEquals(13, journal.subjects.add(piano))
    }

    @Test fun `the two texts of a session become one the first time an old journal is opened`() {
        val file = folder.root.resolve("one.db"); val backup = Backup(open(file), ClipStore(folder.root), Clock()).apply { import(fixture()) }
        fun <R> raw(body: SQLiteConnection.() -> R) = BundledSQLiteDriver().open(file.path).run { body().also { close() } }
        fun SQLiteConnection.all(source: String) = prepare(source).run { buildList { while (step()) add((0 until getColumnCount()).joinToString("|") { if (isNull(it)) "" else getText(it) }) }.also { close() } }
        val derived = listOf("sessions_results", "sessions_tempoSegmentIds", "sessions_tempoProgressionIds").map { "SELECT * FROM $it" }
        val texts = backup.export().let { json.parseToJsonElement(it).jsonObject.getValue("data").jsonObject.getValue("sessions").jsonArray.map { s -> s.jsonObject["notes"]?.jsonPrimitive?.content } }
        raw { execSQL("PRAGMA user_version = 1"); execSQL("UPDATE profile SET data = json_set(data, '$.reminderEnabled', json('false'), '$.recurringAlertEnabled', json('true'), '$.alertTime', '07:30')"); execSQL("UPDATE sessions SET data = json_set(data, '$.improved', 'Better ' || id || char(10) || '🎹') WHERE id % 2 = 0") }
        val before = raw { derived.map { all(it).sorted() } }; val old = raw { all("SELECT id, data ->> '$.notes', data ->> '$.improved' FROM sessions ORDER BY id") }

        // A failure halfway leaves the file as it was.
        val broken = Db(file.path, steps = listOf(rewrite("sessions", "{improved} IS NOT NULL") { it.withOneText().also { s -> check("Better 1" !in "${s["notes"]}") } })).apply { table<Session>("sessions") }
        assertFailsWith<IllegalStateException> { broken.tables.first().count() }; assertEquals(listOf("1"), raw { all("PRAGMA user_version") }); assertEquals(old, raw { all("SELECT id, data ->> '$.notes', data ->> '$.improved' FROM sessions ORDER BY id") })

        val sessions = open(file).sessions.rows(); assertEquals(texts.size, sessions.size); assertEquals(listOf("5"), raw { all("PRAGMA user_version") })
        sessions.forEachIndexed { i, s -> val better = "Better ${s.id}\n🎹".takeIf { s.id % 2 == 0 }; assertEquals(listOfNotNull(texts[i], better).joinToString("\n\n").ifEmpty { null }, s.notes) }
        assertEquals(before, raw { derived.map { all(it).sorted() } })
        assertEquals(emptyList(), raw { all("SELECT id FROM sessions WHERE data ->> '$.improved' IS NOT NULL") })
        open(file).profile.value!!.let { assertEquals(listOf(true, "07:30", false), listOf(it.reminderEnabled, it.reminderTime, it.reminderEmptyDays)) }
    }

    @Test fun `a series held by its first task gets a record of its own`() {
        fun task(id: Int, date: String, more: String = "") = """{"id":$id,"date":"$date","subjectId":1,"linkType":"free","title":"Scales","plan":[{"bpm":60,"layers":[],"techniques":[]}],"done":false,"createdAt":1$more}"""
        fun held(more: String = "") = ""","recurrence":{"kind":"interval","everyXDays":1,"startDate":"2026-01-01"$more},"materializedUntil":"2026-01-03""""
        fun converted(vararg tasks: String) = withSeries(tasks.map { json.parseToJsonElement(it).jsonObject }, emptyList(), "2026-01-02").let { all -> all.getValue("tasks").map { json.decodeFromJsonElement<Task>(it) } to all.getValue("series").map { json.decodeFromJsonElement<Series>(it) } }
        val gone = ""","deletedAt":5"""; val of7 = ""","recurrenceTaskId":7"""

        val (tasks, series) = converted(
            task(7, "2026-01-01", held() + ""","tempoRuleRevision":2,"skipWindow":9,"seriesRepetitions":[{"methods":["slow"]}]"""), task(8, "2026-01-02", of7).replace("Scales", "Thirds").replace("60", "72"),
            task(9, "2026-01-03", """$of7,"customized":true""").replace("Scales", "By hand"), task(10, "2026-01-02"),
        )
        assertEquals(listOf(7, 7, 7, null), tasks.map { it.seriesId }); assertEquals(listOf("Scales", "Thirds", "By hand", "Scales"), tasks.map { it.title })
        // It goes on as its last day not edited by hand, with the methods chosen for the days to come.
        series.single().run { assertEquals(listOf<Any?>(7, "Thirds", 72, listOf("slow"), 2, 9, "2026-01-03", "2026-01-01", null), listOf(id, title, plan.single().bpm, plan.single().methods, tempoRuleRevision, skipWindow, materializedUntil, rule.startDate, deletedAt)) }

        // The first task deleted: alive with a day ahead or in a pause, over with only days gone by, deleted with none.
        fun state(vararg tasks: String) = converted(*tasks).second.single().run { rule.endDate to deletedAt }
        assertEquals(null to null, state(task(7, "2026-01-01", held() + gone), task(8, "2026-01-03", of7)))
        assertEquals(null to null, state(task(7, "2026-01-01", held(""","pauses":[{"from":"2026-01-01","to":"2026-02-01"}]""") + gone)))
        assertEquals("2026-01-01" to null, state(task(7, "2025-12-31", held() + gone), task(8, "2026-01-01", of7)))
        assertEquals(null to 5L, state(task(7, "2026-01-01", held() + gone), task(8, "2026-01-03", of7 + gone)))
    }

    @Test fun `an old journal opens with its series`() {
        val file = folder.root.resolve("series.db"); open(file).db.tables.first().count()
        fun raw(vararg sql: String) = BundledSQLiteDriver().open(file.path).run { sql.forEach { execSQL(it) }; close() }
        raw("DROP TABLE series", """DROP INDEX "tasks.seriesId"""", """CREATE INDEX "tasks.recurrenceTaskId" ON tasks (data ->> '$.recurrenceTaskId')""",
            """INSERT INTO tasks VALUES (3, '{"date":"2026-01-01","subjectId":1,"title":"A","plan":[],"recurrence":{"kind":"interval","everyXDays":1,"startDate":"2026-01-01"},"materializedUntil":"2026-01-02"}'), (4, '{"date":"2026-01-02","subjectId":1,"title":"A","plan":[],"recurrenceTaskId":3}'), (5, '{"date":"2026-01-02","subjectId":1,"title":"B","plan":[]}')""", "INSERT INTO assignments VALUES (1, '{\"lessonId\":1,\"text\":\"A\",\"taskIds\":[3,5],\"createdAt\":1}')", "PRAGMA user_version = 3")
        val journal = open(file); assertEquals(listOf(3 to "A"), journal.series.active().map { it.id to it.title }); assertEquals(listOf(3, 3, null), journal.tasks.rows().map { it.seriesId }); assertEquals(listOf(3, 4), journal.tasks.ids("{seriesId} = ?", 3))
        assertEquals(listOf(5) to listOf(3), journal.assignments[1]!!.run { taskIds to seriesIds })
    }

    @Test fun `an old question on no material takes the subject of its session, or of its task`() {
        val file = folder.root.resolve("questions.db"); open(file).db.tables.first().count()
        BundledSQLiteDriver().open(file.path).run {
            execSQL("""INSERT INTO sessions VALUES (1, '{"date":"2026-01-01","subjectId":7,"marks":[],"createdAt":1}')"""); execSQL("""INSERT INTO tasks VALUES (2, '{"date":"2026-01-01","subjectId":8,"title":"A","plan":[]}')""")
            // Of a session, of one deleted since, of neither, on a material, with its subject already.
            listOf(""""sessionId":1,"taskId":2""", """"sessionId":9,"taskId":2""", """"sessionId":9""", """"sessionId":1,"itemId":3""", """"sessionId":1,"subjectId":6""").forEach { execSQL("INSERT INTO helpRequests (data) VALUES ('{$it,\"question\":\"Why?\",\"resolved\":false,\"createdAt\":1}')") }
            execSQL("PRAGMA user_version = 4"); close()
        }
        assertEquals(listOf(7, 8, null, null, 6), open(file).helpRequests.rows().map { it.subjectId })
    }

    @Test fun `a transaction is saved whole or not at all`() {
        val journal = open(folder.root.resolve("a.db")); var failures = 0; journal.db.onFailure = { failures++ }
        assertFailsWith<IllegalStateException> { journal.db.transaction { journal.subjects.add(piano); journal.db.transaction { error("no") } } }
        assertEquals(0, journal.subjects.count()); assertEquals(0, failures)
        val id = journal.subjects.add(piano)
        assertFailsWith<Exception> { journal.subjects.add(piano.copy(id = id)) }
        assertEquals(1, failures)
        assertEquals(id + 1, journal.subjects.add(piano))
    }

    @Test fun `a live read follows the tables it used and no other`() {
        val journal = open(folder.root.resolve("b.db")); var reads = 0
        val names by derivedStateOf { reads++; journal.subjects.rows().map { it.name } }
        assertEquals(emptyList(), names)
        journal.collections.add(com.virtuoso.practicejournal.core.domain.Collection(name = "C", kind = CollectionKind.manual)); Snapshot.sendApplyNotifications()
        assertEquals(emptyList(), names); assertEquals(1, reads)
        journal.subjects.add(piano)
        assertEquals(listOf("Piano"), names); assertEquals(2, reads)
    }

    @Test fun `storage keeps small values between launches`() {
        val path = folder.root.resolve("ExpoSQLiteStorage").path
        Storage(path).apply { set("draft:1", "a"); set("draft:2", "b"); set("other", "c"); set("draft:1", "z"); set("draft:2", null) }
        Storage(path).apply { assertEquals("z", get("draft:1")); assertNull(get("draft:2")); assertEquals(listOf("draft:1"), keys("draft:")); clear("draft:"); assertEquals(listOf("other"), keys("")) }
    }

    @Test fun `wiping erases records and recordings`() {
        val journal = open(folder.root.resolve("c.db")); journal.subjects.add(piano); val clips = ClipStore(folder.root.resolve("clips"))
        val audio = clips.file("x").apply { parentFile!!.mkdirs(); writeText("audio") }
        Backup(journal, clips, Clock()).wipe()
        assertEquals(0, journal.subjects.count()); assertFalse(audio.exists())
    }
}
