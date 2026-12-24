package com.virtuoso.practicejournal.data

import androidx.compose.runtime.mutableIntStateOf
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionItem
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceItem
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Technique
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.ui.T
import java.io.File
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer

@OptIn(ExperimentalSerializationApi::class)
val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

/** Spells `{field}` as the indexes do, or SQLite skips them, and lets `IN ?` take a list. */
private fun sql(text: String) = text.replace(Regex("\\{([\\w.]+)\\}"), "(data ->> '\\$.$1')").replace("IN ?", "IN (SELECT value FROM json_each(?))")

private fun SQLiteStatement.bind(args: Array<out Any?>) = args.forEachIndexed { i, arg ->
    when (arg) { null -> bindNull(i + 1); is Int -> bindLong(i + 1, arg.toLong()); is kotlin.collections.Collection<*> -> bindText(i + 1, arg.joinToString(",", "[", "]") { if (it is String) json.encodeToString(it) else "$it" }); else -> bindText(i + 1, "$arg") }
}

private fun <R> SQLiteConnection.query(source: String, args: Array<out Any?>, row: (SQLiteStatement) -> R): List<R> =
    prepare(sql(source)).use { statement -> statement.bind(args); buildList { while (statement.step()) add(row(statement)) } }

private fun openFile(path: String): SQLiteConnection { File(path).parentFile?.mkdirs(); return BundledSQLiteDriver().open(path) }

/**
 * The app's data, in SQLite: one table per kind of record, holding an id and the record as JSON. Calls are synchronous: nothing can slip
 * between the steps of a transaction, and a screen has its data on its first draw. Every read observes its table, so a Compose state
 * derived from reads follows the commits that touch them. The schema is the React Native app's (`user_version` 1): both open the same file.
 *
 * `clips`: the folder of the recordings, files of their own so that backups and data wipes of the tables never see them.
 */
class Db(private val path: String, private val clips: File) {
    /** Told of every write the device refused, so that none is lost in silence. */
    var onFailure: (Throwable) -> Unit = {}
    val tables = mutableListOf<Table<*>>()
    private inline fun <reified T : Row<T>> table(name: String, vararg indexes: String) = Table<T>(this, name, serializer(), indexes.toList()).also(tables::add)

    val subjects = table<Subject>("subjects")
    val techniques = table<Technique>("techniques", "subjectId")
    val library = table<LibraryItem>("library", "subjectId", "kind")
    val segments = table<Segment>("segments", "itemId")
    val tasks = table<Task>("tasks", "date", "itemId", "studyRoutineId", "recurrenceTaskId", "recurrence.kind")
    val sessions = table<Session>("sessions", "taskId", "date", "itemId", "*tempoProgressionIds", "*tempoSegmentIds")
    val recordings = table<Recording>("recordings", "sessionId")
    val helpRequests = table<HelpRequest>("helpRequests", "itemId")
    val recurrences = table<LessonRecurrence>("recurrences")
    val lessons = table<Lesson>("lessons", "date")
    val assignments = table<Assignment>("assignments", "lessonId")
    val collections = table<Collection>("collections")
    val collectionItems = table<CollectionItem>("collectionItems", "collectionId", "itemId")
    val studyRoutines = table<StudyRoutine>("studyRoutines")
    val performances = table<PerformanceEvent>("performances")
    val performanceItems = table<PerformanceItem>("performanceItems", "eventId", "itemId")
    val tempoProgressions = table<TempoProgression>("tempoProgressions", "owner.id")

    /** The one row of the `profile` table; null until the onboarding ends. */
    var profile: Profile?
        get() = read("profile", "SELECT data FROM profile WHERE id = 'me'") { json.decodeFromString<Profile>(it.getText(0)) }.firstOrNull()
        set(value) {
            if (value == null) write("profile", "DELETE FROM profile")
            else write("profile", "INSERT INTO profile (id, data) VALUES ('me', json_remove(?, '$.id')) ON CONFLICT (id) DO UPDATE SET data = excluded.data", json.encodeToString(value))
        }
    fun updateProfile(change: (Profile) -> Profile) { profile?.let { profile = change(it) } }

    /** How many commits have touched each table. */
    private val versions = (tables.map { it.name } + "profile").associateWith { mutableIntStateOf(0) }
    /** Tables written by the transaction under way. */
    private var changed: MutableSet<String>? = null
    private val connection by lazy(LazyThreadSafetyMode.NONE) { open() }

    private fun open() = openFile(path).apply {
        execSQL("PRAGMA journal_mode = WAL")
        // FULL: a save is on the disk, not in a cache, by the time it returns.
        execSQL("PRAGMA synchronous = FULL")
        if (query("PRAGMA user_version", emptyArray()) { it.getInt(0) }.first() < 1) atomically {
            execSQL("CREATE TABLE profile (id TEXT PRIMARY KEY, data TEXT NOT NULL)")
            for (table in tables) table.schema.forEach { execSQL(it) }
            CONSTRAINTS.forEach { execSQL(sql(it)) }
            RESULTS.forEach { execSQL(it) }
            adoptRows()
            execSQL("PRAGMA user_version = 1")
        }
    }
    fun close() = connection.close()

    internal fun <R> read(table: String, source: String, vararg args: Any?, row: (SQLiteStatement) -> R): List<R> { versions.getValue(table).intValue; return connection.query(source, args, row) }

    /** Runs one writing statement; returns the id of the last row added. */
    internal fun write(table: String, source: String, vararg args: Any?): Int = transaction {
        changed!! += table
        reporting { connection.query(source, args) {}; connection.query("SELECT last_insert_rowid()", emptyArray()) { it.getInt(0) }.first() }
    }

    /** All of `body` is saved, or none of it; inside another transaction it is part of that one. Never catch an error inside and carry on: what was written before it would be kept. */
    fun <T> transaction(body: () -> T): T {
        if (changed != null) return body()
        val touched = mutableSetOf<String>().also { changed = it }
        val result = try { connection.atomically(::reporting, body) } finally { changed = null }
        touched.forEach { versions.getValue(it).intValue++ }
        return result
    }
    private fun <T> reporting(statement: () -> T): T = try { statement() } catch (e: Exception) { onFailure(e); throw e }

    fun clip(uid: String) = File(clips, "$uid.m4a")
    fun discardClips(uids: List<String>) = uids.forEach { clip(it).delete() }

    /** Erases every record and recording. */
    fun wipe() { transaction { clear() }; clips.deleteRecursively() }
    internal fun clear() { profile = null; tables.forEach { it.clear() } }
}

private fun <T> SQLiteConnection.atomically(run: (() -> Unit) -> Unit = { it() }, body: () -> T): T {
    run { execSQL("BEGIN IMMEDIATE") }
    return try { body().also { run { execSQL("COMMIT") } } } catch (e: Throwable) { try { execSQL("ROLLBACK") } catch (_: Exception) {} /* SQLite had already rolled back */; throw e }
}

private val CONSTRAINTS = listOf(
    """CREATE UNIQUE INDEX "recordings.uid" ON recordings ({uid})""", """CREATE UNIQUE INDEX "tempoProgressions.context" ON tempoProgressions ({owner.kind}, {owner.id}, {contextKey})""",
)

/** Every result of every session, by the subtask it is of with what it holds (`subtask`), and by its ratings and way of studying (`detail`): finds the newest of each without opening years of sessions. Kept by triggers. */
private const val ADD_RESULTS = """INSERT INTO sessions_results SELECT new.data ->> '$.itemId',
  json_array(value ->> '$.segmentId', value ->> '$.with', value ->> '$.assisted', value ->> '$.bpm' IS NULL, value ->> '$.confidence' IS NULL, value ->> '$.relaxation' IS NULL),
  json_array(value ->> '$.noteVal', value ->> '$.confidence', value ->> '$.relaxation', value ->> '$.layers', value ->> '$.techniques'),
  (new.data ->> '$.date') || printf('%015d%015d', new.data ->> '$.createdAt', new.id), new.id FROM json_each(new.data, '$.marks');"""
private const val DROP_RESULTS = "DELETE FROM sessions_results WHERE id = old.id;"
private val RESULTS = listOf(
    "CREATE TABLE sessions_results (itemId, subtask, detail, moment, id)", """CREATE INDEX "sessions_results.item" ON sessions_results (itemId, subtask, detail, moment, id)""",
    """CREATE INDEX "sessions_results.id" ON sessions_results (id)""",
) + triggers("sessions", "sessions_results", ADD_RESULTS, DROP_RESULTS)

private fun triggers(table: String, links: String, add: String, drop: String) = listOf(
    "CREATE TRIGGER ${links}_insert AFTER INSERT ON $table BEGIN $add END", "CREATE TRIGGER ${links}_update AFTER UPDATE ON $table BEGIN $drop $add END", "CREATE TRIGGER ${links}_delete AFTER DELETE ON $table BEGIN $drop END",
)

/** Until version 1 all records shared one table, `rows`, with the last id of each kind in `meta`. */
private fun SQLiteConnection.adoptRows() {
    if (query("SELECT 1 FROM sqlite_schema WHERE name = 'rows'", emptyArray()) {}.isEmpty()) return
    for (table in query("SELECT name FROM sqlite_schema WHERE type = 'table' AND sql LIKE '%data TEXT NOT NULL%'", emptyArray()) { it.getText(0) }) {
        execSQL("INSERT INTO $table (id, data) SELECT key ->> '$', json_remove(value, '$.id') FROM rows WHERE store = '$table'")
        execSQL("DELETE FROM sqlite_sequence WHERE name = '$table'")
        execSQL("INSERT INTO sqlite_sequence (name, seq) SELECT '$table', CAST(value AS INTEGER) FROM meta WHERE name = 'next:$table'")
    }
    execSQL("DROP TABLE rows"); execSQL("DROP TABLE meta")
}

/** One kind of record. In the conditions `{field}` is a field of the record and `IN ?` takes a list. `indexes`: the fields searched by; a `*` marks a list, found by any of its values with [holding]. */
class Table<T : Row<T>> internal constructor(private val db: Db, val name: String, private val serializer: KSerializer<T>, indexes: List<String>) {
    private val list = ListSerializer(serializer)
    internal val schema = listOf("CREATE TABLE $name (id INTEGER PRIMARY KEY AUTOINCREMENT, data TEXT NOT NULL)") + indexes.flatMap { index ->
        if (!index.startsWith("*")) return@flatMap listOf(sql("CREATE INDEX \"$name.$index\" ON $name ({$index})"))
        // A list gets a table of its own, which triggers keep in step with the record.
        val field = index.drop(1); val links = "${name}_$field"
        listOf("CREATE TABLE $links (key, id INTEGER, PRIMARY KEY (key, id)) WITHOUT ROWID", "CREATE INDEX \"$links.id\" ON $links (id)") +
            triggers(name, links, "INSERT INTO $links SELECT DISTINCT value, new.id FROM json_each(new.data, '$.$field');", "DELETE FROM $links WHERE id = old.id;")
    }

    private fun <R> select(columns: String, where: String, args: Array<out Any?>, row: (SQLiteStatement) -> R) = db.read(name, "SELECT $columns FROM $name WHERE $where", *args, row = row)
    fun rows(where: String = "true", vararg args: Any?, order: String = "id"): List<T> = select("id, data", "$where ORDER BY $order", args) { json.decodeFromString(serializer, it.getText(1)).withId(it.getInt(0)) }
    /** The rows not deleted softly. */
    fun active(where: String = "true", vararg args: Any?, order: String = "id"): List<T> = rows("($where) AND {deletedAt} IS NULL", *args, order = order)
    fun holding(field: String, ids: List<Int>): List<T> = if (ids.isEmpty()) emptyList() else rows("id IN (SELECT id FROM ${name}_$field WHERE key IN ?)", ids)
    operator fun get(id: Int?): T? = if (id == null) null else rows("id = ?", id).firstOrNull()
    operator fun get(ids: Iterable<Int>): List<T> = ids.toSet().let { if (it.isEmpty()) emptyList() else rows("id IN ?", it) }
    fun ids(where: String = "true", vararg args: Any?): List<Int> = select("id", "$where ORDER BY id", args) { it.getInt(0) }
    /** The different values of a field, in order; read from the index alone. */
    fun texts(field: String, where: String = "true", vararg args: Any?): List<String> = select("DISTINCT {$field}", "$where ORDER BY 1", args) { it.getText(0) }
    fun ints(field: String, where: String = "true", vararg args: Any?): Set<Int> = select("DISTINCT {$field}", "($where) AND {$field} IS NOT NULL", args) { it.getInt(0) }.toSet()
    fun count(where: String = "true", vararg args: Any?): Int = select("count(*)", where, args) { it.getInt(0) }.first()

    private fun insert(rows: List<T>, conflict: String): Int = if (rows.isEmpty()) 0 else
        db.write(name, "INSERT INTO $name (id, data) SELECT value ->> '$.id', json_remove(value, '$.id') FROM json_each(?) WHERE true $conflict", json.encodeToString(list, rows))
    /** Saves new rows; an id already in use is an error. */
    fun addAll(rows: List<T>) { insert(rows, "") }
    fun add(row: T): Int = insert(listOf(row), "").let { if (row.id != 0) row.id else it }
    /** Saves rows, replacing the ones with their ids. */
    fun putAll(rows: List<T>) { insert(rows, SAVE) }
    fun put(row: T): Int = insert(listOf(row), SAVE).let { if (row.id != 0) row.id else it }
    /** Returns whether the row is there. */
    fun update(id: Int, change: (T) -> T): Boolean = updateAll(listOf(id), change) > 0
    fun updateAll(ids: List<Int>, change: (T) -> T): Int = get(ids).also { rows -> putAll(rows.map { change(it).withId(it.id) }) }.size
    fun delete(id: Int) = deleteAll(listOf(id))
    fun deleteAll(ids: List<Int>) { if (ids.isNotEmpty()) db.write(name, "DELETE FROM $name WHERE id IN ?", ids) }
    fun deleteWhere(where: String, vararg args: Any?) { db.write(name, "DELETE FROM $name WHERE $where", *args) }
    internal fun clear() = deleteWhere("true")
    internal fun export(): String = json.encodeToString(list, rows())
    internal fun parse(rows: List<JsonObject>): List<T> = json.decodeFromJsonElement(list, JsonArray(rows))
}
private const val SAVE = "ON CONFLICT (id) DO UPDATE SET data = excluded.data"

/** The sessions, before a day, that hold the newest result of each subtask (or of each `subtask, detail`): what looks for the latest results finds in these few what it would in years of them. */
internal fun Db.newestSessions(clause: String, vararg args: Any?, before: String = "\uffff", each: String = "subtask"): List<Session> =
    sessions.rows("id IN (SELECT id FROM (SELECT id, max(moment) FROM sessions_results WHERE $clause AND moment < ? GROUP BY $each))", *args, before)
internal const val OF_ITEM = "itemId = ?"
internal const val OF_TASK = "id IN (SELECT id FROM sessions WHERE {taskId} = ?)"
internal const val OF_SECTIONS = "id IN (SELECT id FROM sessions_tempoSegmentIds WHERE key IN ?)"

/** Small values kept between launches (drafts, the live lesson, choices of a screen): the same table the React Native app used. */
class Storage(path: String) {
    private val connection by lazy(LazyThreadSafetyMode.NONE) { openFile(path).apply { execSQL("CREATE TABLE IF NOT EXISTS storage (key TEXT PRIMARY KEY NOT NULL, value TEXT)") } }
    operator fun get(key: String): String? = connection.query("SELECT value FROM storage WHERE key = ?", arrayOf<Any?>(key)) { it.getText(0) }.firstOrNull()
    operator fun set(key: String, value: String?) {
        if (value == null) connection.query("DELETE FROM storage WHERE key = ?", arrayOf<Any?>(key)) {}
        else connection.query("INSERT INTO storage (key, value) VALUES (?, ?) ON CONFLICT (key) DO UPDATE SET value = excluded.value", arrayOf<Any?>(key, value)) {}
    }
    fun keys(prefix: String): List<String> = connection.query("SELECT key FROM storage WHERE substr(key, 1, ?) = ?", arrayOf<Any?>(prefix.length, prefix)) { it.getText(0) }
}
