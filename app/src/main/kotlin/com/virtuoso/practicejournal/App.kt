package com.virtuoso.practicejournal

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Journal
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast

private var current by mutableStateOf<AppGraph?>(null)
/** The one graph of this device; tests put their own in place, and what was read from the last one is read again. */
var graph: AppGraph
    get() = current!!
    set(value) { current = value }

val Context.exports get() = cacheDir.resolve("exports")

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // The files the React Native app wrote, where it wrote them.
        val folder = filesDir.resolve("SQLite").apply { mkdirs() }
        graph = AppGraph(Journal(folder.resolve("virtuoso.db").path), ClipStore(filesDir.resolve("clips")), Storage(folder.resolve("ExpoSQLiteStorage").path))
        // Exports are only for the app they were shared with to read.
        exports.deleteRecursively()
        graph.onFailure = { toast(t("errors.couldNotSave")) }
    }
}
