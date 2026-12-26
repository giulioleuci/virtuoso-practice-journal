package com.virtuoso.practicejournal.core.data

import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.json
import java.io.File
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.serializer

/** Spells `{field}` as the indexes do, or SQLite skips them, and lets `IN ?` take a list. */
private val FIELD = Regex("\\{([\\w.]+)\\}")
private fun sql(text: String) = text.replace(FIELD, "(data ->> '\\$.$1')").replace("IN ?", "IN (SELECT value FROM json_each(?))")

private fun SQLiteStatement.bind(args: Array<out Any?>) = args.forEachIndexed { i, arg ->
    when (arg) { null -> bindNull(i + 1); is Int -> bindLong(i + 1, arg.toLong()); is kotlin.collections.Collection<*> -> bindText(i + 1, arg.joinToString(",", "[", "]") { if (it is String) json.encodeToString(it) else "$it" }); else -> bindText(i + 1, "$arg") }
}

private fun <R> SQLiteConnection.query(source: String, args: Array<out Any?>, row: (SQLiteStatement) -> R): List<R> =
    prepare(sql(source)).use { statement -> statement.bind(args); buildList { while (statement.step()) add(row(statement)) } }

private fun openFile(path: String): SQLiteConnection { File(path).parentFile?.mkdirs(); return BundledSQLiteDriver().open(path) }

/**
 * Records in SQLite: one table per kind of record, holding an id and the record as JSON. Calls are synchronous: nothing can slip
 * between the steps of a transaction, and a screen has its data on its first draw. Every read observes its table, so a Compose state
 * derived from reads follows the commits that touch them. It knows nothing of what the tables hold: that is the [Journal]'s.
 *
 * `extras`: what the schema has besides its tables (constraints, triggers). `steps`: what the records went through since version 1, one step per version.
 */
class Db(private val path: String, private val extras: List<String> = emptyList(), private val steps: List<Step> = emptyList()) {
    /** Told of every write the device refused, so that none is lost in silence. */
    var onFailure: (Throwable) -> Unit = {}
    val tables = mutableListOf<Table<*>>()
    private val single = mutableListOf<Single<*>>()
    /** How many commits have touched each table. */
    private val versions = mutableMapOf<String, MutableIntState>()
    /** Tables written by the transaction under way. */
    private var changed: MutableSet<String>? = null
    private val connection by lazy(LazyThreadSafetyMode.NONE) { open() }

    internal inline fun <reified T : Row<T>> table(name: String, vararg indexes: String) = add(Table<T>(this, name, serializer(), indexes.toList()))
    internal inline fun <reified T : Any> single(name: String) = add(Single<T>(this, name, serializer()))
    @PublishedApi internal fun <T : Row<T>> add(table: Table<T>) = table.also { tables += it; versions[it.name] = mutableIntStateOf(0) }
    @PublishedApi internal fun <T : Any> add(row: Single<T>) = row.also { single += it; versions[it.name] = mutableIntStateOf(0) }

    private fun open() = openFile(path).apply {
        execSQL("PRAGMA journal_mode = WAL")
        // FULL: a save is on the disk, not in a cache, by the time it returns.
        execSQL("PRAGMA synchronous = FULL")
        val version = query("PRAGMA user_version", emptyArray()) { it.getInt(0) }.first()
        if (version < 1) atomically {
            (single.map { it.schema } + tables.flatMap { it.schema } + extras.map(::sql)).forEach { execSQL(it) }
            adoptRows()
            execSQL("PRAGMA user_version = 1")
        }
        steps.withIndex().drop(maxOf(0, version - 1)).forEach { (i, step) -> atomically { convert(step); execSQL("PRAGMA user_version = ${i + 2}") } }
    }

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

    /** Erases every record. */
    fun clear() = transaction { single.forEach { it.value = null }; tables.forEach { it.clear() } }
}

private fun <T> SQLiteConnection.atomically(run: (() -> Unit) -> Unit = { it() }, body: () -> T): T {
    run { execSQL("BEGIN IMMEDIATE") }
    return try { body().also { run { execSQL("COMMIT") } } } catch (e: Throwable) { try { execSQL("ROLLBACK") } catch (_: Exception) {} /* SQLite had already rolled back */; throw e }
}

internal fun triggers(table: String, links: String, add: String, drop: String) = listOf(
    "CREATE TRIGGER ${links}_insert AFTER INSERT ON $table BEGIN $add END", "CREATE TRIGGER ${links}_update AFTER UPDATE ON $table BEGIN $drop $add END", "CREATE TRIGGER ${links}_delete AFTER DELETE ON $table BEGIN $drop END",
)

/** Brings a database to its next version: rewrites the records of `table` that match `where`. */
class Step(val table: String, val where: String, val change: (JsonObject) -> JsonObject)
private fun SQLiteConnection.convert(step: Step) {
    val rows = query("SELECT id, data FROM ${step.table} WHERE ${step.where}", emptyArray()) { it.getText(0) to it.getText(1) }
    prepare("UPDATE ${step.table} SET data = ? WHERE id = ?").use { update ->
        for ((id, data) in rows) { update.reset(); update.bindText(1, step.change(json.parseToJsonElement(data).jsonObject).toString()); update.bindText(2, id); update.step() }
    }
}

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
    /** Deletes rows and answers how to put them back. */
    fun take(where: String, vararg args: Any?): () -> Unit { val taken = rows(where, *args); deleteWhere(where, *args); return { putAll(taken) } }
    internal fun clear() = deleteWhere("true")
    internal fun export(): String = json.encodeToString(list, rows())
    internal fun parse(rows: List<JsonObject>): List<T> = json.decodeFromJsonElement(list, JsonArray(rows))
}
private const val SAVE = "ON CONFLICT (id) DO UPDATE SET data = excluded.data"

/** A table of one row, the record `me`; null while there is none. */
class Single<T : Any> internal constructor(private val db: Db, val name: String, private val serializer: KSerializer<T>) {
    internal val schema = "CREATE TABLE $name (id TEXT PRIMARY KEY, data TEXT NOT NULL)"
    var value: T?
        get() = db.read(name, "SELECT data FROM $name WHERE id = 'me'") { json.decodeFromString(serializer, it.getText(0)) }.firstOrNull()
        set(value) {
            if (value == null) db.write(name, "DELETE FROM $name")
            else db.write(name, "INSERT INTO $name (id, data) VALUES ('me', json_remove(?, '$.id')) ON CONFLICT (id) DO UPDATE SET data = excluded.data", json.encodeToString(serializer, value))
        }
}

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
