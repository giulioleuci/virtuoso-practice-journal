package com.virtuoso.practicejournal.feature.lessons.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.feature.lessons.domain.LessonAddress

/** The lesson being taken, kept on the device: which one, and the texts not sent yet. */
class LiveLesson(private val storage: Storage) {
    private var version by mutableIntStateOf(0)
    var address: LessonAddress?
        get() { version; return storage[POINTER]?.let(LessonAddress::of) }
        set(value) = store(POINTER, value?.text)
    fun draft(scope: String): String { version; return storage[TEXT + scope].orEmpty() }
    fun write(scope: String, text: String) = store(TEXT + scope, text.takeIf { it.isNotBlank() })
    /** Ends the lesson and drops its unsent texts. */
    fun clear() { storage.keys(TEXT).forEach { store(it, null) }; address = null }
    /** On a full device what is being typed stays on screen only. */
    private fun store(key: String, value: String?) { try { storage[key] = value } catch (e: Exception) { android.util.Log.w("Virtuoso", e) }; version++ }
    private companion object { const val POINTER = "virtuoso-lesson-live"; const val TEXT = "virtuoso-lesson-draft-" }
}
