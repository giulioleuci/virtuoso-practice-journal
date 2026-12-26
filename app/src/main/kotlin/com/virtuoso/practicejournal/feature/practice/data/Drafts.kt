package com.virtuoso.practicejournal.feature.practice.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.data.migrations.withOneText
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.feature.practice.domain.SessionDraft
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

/** The scope of a session of no task. */
const val FREE = "free"
private const val DRAFT = "virtuoso-session-"
private const val OLD_MARKS = "virtuoso-marks-"
private const val WIDGET = "virtuoso-widget-task"

/** The sessions being written, one per `scope`, kept on the device until they are saved or discarded. Whoever shows one follows it: the page and the widget write the same. */
class Drafts(private val storage: Storage) {
    private var version by mutableIntStateOf(0)
    /** The ones written since the launch, also when the device refused to store them. */
    private val kept = mutableMapOf<String, SessionDraft>()
    private val ends = mutableMapOf<String, Int>()
    private inline fun <reified T> read(key: String, change: (JsonElement) -> JsonElement = { it }): T? = try { storage[key]?.let { json.decodeFromJsonElement<T>(change(json.parseToJsonElement(it))) } } catch (_: IllegalArgumentException) { null }
    operator fun get(scope: String): SessionDraft? { version; return kept[scope] ?: read(DRAFT + scope) { it.jsonObject.withOneText() } }
    operator fun set(scope: String, draft: SessionDraft?) {
        if (draft != null) kept[scope] = draft else { kept -= scope; ends[scope] = ended(scope) + 1 }
        version++; storage[DRAFT + scope] = draft?.let { json.encodeToString(it) }
    }
    /** How many drafts of this scope were saved or discarded: whoever still holds one of them has nothing left to write. */
    fun ended(scope: String): Int { version; return ends[scope] ?: 0 }
    /** The task practiced in the widget. */
    var inWidget: Int?
        get() { version; return storage[WIDGET]?.toIntOrNull() }
        set(value) { storage[WIDGET] = value?.toString(); version++ }
    /** Ratings used to be drafted on their own, a key per task: still read once, dropped with the draft. */
    fun oldMarks(taskId: Int): List<SegmentMark>? = read(OLD_MARKS + taskId)
    fun dropOldMarks(taskId: Int) { storage[OLD_MARKS + taskId] = null }
    private val scopes get() = (storage.keys(DRAFT).map { it.removePrefix(DRAFT) } + kept.keys).distinct()
    /** The tasks with a session being written. */
    fun tasks(): Set<Int> { version; return scopes.mapNotNull { it.toIntOrNull() }.toSet() }
    fun clear() { scopes.forEach { this[it] = null }; storage.keys(OLD_MARKS).forEach { storage[it] = null }; inWidget = null }
}
