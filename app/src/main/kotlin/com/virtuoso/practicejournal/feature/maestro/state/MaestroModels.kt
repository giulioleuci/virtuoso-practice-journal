package com.virtuoso.practicejournal.feature.maestro.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.MAESTRO_NAME
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.dayOf
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.replacing
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.state.LibraryModels
import com.virtuoso.practicejournal.feature.maestro.data.Extract
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.maestro.data.Tried
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.Behaviour
import com.virtuoso.practicejournal.feature.maestro.domain.CAPS
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkPlan
import com.virtuoso.practicejournal.feature.maestro.domain.Job
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_ABOUT
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_WISH
import com.virtuoso.practicejournal.feature.maestro.domain.Past
import com.virtuoso.practicejournal.feature.maestro.domain.PlanEntry
import com.virtuoso.practicejournal.feature.maestro.domain.Proposal
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewPoint
import com.virtuoso.practicejournal.feature.maestro.domain.SUGGESTED
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.domain.WARN
import com.virtuoso.practicejournal.feature.maestro.domain.allowed
import com.virtuoso.practicejournal.feature.maestro.domain.catalog
import com.virtuoso.practicejournal.feature.maestro.domain.isFree
import com.virtuoso.practicejournal.feature.maestro.domain.isKey
import com.virtuoso.practicejournal.feature.maestro.domain.isModel
import com.virtuoso.practicejournal.feature.maestro.domain.price
import com.virtuoso.practicejournal.feature.maestro.domain.tasks
import com.virtuoso.practicejournal.feature.maestro.domain.typical
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.performances.state.PerformanceModels
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.bulkTasks
import com.virtuoso.practicejournal.feature.planning.domain.byHand
import com.virtuoso.practicejournal.feature.planning.state.PlanningModels
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Troubles of the key, the model or the limits. */
private val MENDED = setOf(Trouble.key, Trouble.lost, Trouble.quota, Trouble.slow, Trouble.refused, Trouble.blind, Trouble.limit)
/** Long enough to read why nothing came. */
private const val TOLD_MS = 8000L

/** Maestro AI on Today. `leads`: it goes to the settings, where there is something to do; not `enabled`: to its own page; `fresh`: there are proposals to read; `review`: what to read instead, once the day is over. */
class AdviceRow(val text: String, val leads: Boolean = false, val busy: Boolean = false, val enabled: Boolean = true, val fresh: Boolean = false, val review: ReviewOf? = null)

/** Maestro AI as the screens see it: its settings, and the way to what it proposes. `list`: the models a key can use. */
@Stable
class MaestroModels(
    private val store: MaestroStore, private val desk: MaestroDesk, private val extract: Extract, private val profiles: ProfileRepository, private val tasks: TaskRepository, private val library: LibraryRepository, private val lessons: LessonRepository,
    private val questions: QuestionRepository, private val subjects: SubjectRepository, private val routines: RoutineRepository, private val performances: PerformanceRepository, private val libraryModels: LibraryModels, private val planning: PlanningModels, private val performanceModels: PerformanceModels, private val list: suspend (Endpoint, String) -> List<String>?, private val clock: Clock, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    val shown by live { profiles.shows(Feature.maestro) }
    val teaches by live { profiles.shows(Feature.lessons) }
    val performs by live { profiles.shows(Feature.performances) }
    /** What the musician calls it. */
    val name by live { profiles.profile?.maestroName ?: t("maestro.name") }
    fun rename(name: String) = feedback.attempt { profiles.update { it.copy(maestroName = name.replace(Regex("\\s+"), " ").trim().take(MAESTRO_NAME).orNull()?.takeIf { x -> x != t("maestro.name") }) } }

    // ---------- How it behaves ----------

    val behaviour get() = store.behaviour
    fun behave(change: Behaviour.() -> Behaviour) { feedback.attempt { store.behaviour = store.behaviour.change() } }
    /** The choices and the answers as they came; they can be taken back. */
    fun defaults() { val before = store.behaviour; if (before != Behaviour()) feedback.undoable(t("maestro.how.reset.done"), { store.behaviour = Behaviour() }) { store.behaviour = before } }

    // ---------- The connection ----------

    /** The four jobs, each with its model. */
    val ways = store.ways.map { Connecting(store, it, desk, list, feedback, t, ::moment) }
    val main = ways[Job.main.ordinal]; val scores = ways[Job.score.ordinal]; val quick = ways[Job.quick.ordinal]; val spare = ways[Job.spare.ordinal]; val quickSpare = ways[Job.quickSpare.ordinal]
    // A key and an address are of a provider, typed once for all the jobs it does.
    val address get() = store.address
    fun keyEnd(of: Provider) = store.keyEnd(of)
    /** False for one that may not be used, which is not kept. */
    fun setAddress(address: String): Boolean = allowed(address.trim()) && feedback.attempt { store.address = address.trim().trimEnd('/') }
    fun saveKey(of: Provider, key: String): Boolean = isKey(key.trim()) && feedback.attempt { store.saveKey(of, key.trim()) }
    fun removeKey(of: Provider) { desk.cancel(); feedback.attempt { store.removeKey(of) } }
    val stand by live { desk.stand }
    /** What is not as it should be, for the page that leads to all the rest; null when there is nothing to say. */
    val ailing by live { if (stand == Stand.connect || stand == Stand.untested || stand == Stand.works) null else if (stand == Stand.quota) words(Trouble.quota) else t("maestro.fail.$stand") }
    /** What is being done, and why the last thing asked for came to nothing. */
    val waiting get() = desk.waiting
    val trouble by live { desk.trouble?.let { (work, why) -> work to words(why) + if (work.kind == Work.Kind.test && why == Trouble.key) ". ${t("maestro.keyNew")}" else "" } }
    init { desk.onTrouble = { work, why -> feedback.toast(words(why), TOLD_MS) }; desk.onSpent = { feedback.toast(t("maestro.spend.warn"), TOLD_MS) } }
    private fun words(why: Trouble) = if (why == Trouble.slow) t("maestro.fail.slow", "name" to name) else if (why == Trouble.limit) t("maestro.limit", "count" to store.limits.all) else if (why == Trouble.quota) desk.pausedUntil?.let { t("maestro.paused", "time" to moment(it)) } ?: t("maestro.fail.quota") else t("maestro.fail.$why")
    fun understood() = desk.understood()
    /** Why the last thing of this kind came to nothing, unless it is being asked again. */
    fun troubleOf(kind: Work.Kind) = trouble?.takeIf { it.first.kind == kind && doing != kind }?.second
    /** Whether it is the settings that can put it right. */
    val mendable by live { desk.trouble?.second in MENDED }
    /** An hour of today, or a day and an hour. */
    fun moment(at: Long): String {
        val zone = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()); val here = Locale.forLanguageTag(t.lang.locale); val hour = zone.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(here))
        return if (dayOf(at) == calendar.today) hour else "${zone.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(here))}, $hour"
    }

    fun consented(to: Endpoint) = store.agreed(to)
    fun agree(to: Endpoint) { feedback.attempt { store.agree(to) } }

    // ---------- Money ----------

    /** Dollars of this month, as far as Virtuoso can tell. */
    val spent by live { store.spend.on(calendar.today).usd }
    val cap get() = store.cap
    fun limitSpend(dollars: Int) { feedback.attempt { store.cap = dollars.coerceIn(CAPS) } }
    /** Past the line the musician is warned at. */
    val nearCap get() = spent > cap * WARN
    val spentWords get() = t("maestro.spend", "spent" to money(spent, t), "cap" to money(cap.toDouble(), t))
    /** Who has a page where the real figures are, among those with a key. */
    val usagePages get() = Provider.entries.filter { it.usage != null && store.keyEnd(it) != null }
    /** What waits for a yes or a no, and in which words. */
    val costly get() = desk.costly
    fun words(costly: Costly) = t(if (costly.over) "maestro.confirm.over" else "maestro.confirm.near", "cost" to (costly.cost?.let { money(it, t) } ?: t("maestro.price.unknown")), "spent" to money(costly.spent, t), "cap" to money(costly.cap.toDouble(), t))

    /** Nothing more is sent to anyone. */
    fun withdraw() { desk.cancel(); feedback.attempt { Provider.entries.forEach(store::withdraw) } }
    /** Whether anything was agreed to. */
    val agreed get() = ways.any { it.consent }
    fun cancel() = desk.cancel()

    // ---------- Limits, data, automations ----------

    val limits get() = store.limits
    fun limit(limits: Limits) { feedback.attempt { store.limits = limits } }
    val used by live { store.usage.on(calendar.today) }
    fun waitFor(seconds: Int) = limit(limits.wait(seconds))
    val notes get() = store.notes
    fun sendNotes(on: Boolean) { feedback.attempt { store.notes = on } }
    /** Whether works may be looked up online. */
    val online get() = store.online
    fun goOnline(on: Boolean) { feedback.attempt { store.online = on } }
    /** What the musician says of themselves. */
    val about get() = store.about
    fun tellAbout(words: String) = feedback.attempt { store.about = words.trim().take(MOST_ABOUT) }
    fun byItself(what: Automation) = what in store.byItself
    /** From now on: homework given before stays as it is. The first one switched on says what it costs. */
    fun setByItself(what: Automation, on: Boolean) { feedback.attempt {
        if (on && what == Automation.homework) store.homeworkSince = clock.now()
        store.byItself = if (on) store.byItself + what else store.byItself - what
        if (on) feedback.toast(t("maestro.cost.$what"))
    } }

    // ---------- Advice ----------

    /** The button of Today; null only while Maestro AI is switched off. */
    val row by live { if (!shown) null else when (stand) {
        Stand.connect -> AdviceRow(t("maestro.connect", "name" to name), leads = true)
        Stand.key, Stand.refused -> AdviceRow(t("maestro.fail.$stand"), leads = true)
        else -> { val result = desk.advice(null); val left = result?.proposals.orEmpty().size; val over = extract.openTasks().isEmpty(); val day = calendar.today.let { ReviewOf(from = it, to = it, skipped = true) }; when {
            desk.waiting.let { it?.kind == Work.Kind.advice || it?.of == day } -> AdviceRow(t("maestro.working"), busy = true)
            over && extract.hasStudied() && (desk.pausedUntil == null || desk.review(day) != null) -> AdviceRow(t("maestro.review.today"), review = day)
            !over && left > 0 -> AdviceRow("${t("maestro.suggestions", "count" to left)} · ${moment(result!!.at)}", fresh = true)
            !over && result != null && !result.answered -> AdviceRow("${t("maestro.nothing")} · ${moment(result.at)}")
            desk.pausedUntil != null || stand == Stand.quota -> AdviceRow(words(Trouble.quota), enabled = false).let { if (desk.pausedUntil == null) AdviceRow(it.text) else it }
            over -> AdviceRow("", enabled = false)
            !extract.hasResults() -> AdviceRow(t("maestro.fail.nothing"), enabled = false)
            else -> AdviceRow(t("maestro.today"))
        } }
    } }
    /** Whether a task can be asked about. */
    fun advises(task: Task) = shown && stand.usable && !task.done && task.skipped != true && task.itemId != null && task.date == calendar.today
    fun advice() = model(null).also { if (it.reading == null) it.ask() }
    /** Today's advice when it speaks of this task and nothing has changed since; else a question about the task alone. */
    fun advice(task: Task): AdviceModel = desk.advice(null)?.takeIf { day -> day.proposals.any { it.task == task.id } && desk.isCurrent(day) }?.let { model(null, task.id) } ?: model(task.id).also { it.ask() }
    private fun model(task: Int?, first: Int? = null, past: Long? = null) = AdviceModel(task, first, past, this, store, desk, tasks, library, questions, profiles, clock, calendar, feedback, t)

    // ---------- What was asked before ----------

    val pasts get() = store.pasts
    fun past(at: Long) = store.past(at)
    /** What was asked, in the words of the musician where there are any; null when its kind says it all. */
    fun titleOf(p: Past): String? = p.composed?.text ?: p.advice?.let { a -> a.wish.orNull() ?: tasks[a.task]?.title } ?: p.review?.of?.let(::nameOf) ?: p.plans.joinToString(" · ") { it.homework.text }.orNull()
    fun nameless() = extract.nameless()
    fun routineOf(of: ReviewOf): String? = routines[of.routine]?.let { it.name ?: subjects[it.subjectId]?.name }
    private fun nameOf(of: ReviewOf): String = library[of.item]?.title ?: performances[of.event]?.name ?: routineOf(of) ?: listOfNotNull(subjects[of.subject]?.name, of.days?.let { t("maestro.review.days", "count" to it) }, of.from?.let { from -> listOfNotNull(from, of.to).distinct().joinToString(" – ") { formatDate(it, t.lang) } }).joinToString(" · ").orNull() ?: t("maestro.review.title")
    fun kindOf(p: Past): String = t(if (p.composed != null) (if (p.composed.question) "maestro.question.words" else "maestro.text.title") else if (p.advice != null) "maestro.today" else if (p.review != null) "maestro.review.title" else "maestro.homeHomework")
    fun adviceOf(p: Past) = model(p.advice!!.task, past = p.at)
    fun reviewOf(p: Past) = ReviewModel(p.review!!.of, p.at, this, store, desk, questions, feedback, t)
    fun composeOf(p: Past) = p.composed!!.let { compose(it.homework, it.question, p.at) }
    fun drop(p: Past) { feedback.undoable(t("maestro.past.removed"), { store.drop(p.at) }) { store.keep(p) } }
    fun dropAll() = feedback.attempt { store.pasts.forEach(store::drop) }
    /** The plan of a homework on the days still to come; null once it is planned, changed or gone. */
    fun planAgain(plan: HomeworkPlan): HomeworkPlan? = plan.ahead(calendar.today).takeIf { it.fits(lessons.assignment(plan.homework.id)?.takeIf { now -> extract.waiting().any { it.id == now.id } }, calendar.today) }
    /** Puts it back beside its homework, where its days and materials can be changed. */
    fun propose(plan: HomeworkPlan) = feedback.attempt { store.plans = store.plans.filter { it.homework.id != plan.homework.id } + plan }
    /** What became of something an answer suggested; null when nothing did. */
    fun fateOf(p: Past?, what: String): String? = p?.saved?.get(what)?.let { t("maestro.past.saved", "time" to moment(it)) } ?: if (p != null && what in p.declined) t("maestro.past.declined") else null

    // ---------- The history of the sessions ----------

    fun review(of: ReviewOf) = ReviewModel(of, null, this, store, desk, questions, feedback, t)
    /** The last days, for whoever asks from no page of theirs: the same analysis whatever the day it is opened on. */
    val recent by live { ReviewOf(days = store.window, skipped = store.skipped) }
    fun readDays(days: Int) { feedback.attempt { store.window = days.coerceIn(1, 365) } }
    fun readSkipped(on: Boolean) { feedback.attempt { store.skipped = on } }

    // ---------- A session told in words, a score read ----------

    /** What is being asked now. */
    val doing by live { desk.waiting?.kind }
    /** Something else is being asked, or nothing may be for now. */
    val blocked by live { desk.waiting != null || desk.pausedUntil != null }
    /** Whether the model that only decides can be asked, and what a homework of a subject is about, by its words. */
    val recognizes by live { shown && quick.ready }
    fun recognize(text: String, subject: Int?) = desk.ask(Work(Work.Kind.tie, text = text, subject = subject))
    /** What it recognized in these very words. */
    fun recognized(text: String) = if (shown) desk.seen(text) else emptyList()
    fun tell(text: String, log: LogFacts) = desk.ask(Work(Work.Kind.log, text = text, log = log))
    val told get() = desk.told
    /** The pages of a score, for the material that is open. */
    fun read(pages: List<ByteArray>, facts: ScoreFacts) = desk.ask(Work(Work.Kind.score, score = facts, pages = pages))
    val score get() = desk.score
    /** What was made for a page is there now, or no longer wanted. */
    fun taken() { desk.told = null; desk.score = null }

    // ---------- Where it stops ----------

    /** Said of a task of today whose tempo has stopped growing, from the journal alone; null without one. */
    fun stopped(task: Task): String? = if (!advises(task) || !store.behaviour.hint) null else extract.stopped(task)?.let { (section, count) -> t("maestro.stopped", "name" to (section ?: task.title), "count" to count) }

    // ---------- From a text ----------

    /** Of a `homework`, or of words of the musician's own, which may be a `question`; `past`: as the history holds it. */
    fun compose(homework: Int?, question: Boolean = false, past: Long? = null) = ComposeModel(homework, question, past, store, desk, tasks, routines, library, subjects, lessons, performances, profiles, libraryModels, planning, performanceModels, calendar, clock, ::fateOf, feedback, t)

    // ---------- Homework ----------

    /** Whether tasks can be asked for, and there is homework without a proposal. */
    val canPropose by live { shown && stand.usable && desk.waiting == null && desk.pausedUntil == null && desk.unproposed().isNotEmpty() }
    val proposing by live { desk.waiting?.kind == Work.Kind.homework }
    fun propose() = desk.ask(Work(Work.Kind.homework))
    private val plans by live { if (shown) desk.plans().associate { it.homework.id to it.ahead(calendar.today) } else emptyMap() }
    fun planFor(homework: Assignment): HomeworkPlan? = plans[homework.id]
    fun nameOf(entry: PlanEntry): String? = entry.picked?.let { p -> library[p.item]?.let { item -> val parts = library.sections(p.sections).filter { it.active }; listOfNotNull(item.title, parts.joinToString(" + ") { it.label }.orNull()).joinToString(" · ") } }
    fun countOf(plan: HomeworkPlan) = made(plan).size
    private fun made(plan: HomeworkPlan) = lessons.materialsOf(plan.about).let { about -> plan.tasks(about.map { it.first }, about.flatMap { it.second }) }
    /** Ties the homework to its materials and creates the tasks, or does neither. */
    fun create(plan: HomeworkPlan) = made(plan).let { all -> feedback.undoable(t("assignments.created", "count" to all.size), { val undo = lessons.planHomework(plan.homework, plan.about, all); val back = store.mark(plan.at) { it.used("${plan.homework.id}", clock.now()) }; { back(); undo() } }) { it() } }
    /** Turned down: it is not proposed again by itself. */
    fun refuse(plan: HomeworkPlan) { feedback.attempt {
        store.plans = store.plans.filter { it.homework.id != plan.homework.id }; store.mark(plan.at) { it.copy(declined = it.declined + "${plan.homework.id}") }
        store.tried += Automation.homework to (store.tried[Automation.homework] ?: Tried()).let { it.copy(what = (it.what + "${plan.homework.id}").distinct()) }
    } }
}

/** Dollars as the language writes them, with the cents a single request needs. */
private fun money(usd: Double, t: Texts): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag(t.lang.locale)).apply { currency = Currency.getInstance("USD"); minimumFractionDigits = 2; maximumFractionDigits = if (usd > 0 && usd < 0.1) 4 else 2 }.format(usd)

/** One of the four jobs and the model chosen for it, as the settings show it. */
@Stable
class Connecting(private val store: MaestroStore, private val way: MaestroStore.Way, private val desk: MaestroDesk, private val list: suspend (Endpoint, String) -> List<String>?, private val feedback: Feedback, private val t: Texts, private val moment: (Long) -> String) {
    val job get() = way.job
    val provider get() = way.provider
    val endpoint get() = way.endpoint
    /** Who can do this job: a server of one's own only writes. */
    val providers get() = Provider.entries.filter { !job.decides || it != Provider.other }
    val hasKey get() = way.hasKey
    val consent get() = provider != null && store.agreed(endpoint)
    /** The app picks the model; `better`: one it would pick once its provider is agreed to. */
    val suggested get() = way.suggested
    val better get() = way.better
    fun suggest() { if (way.suggested) return; feedback.attempt { way.choose(Endpoint(model = SUGGESTED, decides = job.decides)); models = null } }
    /** The providers this job asks for the permission to pay: those a suggestion could pick, or the one chosen. A server of one's own charges nothing here. */
    val payable get() = if (way.suggested && job.isSpare) emptyList() else if (way.suggested) Provider.entries.filter { it != Provider.other && store.keyEnd(it) != null } else listOfNotNull(provider?.takeIf { it != Provider.other })
    fun paid(of: Provider) = store.paid(job, of)
    fun allowPaid(of: Provider, on: Boolean) { feedback.attempt { store.allowPaid(job, of, on); models = null } }
    /** What one request of this job costs, roughly; null without a model. */
    val cost: String? get() = provider?.let { of -> val (input, output) = typical(job); price(endpoint, input, output, store.paid(job, of)).let { usd -> if (usd == 0.0) t("maestro.price.free") else if (usd == null) t("maestro.price.unknown") else t("maestro.price.about", "cost" to money(usd, t)) } }
    /** A model may be offered: free, or paying is allowed. Whatever name is typed is taken all the same. */
    private fun offers(of: Provider, model: String) = store.paid(job, of) || isFree(of, model)
    val ready get() = way.ready
    val stand by live { desk.standOf(way) }
    /** How it stands, in words: never by a colour alone. */
    val standing by live { listOfNotNull(t("maestro.stand.$stand"), way.last?.let { "${it.model} · ${moment(it.at)}" }.takeIf { stand != Stand.connect }).joinToString(" · ") }
    val busy by live { desk.waiting?.let(::tested) == true }
    /** Whether a trouble came from the test of this one. */
    fun tested(work: Work) = work.kind == Work.Kind.test && work.job == job

    /** Null: none, for a job that can be done without. */
    fun choose(provider: Provider?) {
        if (!way.suggested && provider == way.provider) return
        // A provider with one model that decides needs no choosing of it.
        val to = provider?.let { if (job.decides) Endpoint(it, model = catalog(it).decisions.singleOrNull()?.id.orEmpty(), decides = true) else Endpoint(it) }
        feedback.attempt { way.choose(to); models = null }
    }
    fun setModel(model: String): Boolean = provider != null && isModel(model.trim()) && feedback.attempt { way.choose(endpoint.copy(model = model.trim())) }
    /** Of the provider, so of every job it does. */
    fun agree(on: Boolean) { if (!on) desk.cancel(); feedback.attempt { if (on) store.agree(endpoint) else store.withdraw(endpoint.provider) } }
    /** The models to choose from, once read. */
    var models by mutableStateOf<List<String>?>(null); private set
    var listing by mutableStateOf(false); private set
    /** Reads the list from the provider: it generates nothing, so it is not counted. */
    suspend fun listModels() {
        if (listing || !hasKey || !consent) return
        listing = true; val of = endpoint
        try {
            val key = withContext(Dispatchers.IO) { store.opener(of.provider)() }; val found = key?.let { list(of, it) }
            if (endpoint == of) { models = found.orEmpty().distinct().filter { offers(of.provider, it) }.sorted(); if (found.isNullOrEmpty()) feedback.toast(t("maestro.noList")) }
        } finally { listing = false }
    }
    fun test() = desk.ask(Work(Work.Kind.test, job = job))

    // ---------- What is known of the models ----------

    private val known get() = catalog(way.endpoint.provider).let { if (way.endpoint.decides) it.decisions else it.models }
    /** The models the app knows of this provider, the first to try first. */
    val offered get() = known.map { it.id }.filter { offers(way.endpoint.provider, it) }
    /** The one to suggest when the free quota has ended; null when it is the one in use. */
    val lighter get() = catalog(way.endpoint.provider).lighter?.takeIf { !way.endpoint.decides && it != way.endpoint.model }
    /** What a model is, costs and gives for free, in a line; null for one the app knows nothing of. */
    fun aboutModel(id: String): String? = known.find { it.id == id }?.let { m -> listOfNotNull(
        m.kind?.let { t("maestro.model.kind.$it") }, m.freePerDay?.let { t("maestro.model.free", "requests" to it) }, t("maestro.model.paid").takeIf { m.paid },
        m.usdIn?.let { input -> m.usdOut?.let { t("maestro.model.price", "input" to number(input), "output" to number(it)) } },
    ).joinToString(" · ") }
    private fun number(dollars: Double) = NumberFormat.getInstance(Locale.forLanguageTag(t.lang.locale)).format(dollars)
    /** What holds for the provider as a whole, and from when the figures are; null when the app knows none. */
    val aboutCatalog: String? get() = catalog(way.endpoint.provider).let { c -> if (c.checked.isEmpty()) null else listOfNotNull(
        c.freePerDay?.let { t("maestro.model.freeRouter", "requests" to it, "more" to c.freePerDayWithCredits) },
        t("maestro.model.checked", "date" to LocalDate.parse(c.checked).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag(t.lang.locale)))),
    ).joinToString(" ") }
}

/** What the sessions of a material, or of a period, say; `past`: in an answer of the history. */
@Stable
class ReviewModel(private val of: ReviewOf, private val past: Long?, private val models: MaestroModels, private val store: MaestroStore, private val desk: MaestroDesk, private val questions: QuestionRepository, private val feedback: Feedback, private val t: Texts) {
    private val review by live { if (past == null) desk.review(of) else store.past(past)?.review }
    val result by live { review?.said }
    val busy by live { desk.waiting?.of == of }
    val blocked get() = models.blocked
    /** The name of the routine it is about: what to try is then a change of it. */
    val routine by live { models.routineOf(of) }
    /** What to try, as the words to start the suggestions from. */
    fun wordsOf(p: ReviewPoint): String { val hidden = models.nameless()
        return listOf(hidden(p.name), p.text).filter { it.isNotEmpty() }.joinToString(": ").let { words -> routine?.let { t("maestro.review.changeText", "name" to hidden(it), "text" to words) } ?: words } }
    val heading by live { listOfNotNull(routine, of.days?.let { t("maestro.review.days", "count" to it) }, review?.let { models.moment(it.at) }).joinToString(" · ").orNull() }
    val trouble by live { models.trouble?.takeIf { it.first.of == of && !busy }?.second }
    val unchanged by live { if (desk.unchanged) review?.let { models.moment(it.at) } else null }
    fun ask() = desk.ask(Work(Work.Kind.review, of = of))
    /** A question for the teacher, as corrected: kept with the others, and no longer offered here. */
    fun save(question: ReviewPoint, text: String) {
        val before = store.reviews
        feedback.undoable(t("help.questionSaved"), {
            questions.ask(question.item, text.trim(), question.segment, of.subject).also { store.reviews = before.map { r -> if (r.of == of && past == null) r.copy(said = r.said.copy(questions = r.said.questions - question)) else r } }
        }) { questions.delete(it); store.reviews = before }
    }
}

/** What changes the line it is about. */
private val ON_A_LINE = setOf(ProposalKind.method, ProposalKind.minutes, ProposalKind.tempo)
/** A proposal as it is drawn: what it is `about`, whether it still can be accepted. */
class AdviceCard(val proposal: Proposal, val title: String, val part: String?, val valid: Boolean, /** What became of it before, in the history. */ val fate: String? = null)

/** The advice of today or, with `task`, about that one alone. `first`: the task whose proposals come before the others. `past`: an answer of the history, whose proposals stay there and are made on the day as it is now. */
@Stable
class AdviceModel(
    private val task: Int?, private val first: Int?, val past: Long?, private val models: MaestroModels, private val store: MaestroStore, private val desk: MaestroDesk, private val tasks: TaskRepository, private val library: LibraryRepository, private val questions: QuestionRepository,
    private val profiles: ProfileRepository, private val clock: Clock, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    private val record by live { past?.let(store::past) }
    private val result by live { if (past == null) desk.advice(task) else record?.advice }
    val busy by live { desk.waiting?.let { it.kind == Work.Kind.advice && it.task == task } == true }
    val blocked get() = models.blocked
    /** Whether something can be said about the day: not where the question is about one task. */
    val wishes get() = task == null && first == null
    /** What was said before this advice. */
    val wish get() = result?.wish.orEmpty()
    val heading by live { listOfNotNull(tasks[task]?.title ?: t("maestro.today"), result?.let { models.moment(it.at) }).joinToString(" · ") }
    /** What stands out; null before there is an answer, empty once all it proposed was dealt with. */
    val reading by live { result?.let { if (it.answered) "" else it.reading } }
    val isCut by live { result?.cut == true }
    /** Said when the same question would be asked again. */
    val unchanged by live { if (desk.unchanged) result?.let { t("maestro.unchanged", "time" to models.moment(it.at)) } else null }
    val cards by live { result?.proposals.orEmpty().map(::today).sortedBy { it.task != first }.map(::cardOf) }
    fun ask(wish: String = this.wish) = desk.ask(Work(Work.Kind.advice, task, text = wish.trim().take(MOST_WISH)))

    private fun Task.isOpen() = active && !done && skipped != true && date == calendar.today
    /** From the history: on the task of today that has its line, or on a new one. */
    private fun today(p: Proposal): Proposal = if (past == null || p.kind !in ON_A_LINE || p.task?.let { tasks[it] }?.isOpen() == true) p
        else tasks.on(calendar.today).filter { it.itemId != null && it.itemId == p.item && it.isOpen() }.firstNotNullOfOrNull { on -> on.lines().entryFor(p.entry)?.let { p.copy(task = on.id, entry = it) } } ?: p.copy(task = null)
    private fun Task.lines() = plan.ifEmpty { listOf(SegmentEntry()) }
    private fun SegmentEntry.with(p: Proposal) = when (p.kind) { ProposalKind.method -> copy(methods = (methods.orEmpty() + p.methods).distinct()); ProposalKind.tempo -> copy(bpm = p.tempo!!.bpm, noteVal = p.tempo.noteVal); else -> copy(minutes = p.minutes) }
    private fun cardOf(p: Proposal): AdviceCard {
        val on = p.task?.let { tasks[it] }; val item = library[p.item]; val sections = library.sections(p.entry.members); val there = item?.active == true && sections.size == p.entry.members.size && sections.all { it.active }
        return AdviceCard(p, (if (p.kind.ofTask) on?.title else null) ?: item?.title ?: on?.title.orEmpty(), entryLabel(p.entry, sections).takeIf { !p.kind.ofTask }, when (p.kind) {
            ProposalKind.start, ProposalKind.later -> on?.isOpen() == true
            ProposalKind.add -> there && (past != null || desk.advice(task)?.day == calendar.today)
            ProposalKind.ask -> there && profiles.shows(Feature.lessons)
            else -> if (past != null && p.task == null) there else on?.isOpen() == true && on.lines().entryFor(p.entry).let { if (past == null) it == p.entry else it != null }
        }, models.fateOf(record, p.about))
    }

    /** Does what a proposal says, and offers to take it back; `text`: the question as corrected. Answers false when nothing was done. */
    fun accept(p: Proposal, text: String = p.text): Boolean {
        // Between the drawing and the tap a task may have been changed: by the widget, by another page.
        if (!cardOf(p).valid) return false
        fun <R> write(message: String, change: () -> R, back: (R) -> Unit) = feedback.undoable(message, { change() to leave(p, true) }) { (made, left) -> back(made); left() }
        return when (p.kind) {
            ProposalKind.start -> feedback.attempt { leave(p, true) }
            ProposalKind.later -> { val old = tasks[p.task]!!; write(t("diary.bulkMoved", "count" to 1), { tasks.moveTasks(listOf(old.id), shiftDay(calendar.today, 1)) }) { tasks.restore(old) } }
            ProposalKind.ask -> text.isNotBlank() && write(t("help.questionSaved"), { questions.ask(p.item, text.trim(), p.entry.segmentId) }) { questions.delete(it) }
            else -> if (p.task == null) { val item = library[p.item]!!; val made = bulkTasks(listOf(item), library.sections(p.entry.members), p.entry.members, calendar.today, null).single()
                write(t("assignments.created", "count" to 1), { tasks.createTask(made.copy(plan = made.plan.ifEmpty { listOf(SegmentEntry()) }.map { it.with(p) })) }) { tasks.removeTasks(listOf(it)) } }
            else { val old = tasks[p.task]!!; val plan = old.plan.ifEmpty { syncPlan(emptyList(), emptyList(), library[old.itemId]) }; val new = plan.entryFor(p.entry)!!.with(p)
                write(t("maestro.applied"), { tasks.updateTask(old.id) { it.copy(plan = plan.replacing(new)).byHand() }; follow(p.task!!, p.entry, new) }) { tasks.restore(old) } }
        }
    }
    /** Turned down: for two weeks neither sent as new nor shown again; whether to put a task off is a matter of the day alone. */
    fun decline(p: Proposal): Unit = if (p.kind == ProposalKind.later) { feedback.attempt { leave(p, false) }; Unit } else { feedback.undoable(t("maestro.declined"), { store.decline(p.about, calendar.today); leave(p, false) }) { left -> store.allow(p.about); left() }; Unit }
    private fun change(change: (List<Proposal>) -> List<Proposal>) { store.advice = store.advice.map { a -> if (a.at == result?.at) a.copy(proposals = change(a.proposals), answered = change(a.proposals).isEmpty()) else a } }
    /** Off the advice of today, and noted in the history. Returns what puts it back. */
    private fun leave(p: Proposal, saved: Boolean): () -> Unit {
        val before = store.advice; val at = result?.at; change { all -> all.filter { it.about != p.about } }
        val back = store.mark(at) { if (saved) it.used(p.about, clock.now()) else it.copy(declined = it.declined + p.about) }
        return { back(); store.advice = before }
    }
    /** The other proposals on a line just changed by one of them still hold. */
    private fun follow(task: Int, old: SegmentEntry, new: SegmentEntry) = change { all -> all.map { if (it.task == task && it.entry == old) it.copy(entry = new) else it } }
}
