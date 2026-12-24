package com.virtuoso.practicejournal

import android.app.Application
import android.content.Context
import android.os.Handler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Journal
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.ui.exports
import com.virtuoso.practicejournal.feature.widget.followWidget
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.MainScope

/** The app as it runs on this device, with its one graph; a device test puts its own in place before opening a screen. */
class App : Application() {
    lateinit var graph: AppGraph
    override fun onCreate() {
        super.onCreate()
        // The files the React Native app wrote, where it wrote them.
        val folder = filesDir.resolve("SQLite").apply { mkdirs() }
        graph = AppGraph(Journal(folder.resolve("virtuoso.db").path), ClipStore(filesDir.resolve("clips")), Storage(folder.resolve("ExpoSQLiteStorage").path))
        exports.deleteRecursively()
        sendChanges(); followWidget(MainScope())
    }
    /** Tells whoever follows the journal (widget, notification) of its changes also while no screen is there to do it. */
    private fun sendChanges() {
        val due = AtomicBoolean(); val main = Handler(mainLooper)
        Snapshot.registerGlobalWriteObserver { if (due.compareAndSet(false, true)) main.post { due.set(false); Snapshot.sendApplyNotifications() } }
    }
}
/** For what Android starts by itself: activities and receivers. Everything else is given what it needs. */
val Context.graph get() = (applicationContext as App).graph
