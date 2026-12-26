package com.virtuoso.practicejournal.core.data.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.virtuoso.practicejournal.core.data.query

/** Until version 1 all records shared one table, `rows`, with the last id of each kind in `meta`. */
internal fun SQLiteConnection.adoptRows() {
    if (query("SELECT 1 FROM sqlite_schema WHERE name = 'rows'", emptyArray()) {}.isEmpty()) return
    for (table in query("SELECT name FROM sqlite_schema WHERE type = 'table' AND sql LIKE '%data TEXT NOT NULL%'", emptyArray()) { it.getText(0) }) {
        execSQL("INSERT INTO $table (id, data) SELECT key ->> '$', json_remove(value, '$.id') FROM rows WHERE store = '$table'")
        execSQL("DELETE FROM sqlite_sequence WHERE name = '$table'")
        execSQL("INSERT INTO sqlite_sequence (name, seq) SELECT '$table', CAST(value AS INTEGER) FROM meta WHERE name = 'next:$table'")
    }
    execSQL("DROP TABLE rows"); execSQL("DROP TABLE meta")
}
