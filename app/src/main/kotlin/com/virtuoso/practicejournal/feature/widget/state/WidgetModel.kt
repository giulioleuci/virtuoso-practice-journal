package com.virtuoso.practicejournal.feature.widget.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.clampBpm
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.missingRatings
import com.virtuoso.practicejournal.core.domain.tempoOf
import com.virtuoso.practicejournal.core.domain.using
import com.virtuoso.practicejournal.core.state.Appearance
import com.virtuoso.practicejournal.core.state.MetronomeDesk
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.domain.hasContent
import com.virtuoso.practicejournal.feature.practice.state.PracticeModel
import com.virtuoso.practicejournal.feature.practice.state.PracticeModels
import com.virtuoso.practicejournal.feature.practice.state.draftScope
import com.virtuoso.practicejournal.feature.today.state.TodayModels

/** What can be tapped in the widget; some come with a number: a task, a step, a rating. */
enum class WidgetTap { practice, leave, section, tempo, click, offer, clock, confidence, relaxation, memory, methods, choose, method, save, page, part }

data class WidgetTask(val id: Int, val title: String, val done: Boolean)
/** One section of the task in hand. `clock`: what the clock reads while it is stopped, the instant it started from zero while it is `running`. `outcome`: a small widget shows how it went in place of the metronome. */
data class WidgetPractice(
    val task: Int, val title: String, val section: String?, val at: Int, val count: Int, val studied: Int, val tempo: Tempo?, val clicks: Boolean, val last: Tempo?, val offer: String?, val offerNote: NoteVal?, val on: Boolean,
    val running: Boolean, val clock: Long, val confidence: Int?, val relaxation: Int?, /** Played from memory; null where it is not asked. */ val memory: Boolean?, /** The ratings the section still needs to be saved: those the log page asks for. */ val missing: List<RatingKey>, val asksMethods: Boolean, val assisted: Boolean?, /** The study methods that can be ticked, and whether each is; `choosing`: their list is shown. */ val methods: List<Pair<String, Boolean>>, val choosing: Boolean, val outcome: Boolean, val problem: String?,
)
/** All the widget says: the day, and the practice in its place when there is one. */
data class WidgetView(val t: I18n, val dark: Boolean, val tasks: List<WidgetTask>, val page: Int, val practice: WidgetPractice?)

/** The widget: today's tasks, and one of them practiced and logged without the app in view, on the same draft as practice mode. */
@Stable
class WidgetModel(private val models: PracticeModels, private val today: TodayModels, private val drafts: Drafts, private val tasks: TaskRepository, private val desk: MetronomeDesk, private val appearance: Appearance, private val t: Texts) {
    /** Whether there is one on the home screen: without it nothing is worked out. */
    var placed by mutableStateOf(false)
    private var page by mutableIntStateOf(0)
    private var outcome by mutableStateOf(false)
    private var choosing by mutableStateOf(false)
    private var problem by mutableStateOf<String?>(null)
    private var opened by mutableStateOf<PracticeModel?>(null)
    /** Null once its session was saved or discarded, or its task is gone: from wherever that was done. */
    private val practice by live { opened?.takeIf { !it.draft.gone && tasks[it.task.id]?.let { task -> task.active && task.draftScope == it.draft.scope } == true } }

    val view by live { WidgetView(t.current, appearance.widgetDark, today.list.map { WidgetTask(it.id, it.title, it.done) }, page, practice?.let(::show)) }
    private fun show(p: PracticeModel): WidgetPractice {
        val draft = p.draft.value; val mark = p.mark
        return WidgetPractice(
            p.task.id, p.task.title, p.name, p.at, p.marks.size, p.marks.count { it.hasContent }, Tempo(p.bpm, mark.noteVal ?: NoteVal.quarter).takeIf { !p.skipTempo }, p.setup.click != ClickLevel.none, p.last?.let { tempoOf(it.bpm, it.noteVal ?: NoteVal.quarter) },
            p.offerWords.takeIf { !p.skipTempo }, p.offer?.tempo?.noteVal, desk.plays(p.player.key), p.running, (draft.durationMs ?: 0).let { read -> draft.since?.let { it - read } ?: read },
            mark.confidence, mark.relaxation, p.recall.of(mark), missingRatings(mark), !mark.methods.isNullOrEmpty(), mark.assisted, methodsOf(p), choosing, outcome, problem,
        )
    }
    /** Those planned on the section, the others of its subject and any ticked besides. */
    private fun methodsOf(p: PracticeModel) = p.mark.methods.orEmpty().let { on -> (p.task.plan.entryFor(p.mark)?.methods.orEmpty() + p.methods + on).distinct().map { it to (it in on) } }

    /** Takes up the practice left in the widget when the phone ended the app. */
    fun restore() { if (opened == null) drafts.inWidget?.let { tasks[it] }?.takeIf { it.active && drafts[it.draftScope] != null }?.let { opened = models.practice(it).apply { seed() } } }
    private fun begin(id: Int) {
        val task = tasks[id]?.takeIf { it.active } ?: return
        leave(); drafts.inWidget = id; outcome = false
        opened = models.practice(task).apply { seed(); desk.take(player); count(true) }
    }
    private fun leave() { opened?.let { it.count(false); desk.release(it.player) }; opened = null; drafts.inWidget = null; problem = null; if (choosing) page = 0; choosing = false }

    fun act(tap: WidgetTap, n: Int) {
        if (tap == WidgetTap.page) { page = n; return }
        if (tap == WidgetTap.practice) return begin(n)
        restore(); val p = practice ?: return leave()
        problem = null
        // A click of its own takes the metronome from the page that was left open; the other taps leave it to whoever has it.
        if (tap in listOf(WidgetTap.click, WidgetTap.section, WidgetTap.clock)) desk.take(p.player)
        when (tap) {
            WidgetTap.leave -> leave()
            WidgetTap.section -> p.go((p.at + n).coerceIn(p.marks.indices))
            WidgetTap.tempo -> p.change(p.mark.copy(bpm = clampBpm(p.bpm + n)))
            WidgetTap.click -> p.toggleMetronome()
            WidgetTap.offer -> p.offer?.let(p::accept)
            WidgetTap.clock -> p.toggleClock()
            WidgetTap.confidence -> p.change(p.mark.copy(confidence = n))
            WidgetTap.relaxation -> p.change(p.mark.copy(relaxation = n))
            WidgetTap.memory -> p.change(p.mark.copy(fromMemory = n == 1))
            WidgetTap.methods -> p.change(p.mark.copy(assisted = n == 1))
            WidgetTap.choose -> { choosing = n == 1; page = 0 }
            WidgetTap.method -> methodsOf(p).let { all -> all.getOrNull(n)?.let { (name, on) -> val ticked = p.mark.methods.orEmpty(); p.change(p.mark.using(if (on) ticked - name else ticked + name)) } }
            WidgetTap.part -> outcome = n == 1
            WidgetTap.save -> save(p)
            WidgetTap.practice, WidgetTap.page -> {}
        }
        desk.sync()
    }
    /** Only the sections with something written on them were studied. The ratings asked for are those of the log page. */
    private fun save(p: PracticeModel) {
        val all = p.marks; val studied = all.filter { it.hasContent || all.size == 1 }; val running = p.running
        val form = models.logTask(p.task.id, stop = false) ?: return leave()
        form.rate(studied)
        problem = form.errors.firstOrNull()
        if (problem == null) { p.finish(); if (form.saveQuietly()) return leave(); problem = t("errors.couldNotSave") }
        // Nothing was saved: all goes on as it was, on the page of the answer that is missing.
        form.rate(all); outcome = true; p.count(running)
    }
}
