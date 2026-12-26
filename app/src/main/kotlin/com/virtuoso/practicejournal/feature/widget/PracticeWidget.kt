package com.virtuoso.practicejournal.feature.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.snapshotFlow
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.formatClock
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.metronome.serve
import com.virtuoso.practicejournal.feature.metronome.sign
import com.virtuoso.practicejournal.feature.metronome.tempo
import com.virtuoso.practicejournal.feature.widget.state.WidgetPractice
import com.virtuoso.practicejournal.feature.widget.state.WidgetTap
import com.virtuoso.practicejournal.feature.widget.state.WidgetView
import com.virtuoso.practicejournal.graph
import com.virtuoso.practicejournal.opening
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val NEW_DAY = "day"
/** Heights in dp at the usual text size: of the whole practice, below which its outcome takes the place of the metronome, of the day's title and of one task. */
private const val WHOLE = 400
private const val HEAD = 56
private const val TASK = 44

/** The practice widget: draws what its model says, and hands it what is tapped. */
class PracticeWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val graph = context.graph; val name = intent.action.orEmpty().substringBefore(':')
        val tap = WidgetTap.entries.find { it.name == name }
        if (tap != null) { graph.widget.act(tap, intent.getIntExtra("n", 0)); context.serve(graph.desk) }
        else if (name == NEW_DAY) { graph.calendar.follow(); context.awaitNewDay() } else super.onReceive(context, intent)
    }
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { context.graph.apply { widget.placed = true; widget.restore(); calendar.follow() }; context.awaitNewDay(); context.draw(ids) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = context.draw(intArrayOf(id))
    override fun onDisabled(context: Context) { context.graph.widget.placed = false }
}

private val Context.placed get() = AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, PracticeWidget::class.java))
private fun Context.draw(ids: IntArray, view: WidgetView = graph.widget.view) = AppWidgetManager.getInstance(this).let { manager ->
    val side = if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
    ids.forEach { manager.updateAppWidget(it, drawn(view, manager.getAppWidgetOptions(it).getInt(side).takeIf { h -> h > 0 } ?: WHOLE)) }
}
/** Keeps the widgets in step with the journal for as long as the app is alive; what happens without it wakes it first. */
fun Context.followWidget(scope: CoroutineScope) {
    val widget = graph.widget; widget.placed = placed.isNotEmpty()
    if (widget.placed) { widget.restore(); awaitNewDay() }
    scope.launch { snapshotFlow { if (widget.placed) widget.view else null }.collect { if (it != null) draw(placed, it) } }
}
/** The list is of today: drawn again as the day turns, or as the phone is next looked at. */
fun Context.awaitNewDay() {
    val at = LocalDate.parse(shiftDay(graph.clock.today(), 1)).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    if (placed.isNotEmpty()) getSystemService(AlarmManager::class.java).setWindow(AlarmManager.RTC, at, 600_000, tapping(NEW_DAY))
}
/** Whether the launcher can be asked to add the widget. */
val Context.offersWidgets get() = AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported
fun Context.addWidget() = AppWidgetManager.getInstance(this).requestPinAppWidget(ComponentName(this, PracticeWidget::class.java), null, null)

private fun Context.tapping(name: String, n: Int = 0) =
    PendingIntent.getBroadcast(this, 0, Intent(this, PracticeWidget::class.java).setAction("$name:$n").putExtra("n", n).addFlags(Intent.FLAG_RECEIVER_FOREGROUND), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

/** What the widget is drawn with: the launcher does it, and cannot read the theme of the app. */
private class Paint(context: Context, val dark: Boolean) {
    private val pick = { light: Int, night: Int -> context.getColor(if (dark) night else light) }
    val ink = pick(R.color.ink, R.color.ink_dark); val soft = pick(R.color.ink_soft, R.color.ink_soft_dark); val primary = pick(R.color.primary, R.color.primary_dark); val onPrimary = pick(R.color.on_primary, R.color.on_primary_dark)
    val wrong = pick(R.color.wrong, R.color.wrong_dark); val star = pick(R.color.star, R.color.star_dark); val heart = pick(R.color.heart, R.color.heart_dark)
    val card = if (dark) R.drawable.widget_card_dark else R.drawable.widget_card
    fun button(on: Boolean) = if (on) (if (dark) R.drawable.widget_button_on_dark else R.drawable.widget_button_on) else if (dark) R.drawable.widget_button_dark else R.drawable.widget_button
}
private fun RemoteViews.ink(color: Int, vararg ids: Int) = ids.forEach { setTextColor(it, color) }
private fun RemoteViews.paper(id: Int, drawable: Int) = setInt(id, "setBackgroundResource", drawable)

private fun Context.drawn(view: WidgetView, height: Int) = RemoteViews(packageName, R.layout.widget).apply {
    val paint = Paint(this@drawn, view.dark); paper(android.R.id.background, paint.card); paper(R.id.offer, paint.button(false))
    ink(paint.ink, R.id.title, R.id.piece, R.id.tempo, R.id.running); ink(paint.soft, R.id.empty, R.id.section, R.id.last, R.id.paused, R.id.confidence_name, R.id.relaxation_name)
    ink(paint.primary, R.id.before, R.id.after, R.id.leave, R.id.choose, R.id.app, R.id.previous, R.id.next, R.id.offer, R.id.clock)
    show(R.id.day, view.practice == null); show(R.id.practice, view.practice != null)
    if (view.practice == null) day(this@drawn, view, paint, height) else practice(this@drawn, view, view.practice, paint, height)
}
private fun RemoteViews.show(id: Int, on: Boolean) = setViewVisibility(id, if (on) View.VISIBLE else View.GONE)
private fun RemoteViews.words(id: Int, text: String?, tap: PendingIntent? = null, label: String? = null) { show(id, text != null); setTextViewText(id, text); if (tap != null) setOnClickPendingIntent(id, tap); if (label != null) setContentDescription(id, label) }
/** An arrow already in the layout. */
private fun RemoteViews.arrow(id: Int, on: Boolean, label: String, tap: PendingIntent) { setViewVisibility(id, if (on) View.VISIBLE else View.INVISIBLE); setContentDescription(id, label); setOnClickPendingIntent(id, tap) }

/** How much the phone enlarges text: the rows grow with it, so less fits. */
private val Context.textScale get() = maxOf(1f, resources.configuration.fontScale)

private fun RemoteViews.day(context: Context, view: WidgetView, paint: Paint, height: Int) {
    val t = view.t; val pages = view.tasks.chunked(maxOf(1, (height - HEAD) / (TASK * context.textScale).toInt())); val page = view.page.coerceIn(0, maxOf(0, pages.lastIndex)); val open = view.tasks.count { !it.done }
    words(R.id.title, if (view.tasks.isEmpty()) t("nav.today") else t("widget.toDo", "count" to open), context.opening())
    arrow(R.id.before, page > 0, t("widget.previousTasks"), context.tapping("${WidgetTap.page}", page - 1)); arrow(R.id.after, page < pages.lastIndex, t("widget.nextTasks"), context.tapping("${WidgetTap.page}", page + 1))
    words(R.id.empty, t("diary.empty").takeIf { view.tasks.isEmpty() }, context.opening())
    removeAllViews(R.id.tasks)
    pages.getOrNull(page)?.forEach { task ->
        addView(R.id.tasks, RemoteViews(context.packageName, R.layout.widget_task).apply {
            words(R.id.title, if (task.done) "✓  ${task.title}" else task.title, label = if (task.done) "${task.title}, ${t("common.done")}" else task.title)
            ink(if (task.done) paint.soft else paint.ink, R.id.title); ink(paint.onPrimary, R.id.begin); ink(paint.ink, R.id.open); paper(R.id.begin, paint.button(true)); paper(R.id.open, paint.button(false))
            words(R.id.begin, t("widget.practice").takeIf { !task.done }, context.tapping("${WidgetTap.practice}", task.id), "${t("widget.practice")}: ${task.title}")
            words(R.id.open, t("widget.open").takeIf { !task.done }, context.opening(task.id), "${t("widget.open")}: ${task.title}")
        })
    }
}

private fun RemoteViews.practice(context: Context, view: WidgetView, p: WidgetPractice, paint: Paint, height: Int) {
    val t = view.t; val scale = context.textScale; val whole = height >= WHOLE + 80 * (scale - 1); val outcome = !p.choosing && (whole || p.outcome)
    /** Buttons that share a row; the one `on` stands out. */
    fun buttons(row: Int, vararg all: Pair<String, PendingIntent>, on: Int? = null, label: (Int) -> String = { all[it].first }) {
        removeAllViews(row)
        all.forEachIndexed { i, (words, tap) -> addView(row, RemoteViews(context.packageName, R.layout.widget_choice).apply {
            words(R.id.choice, words, tap, label(i)); paper(R.id.choice, paint.button(i == on)); ink(if (i == on) paint.onPrimary else paint.ink, R.id.choice)
        }) }
    }
    fun tap(tap: WidgetTap, n: Int = 0) = context.tapping("$tap", n)
    words(R.id.leave, "‹ ${t("widget.tasks")}", tap(WidgetTap.leave)); words(R.id.app, t("widget.openApp"), context.opening(p.task))
    words(R.id.piece, p.title); words(R.id.section, listOfNotNull(p.section, "${p.at + 1}/${p.count}".takeIf { p.count > 1 }).joinToString(" · ").ifEmpty { null })
    arrow(R.id.previous, p.at > 0, t("practice.prevSection"), tap(WidgetTap.section, -1)); arrow(R.id.next, p.at < p.count - 1, t("practice.nextSection"), tap(WidgetTap.section, 1))

    words(R.id.choose, p.methods.count { it.second }.let { n -> if (n > 0) "${t("widget.methods")} · $n" else t("widget.methods") }.takeIf { p.methods.isNotEmpty() }, tap(WidgetTap.choose, if (p.choosing) 0 else 1))
    // The methods to tick take the place of the rest, a page of them at a time.
    val pages = p.methods.withIndex().chunked(maxOf(1, ((height - 96 - 40 * scale) / 40).toInt())); val page = view.page.coerceIn(0, maxOf(0, pages.lastIndex))
    show(R.id.list, p.choosing); removeAllViews(R.id.list)
    if (p.choosing) pages.getOrNull(page)?.forEach { (i, method) ->
        val (name, on) = method
        addView(R.id.list, RemoteViews(context.packageName, R.layout.widget_method).apply {
            words(R.id.choice, if (on) "✓  $name" else name, tap(WidgetTap.method, i), if (on) "$name, ${t("common.selected", "count" to 1)}" else name); paper(R.id.choice, paint.button(on)); ink(if (on) paint.onPrimary else paint.ink, R.id.choice)
        })
    }
    show(R.id.play, !p.choosing && (whole || !p.outcome)); show(R.id.tempos, p.tempo != null); show(R.id.steps, p.tempo != null)
    words(R.id.tempo, p.tempo?.let { t.tempo(it.noteVal, it.bpm) }); words(R.id.last, p.last?.let { "${t("session.lastSession")} ${t.tempo(it.noteVal, it.bpm)}" }.orEmpty())
    words(R.id.offer, p.offerNote?.let { p.offer?.replace(it.glyph, t.sign(it)) }, tap(WidgetTap.offer))
    val steps = listOf(-5, -1, 0, 1, 5).filter { it != 0 || p.clicks }
    buttons(R.id.steps, *steps.map { n -> if (n == 0) t(if (p.on) "practice.stop" else "practice.start") to tap(WidgetTap.click) else (if (n > 0) "+$n" else "−${-n}") to tap(WidgetTap.tempo, n) }.toTypedArray(), on = steps.indexOf(0)) { i ->
        val n = steps[i]; if (n == 0) "${t("practice.metronome")}: ${t(if (p.on) "practice.stop" else "practice.start")}" else t(if (n < 0) "practice.bpmDecrease" else "practice.bpmIncrease", "step" to kotlin.math.abs(n))
    }
    // The launcher counts by itself, so that nothing is sent every second.
    show(R.id.running, p.running); if (p.running) setChronometer(R.id.running, SystemClock.elapsedRealtime() - (context.graph.clock.now() - p.clock), null, true)
    words(R.id.paused, formatClock(p.clock).takeIf { !p.running }); words(R.id.clock, t(if (p.running) "widget.pause" else "widget.resume"), tap(WidgetTap.clock))

    show(R.id.outcome, outcome)
    /** The stars or the hearts of the app, filled up to the one given. */
    fun rating(action: WidgetTap, name: Int, row: Int, label: String, given: Int?, color: Int, full: Int, empty: Int) {
        // The asterisk after the name: still to be answered before the session can be saved.
        val needed = p.missing.any { it.name == action.name }
        words(name, if (needed) "$label *" else label, label = listOfNotNull(label, given, t("rating.unanswered").takeIf { needed }).joinToString(": ")); removeAllViews(row)
        for (n in 1..5) addView(row, RemoteViews(context.packageName, R.layout.widget_rating).apply {
            val on = n <= (given ?: 0); setImageViewResource(R.id.choice, if (on) full else empty); setInt(R.id.choice, "setColorFilter", if (on) color else paint.soft); setContentDescription(R.id.choice, "$label: ${t("rating.outOf", "value" to n)}"); setOnClickPendingIntent(R.id.choice, tap(action, n))
        })
    }
    rating(WidgetTap.confidence, R.id.confidence_name, R.id.confidence, t("session.confidenceLabel"), p.confidence, paint.star, R.drawable.widget_star, R.drawable.widget_star_outline)
    rating(WidgetTap.relaxation, R.id.relaxation_name, R.id.relaxation, t("rating.relaxation"), p.relaxation, paint.heart, R.drawable.widget_heart, R.drawable.widget_heart_outline)
    // With everything in sight it goes beside the clock, or it would ask for a row more than there is.
    show(R.id.memory, p.memory != null && !whole); show(R.id.memory_beside, p.memory != null && whole); p.memory?.let { on -> buttons(if (whole) R.id.memory_beside else R.id.memory, t("memory.played") to tap(WidgetTap.memory, if (on) 0 else 1), on = 0.takeIf { on }) { t("memory.played") + if (on) ", ${t("common.selected", "count" to 1)}" else "" } }
    show(R.id.methods, p.asksMethods); if (p.asksMethods) buttons(R.id.methods, t("methods.without") to tap(WidgetTap.methods, 0), t("methods.with") to tap(WidgetTap.methods, 1), on = p.assisted?.let { if (it) 1 else 0 })
    show(R.id.note, !p.choosing)
    if (!p.choosing) words(R.id.note, p.problem ?: t("log.partsStudied", "done" to p.studied, "total" to p.count).takeIf { p.count > 1 && outcome }); ink(if (p.problem != null) paint.wrong else paint.soft, R.id.note)
    val save = t("session.saveSession") to tap(WidgetTap.save)
    if (p.choosing) {
        val back = t("common.back") to tap(WidgetTap.choose, 0)
        if (pages.size < 2) buttons(R.id.bar, back, on = 0) else buttons(R.id.bar, back, "${t("widget.moreMethods")} ›" to tap(WidgetTap.page, (page + 1) % pages.size), on = 0)
    } else if (whole) buttons(R.id.bar, save, on = 0) else buttons(R.id.bar, t(if (p.outcome) "practice.metronome" else "practice.outcome") to tap(WidgetTap.part, if (p.outcome) 0 else 1), save, on = 1)
}
