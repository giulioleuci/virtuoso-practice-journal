package com.virtuoso.practicejournal.core.state

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.Refused

/** A short message above the navigation, with an optional action. */
class Toast(val text: String, val ms: Long?, val action: String?, val over: String?, val onAction: () -> Unit)

/** What the app answers to the musician: short messages, writes that may be refused, deletions that can be taken back. */
class Feedback(private val t: Texts) {
    private val shown = mutableStateListOf<Toast>()
    /** The last three, oldest first. */
    val toasts: List<Toast> get() = shown
    /** Something lies at the bottom of the page: the messages stand above it. */
    var lifted by mutableStateOf(false)
    /** `ms` null keeps it until it is dismissed. `over`: a smaller line above the text. */
    fun toast(text: String, ms: Long? = 4000, action: String? = null, over: String? = null, onAction: () -> Unit = {}) {
        shown.removeAll { it.text == text }
        shown += Toast(text, ms, action, over, onAction)
        if (shown.size > 3) shown.removeAt(0)
    }
    fun dismiss(toast: Toast) { shown -= toast }
    fun clear() = shown.clear()

    /** Runs a write; one that fails leaves everything as it was, says so and answers false. One that succeeds may be told with `done`. */
    fun attempt(failed: String? = null, done: String? = null, write: () -> Unit): Boolean = try { write(); done?.let(::toast); true } catch (e: Exception) {
        Log.w("Virtuoso", e); toast(failed ?: t((e as? Refused)?.message ?: "errors.couldNotSave")); false
    }
    /** Deletes at once and offers to take it back. */
    fun <R> undoable(message: String, remove: () -> R, restore: (R) -> Unit) = attempt { val removed = remove(); toast(message, 6000, t("common.undo")) { attempt { restore(removed) } } }
}

/** The save of a form that closes after it: after a success it does nothing more, so a second tap cannot save twice. */
class SaveOnce(private val feedback: Feedback) {
    private var done = false
    operator fun invoke(message: String? = null, write: () -> Unit): Boolean = !done && feedback.attempt(done = message, write = write).also { done = it }
}
