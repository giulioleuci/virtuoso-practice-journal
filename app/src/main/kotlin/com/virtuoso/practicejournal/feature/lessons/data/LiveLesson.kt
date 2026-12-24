package com.virtuoso.practicejournal.feature.lessons.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.Storage

/** The lesson being taken: its address, `lesson=`, `recurrence=` or `subject=` with the `date`, and the texts not sent yet. */
class LiveLesson(private val storage: Storage) {
    private var version by mutableIntStateOf(0)
    var address: String?
        get() { version; return storage[POINTER] }
        set(value) = store(POINTER, value)
    fun draft(scope: String): String { version; return storage[TEXT + scope].orEmpty() }
    fun write(scope: String, text: String) = store(TEXT + scope, text.takeIf { it.isNotBlank() })
    /** Ends the lesson and drops its unsent texts. */
    fun clear() { storage.keys(TEXT).forEach { store(it, null) }; address = null }
    /** On a full device what is being typed stays on screen only. */
    private fun store(key: String, value: String?) { try { storage[key] = value } catch (e: Exception) { android.util.Log.w("Virtuoso", e) }; version++ }
    private companion object { const val POINTER = "virtuoso-lesson-live"; const val TEXT = "virtuoso-lesson-draft-" }
}
