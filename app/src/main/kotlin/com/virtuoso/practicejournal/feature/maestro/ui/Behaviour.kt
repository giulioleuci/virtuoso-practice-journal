package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.CenterDialog
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.grown
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.maestro.domain.Begin
import com.virtuoso.practicejournal.feature.maestro.domain.Behaviour
import com.virtuoso.practicejournal.feature.maestro.domain.Cut
import com.virtuoso.practicejournal.feature.maestro.domain.Growth
import com.virtuoso.practicejournal.feature.maestro.domain.Length
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_TOLD
import com.virtuoso.practicejournal.feature.maestro.domain.Myself
import com.virtuoso.practicejournal.feature.maestro.domain.Part
import com.virtuoso.practicejournal.feature.maestro.domain.Priority
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.RoutineAim
import com.virtuoso.practicejournal.feature.maestro.domain.RoutineChange
import com.virtuoso.practicejournal.feature.maestro.domain.Spread
import com.virtuoso.practicejournal.feature.maestro.domain.Tone
import com.virtuoso.practicejournal.feature.planning.ui.RowButton

/** How Maestro AI behaves: one folded section for each thing it does, and the set questions. What belongs to a part of the app switched off is not shown. */
@Composable
fun MaestroBehaviourScreen() = Page {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (!models.shown) return@Page Missing(t("maestro.off"), t("nav.settings"), Screen.Settings())
    val b = models.behaviour; val lessons = models.teaches; val stage = models.performs
    Column(Modifier.widthIn(max = 720.dp)) {
        BackLink(t("common.back")) { nav.back(Screen.Maestro) }; PageHeader(t("maestro.how"))
        Txt(t("maestro.how.intro"), T.sm.muted, Modifier.padding(bottom = 16.dp))
        Group("every") {
            Pick("tone", b.tone, named("tone", Tone.entries)) { copy(tone = it) }
            Pick("length", b.length, named("length", Length.entries)) { copy(length = it) }
            Switch("comment", b.comment, t("maestro.how.comment.tip")) { copy(comment = it) }
        }
        Group("advice") {
            if (stage) Switch("performances", b.performances) { copy(performances = it) }
            if (lessons) Switch("homework", b.homework) { copy(homework = it) }
            Switch("skipped", b.skipped) { copy(skipped = it) }
            Txt(t("maestro.how.may"), T.sm, Modifier.padding(top = 16.dp, bottom = 4.dp))
            (ProposalKind.entries - ProposalKind.none).filter { lessons || it != ProposalKind.ask }.forEach { kind -> val words = t("maestro.how.may.$kind")
                SettingRow(words) { Toggle(kind in b.proposals, { on -> models.behave { copy(proposals = if (on) proposals + kind else proposals - kind) } }, words) } }
            Pick("most", b.most, numbers(1, 3, 5)) { copy(most = it) }
            Pick("faster", b.faster, listOf(5, 10, 15).map { it to "+$it%" }) { copy(faster = it) }
            Pick("relaxation", b.relaxation, numbers(2, 3) + (0 to t("maestro.how.never"))) { copy(relaxation = it) }
            Pick("methods", b.methods, listOf(1 to t("maestro.how.methods.one"), 3 to t("maestro.how.methods.three"), 0 to t("maestro.how.noLimit"))) { copy(methods = it) }
            Pick("extra", b.extra, numbers(1, 2)) { copy(extra = it) }
            val priorities = Priority.entries.filter { (stage || it != Priority.performance) && (lessons || it != Priority.homework) }
            Pick("priority", b.priority, named("priority", priorities)) { copy(priority = it) }
            Pick("begin", b.begin, named("begin", Begin.entries), t("maestro.how.begin.tip")) { copy(begin = it) }
            if (lessons) Pick("lessonDays", b.lessonMinutes, listOf(0 to t("maestro.how.noDifference")) + listOf(15, 30, 45, 60).map { it to t("maestro.how.less", "count" to it) }, t("maestro.how.lessonDays.tip")) { copy(lessonMinutes = it) }
        }
        Group("reviews") {
            Part.entries.filter { lessons || it != Part.questions }.forEach { part -> val words = t(if (part == Part.questions) "lessons.questionsForTeacher" else "maestro.review.$part")
                SettingRow(words) { Toggle(part in b.parts, { on -> models.behave { copy(parts = if (on) parts + part else parts - part) } }, words) } }
            Pick("points", b.points, numbers(1, 2, 3, 5) + (0 to t("maestro.how.noLimit"))) { copy(points = it) }
            Txt(t("maestro.how.mostly"), T.sm, Modifier.padding(top = 16.dp, bottom = 4.dp))
            Growth.entries.forEach { what -> CheckBox(what in b.mostly, { on -> models.behave { copy(mostly = if (on) mostly + what else mostly - what) } }, Modifier.fillMaxWidth(), t("maestro.how.growth.$what")) }
            Pick("stopped", b.stopped, numbers(4, 6, 10), t("maestro.how.stopped.tip")) { copy(stopped = it) }
            Switch("stoppedHint", b.hint) { copy(hint = it) }
            if (lessons) Switch("lessons", b.lessonsRead, t("maestro.how.lessons.tip")) { copy(lessonsRead = it) }
        }
        Group("routine") {
            Pick("works", b.works, listOf(0 to t("maestro.how.judges")) + listOf(60, 70, 80, 90).map { it to "$it%" }, t("maestro.how.works.tip")) { copy(works = it) }
            Txt(t("maestro.how.changes"), T.sm, Modifier.padding(top = 16.dp, bottom = 4.dp))
            RoutineChange.entries.forEach { change -> val words = t("maestro.how.change.$change")
                SettingRow(words) { Toggle(change in b.changes, { on -> models.behave { copy(changes = if (on) changes + change else changes - change) } }, words) } }
            Pick("aim", b.aim, named("aim", RoutineAim.entries)) { copy(aim = it) }
        }
        Group("more") {
            if (lessons) Pick("spread", b.spread, named("spread", Spread.entries)) { copy(spread = it) }
            Switch("unasked", b.unasked) { copy(unasked = it) }
            Pick("cut", b.cut, named("cut", Cut.entries)) { copy(cut = it) }
        }
        Group("you") {
            var asked by remember { mutableStateOf<Myself?>(null) }
            Myself.entries.filter { lessons || it != Myself.teacher }.forEach { q -> RowButton(t("maestro.how.q.$q"), b.answers[q]) { asked = q } }
            asked?.let { Answer(it) { asked = null } }
        }
        Btn(t("maestro.how.reset"), modifier = Modifier.padding(top = 24.dp), look = Look.outline, onClick = models::defaults)
    }
}

@Composable
private fun Group(name: String, content: @Composable () -> Unit) = Details(t("maestro.how.part.$name"), style = T.xl2.serif, minHeight = 56.dp) { content() }

@Composable
private fun <V> Pick(name: String, value: V, options: List<Pair<V, String>>, tip: String? = null, set: Behaviour.(V) -> Behaviour) {
    val models = LocalMaestro.current; val words = t("maestro.how.$name")
    SettingRow(words, tip = tip) { Select(value, options, { picked -> models.behave { set(picked) } }, words, Modifier.width(216.dp.grown)) }
}
@Composable
private fun Switch(name: String, on: Boolean, tip: String? = null, set: Behaviour.(Boolean) -> Behaviour) {
    val models = LocalMaestro.current; val words = t("maestro.how.$name")
    SettingRow(words, tip = tip) { Toggle(on, { picked -> models.behave { set(picked) } }, words) }
}
@Composable
private fun <E : Enum<E>> named(name: String, all: List<E>) = all.map { it to t("maestro.how.$name.${it.name}") }
private fun numbers(vararg all: Int) = all.map { it to "$it" }

@Composable
private fun Answer(q: Myself, close: () -> Unit) {
    val models = LocalMaestro.current; var words by remember { mutableStateOf(models.behaviour.answers[q].orEmpty()) }; val title = t("maestro.how.q.$q")
    val keep = { models.behave { copy(answers = words.trim().take(MOST_TOLD).let { if (it.isEmpty()) answers - q else answers + (q to it) }) }; close() }
    CenterDialog(title, close, t("maestro.how.q.hint"), footer = { SaveRow(close, t("common.save"), true, keep) }) { Input(words, { words = it }, title, multiline = true, minHeight = 96.dp, max = MOST_TOLD, autoFocus = true) }
}
