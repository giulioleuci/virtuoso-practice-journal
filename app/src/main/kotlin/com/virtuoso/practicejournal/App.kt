package com.virtuoso.practicejournal

import android.app.Application
import android.content.Context
import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.data.Db
import com.virtuoso.practicejournal.data.LiveLesson
import com.virtuoso.practicejournal.data.Storage

private val journal = mutableStateOf<Db?>(null)
/** The one journal of this device; tests put their own in place, and what was read from the last one is read again. */
var db: Db
    get() = journal.value!!
    set(value) { journal.value = value }
lateinit var storage: Storage
lateinit var liveLesson: LiveLesson

val Context.exports get() = cacheDir.resolve("exports")

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // The files the React Native app wrote, where it wrote them.
        val folder = filesDir.resolve("SQLite").apply { mkdirs() }
        db = Db(folder.resolve("virtuoso.db").path, filesDir.resolve("clips"))
        storage = Storage(folder.resolve("ExpoSQLiteStorage").path)
        liveLesson = LiveLesson(storage)
        // Exports are only for the app they were shared with to read.
        exports.deleteRecursively()
        db.onFailure = { toast(t("errors.couldNotSave")) }
    }
}
