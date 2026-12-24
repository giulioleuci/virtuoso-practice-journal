package com.virtuoso.practicejournal.data

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DbTest {
    @get:Rule val folder = TemporaryFolder()
    private fun open(file: File) = Db(file.path, folder.root.resolve("clips"))
    private fun schema(file: File): List<String> = BundledSQLiteDriver().open(file.path).run {
        val rows = prepare("SELECT name, sql FROM sqlite_schema WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%'").run { buildList { while (step()) add(getText(0) + ": " + getText(1).replace(Regex("[\\s()]+"), " ").replace(" ,", ",").trim()) }.also { close() } }
        close(); rows.sorted()
    }
    private val piano = Subject(name = "Piano", type = SubjectType.instrument, createdAt = 1)

    @Test fun `opens the database the React Native app left behind`() {
        val file = folder.root.resolve("virtuoso.db").apply { writeBytes(DbTest::class.java.getResourceAsStream("/react-native.db.gz")!!.let(::GZIPInputStream).readBytes()) }
        val db = open(file)
        assertTrue(db.profile!!.onboarded)
        assertTrue(db.library.count() > 5 && db.sessions.count() > 5)
        for (table in db.tables) assertEquals(table.count(), table.rows().size)
        val before = db.subjects.ids().max(); assertTrue(db.subjects.add(piano) > before)
        db.importBackup(db.exportBackup())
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
        val db = open(file)
        assertEquals("Ada", db.profile?.name)
        assertEquals(listOf(9 to "Cello", 10 to "Piano"), db.subjects.rows().map { it.id to it.name })
        assertEquals(listOf(4), db.sessions.holding("tempoSegmentIds", listOf(7)).map { it.id })
        assertEquals(13, db.subjects.add(piano))
    }

    @Test fun `a transaction is saved whole or not at all`() {
        val db = open(folder.root.resolve("a.db")); var failures = 0; db.onFailure = { failures++ }
        assertFailsWith<IllegalStateException> { db.transaction { db.subjects.add(piano); db.transaction { error("no") } } }
        assertEquals(0, db.subjects.count()); assertEquals(0, failures)
        val id = db.subjects.add(piano)
        assertFailsWith<Exception> { db.subjects.add(piano.copy(id = id)) }
        assertEquals(1, failures)
        assertEquals(id + 1, db.subjects.add(piano))
    }

    @Test fun `a live read follows the tables it used and no other`() {
        val db = open(folder.root.resolve("b.db")); var reads = 0
        val names by derivedStateOf { reads++; db.subjects.rows().map { it.name } }
        assertEquals(emptyList(), names)
        db.collections.add(com.virtuoso.practicejournal.core.domain.Collection(name = "C", kind = CollectionKind.manual)); Snapshot.sendApplyNotifications()
        assertEquals(emptyList(), names); assertEquals(1, reads)
        db.subjects.add(piano)
        assertEquals(listOf("Piano"), names); assertEquals(2, reads)
    }

    @Test fun `storage keeps small values between launches`() {
        val path = folder.root.resolve("ExpoSQLiteStorage").path
        Storage(path).apply { set("draft:1", "a"); set("draft:2", "b"); set("other", "c"); set("draft:1", "z"); set("draft:2", null) }
        Storage(path).apply { assertEquals("z", get("draft:1")); assertNull(get("draft:2")); assertEquals(listOf("draft:1"), keys("draft:")) }
    }

    @Test fun `wiping erases records and recordings`() {
        val db = open(folder.root.resolve("c.db")); db.subjects.add(piano)
        db.clip("x").apply { parentFile!!.mkdirs(); writeText("audio") }
        db.wipe()
        assertEquals(0, db.subjects.count()); assertFalse(db.clip("x").exists())
    }
}
