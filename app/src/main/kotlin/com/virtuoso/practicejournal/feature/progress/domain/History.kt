package com.virtuoso.practicejournal.feature.progress.domain

import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.t



// ---------- History ----------

enum class HistoryGrouping { task, day, item, segment }
data class HistoryGroup(val key: String, val label: String, val sub: String?, val sessions: List<Session>, val subjectIds: List<Int>)

/** Sessions of the history page gathered under a heading. A session counts under every section it marked, as on the section's own page. */
fun groupSessions(sessions: List<Session>, by: HistoryGrouping, newestFirst: Boolean, items: Map<Int, LibraryItem>, segments: Map<Int, Segment>, collections: Map<Int, Collection>, t: I18n): List<HistoryGroup> {
    fun headings(s: Session): List<Triple<String, String, String?>> {
        val collection = collections[s.collectionId]
        // A deleted material is no longer among the active items: its snapshot keeps the name.
        val title = items[s.itemId]?.title ?: s.snapshot?.itemTitle
        val material = title ?: collection?.name
        return when (by) {
            HistoryGrouping.day -> listOf(Triple("d:${s.date}", formatDate(s.date, t.lang, DateStyle.weekdayMedium), null))
            HistoryGrouping.task -> listOf(Triple("t:${s.taskId ?: "s${s.id}"}", s.snapshot?.taskTitle ?: t("history.untitled"), material))
            HistoryGrouping.item -> listOf(if (collection != null) Triple("c:${collection.id}", collection.name, t("history.collection")) else Triple("i:${s.itemId ?: "none"}", title ?: t("history.noItem"), null))
            HistoryGrouping.segment -> s.marks.sectionIds().map { id -> Triple("s:$id", s.snapshot?.segments?.find { it.id == "$id" }?.label ?: segments[id]?.label ?: t("history.noSegment"), material) }
                .ifEmpty { listOf(Triple("s:none", t("history.noSegment"), material)) }
        }
    }
    val time = compareBy<Session>({ it.date }, { it.createdAt }).let { if (newestFirst) it.reversed() else it }
    return sessions.flatMap { s -> headings(s).map { it to s } }.groupBy { it.first.first }.map { (key, rows) ->
        // A subtitle names the material only while every session of the group shares it.
        HistoryGroup(key, rows[0].first.second, rows.map { it.first.third }.distinct().singleOrNull(), rows.map { it.second }.sortedWith(time), rows.mapNotNull { it.second.subjectId }.distinct())
        // Either way a group stands where its latest session does.
    }.sortedWith(compareBy(time) { if (newestFirst) it.sessions.first() else it.sessions.last() })
}
