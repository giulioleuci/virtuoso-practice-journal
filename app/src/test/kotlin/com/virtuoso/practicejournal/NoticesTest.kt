package com.virtuoso.practicejournal

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.ReminderFreq
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.relativeDay
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPeriod
import com.virtuoso.practicejournal.feature.progress.ui.html
import com.virtuoso.practicejournal.feature.reminders.NoticeReceiver
import com.virtuoso.practicejournal.feature.reminders.arm
import com.virtuoso.practicejournal.feature.reminders.domain.reminderOf
import com.virtuoso.practicejournal.feature.widget.PracticeWidget
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What reaches the musician outside the app: reminders and the printed summary. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoticesTest {
    private val context = ApplicationProvider.getApplicationContext<App>(); private val graph get() = context.graph
    @Before fun open() { graph.backup.import(fixture()); shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS) }

    // Thursday 24 December 2026.
    private val evening = LocalDateTime.of(2026, 12, 24, 19, 0)
    private fun next(change: Profile.() -> Profile) = graph.apply { profiles.update { it.change() } }.reminders.next(evening)?.toString()

    @Test fun `the reminder falls on the next chosen day`() {
        val plain: Profile.() -> Profile = { copy(reminderEnabled = true, reminderTime = "18:30", reminderFreq = ReminderFreq.daily) }
        assertEquals("2026-12-25T18:30", next(plain)); assertEquals("2026-12-24T19:30", next { plain().copy(reminderTime = "19:30") })
        assertEquals("2026-12-30T18:30", next { plain().copy(reminderFreq = ReminderFreq.custom, reminderDays = listOf(3)) }); assertNull(next { plain().copy(reminderEnabled = false) })
        assertNull(next { plain().copy(reminderFreq = ReminderFreq.custom, reminderDays = listOf(9)) }, "a day there is not, from a damaged backup")
    }
    private val en = I18n.of(Lang.en); private val profile = Profile(name = "A", lang = Lang.default)
    private fun tasks(n: Int, change: Task.() -> Task = { this }) = List(n) { Task(id = it + 1, date = "2026-12-24", subjectId = 1, title = "Task ${it + 1}").change() }
    private fun said(profile: Profile, tasks: List<Task> = emptyList(), rest: Boolean = false, missed: Int? = null, last: String? = "2026-12-22", behind: List<Pair<String, Int>> = emptyList(), streak: Int = 0) = reminderOf(profile, tasks, rest, missed, last, behind, streak, en)?.body?.lines()
    @Test fun `the reminder tells what is true and was asked for`() {
        assertEquals(listOf("Today:") + List(5) { "• Task ${it + 1}" }, said(profile, tasks(5))); assertEquals("and 1 more", said(profile, tasks(6))!!.last())
        assertNull(said(profile, tasks(2) { copy(done = true) }), "all done"); assertNull(said(profile, tasks(2) { copy(skipped = true) }), "all left out"); assertNull(said(profile.copy(reminderTasks = false), tasks(2)))
        assertEquals(listOf("Nothing is planned for today."), said(profile)); assertNull(said(profile, rest = true)); assertNull(said(profile.copy(reminderEmptyDays = false)))
        val missing = profile.copy(missedAlertEnabled = true, reminderTasks = false, reminderEmptyDays = false); val names = listOf("Ballade" to 3, "Scale" to 2, "Study" to 1)
        assertNull(said(missing, missed = 2, behind = names)); assertNull(said(missing, missed = null)); assertNull(said(missing.copy(missedAlertEnabled = false), missed = 9)); assertEquals(listOf("Last practice: Tue, Dec 22. Furthest behind: Ballade (3 times), Scale (2)."), said(missing, missed = 3, behind = names))
        assertEquals(listOf("Last practice: Tue, Dec 22."), said(missing, missed = 3)); assertEquals(listOf("Furthest behind: Scale (1 time)."), said(missing, missed = 3, last = null, behind = listOf("Scale" to 1))); assertEquals(listOf("Planned practice days missed in a row: 3"), said(missing, missed = 3, last = null))
        val all = said(profile.copy(missedAlertEnabled = true, reminderIncludeContext = true), tasks(1), missed = 4, streak = 12); assertEquals(listOf("Today:", "• Task 1", "Last practice: Tue, Dec 22.", "Continuity: 12 days"), all)
        assertNull(said(profile.copy(reminderIncludeContext = true), tasks(1) { copy(done = true) }, streak = 12), "the days alone are no reason to ring")
        assertEquals(listOf("Time for your daily practice.", "Scales!"), listOf(null, " Scales! ").map { reminderOf(profile.copy(reminderCustomTitle = it), tasks(1), false, null, null, emptyList(), 0, en)!!.title })
    }
    @Test fun `the reminder finds in the journal who is furthest behind`() {
        val bench = Bench().apply { graph.subjects.initialize(profile.copy(onboarded = true, missedAlertEnabled = true, reminderTasks = false, countedHolidays = Holiday.entries), emptyList()) }; val own = bench.graph
        fun on(day: String) { val at = LocalDateTime.parse("${day}T18:00").atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(); bench.clock = { at }; own.calendar.follow() }
        on("2026-12-07"); val subject = own.subjects.createSubject("Piano", SubjectType.instrument); fun series(title: String, vararg days: Int) = own.tasks.createSeries(Task(date = "2026-12-07", subjectId = subject, title = title).repeated(TaskRecurrence(RecurrenceKind.weekdays, days.toList(), startDate = "2026-12-07")))
        fun log(day: String) = bench.journal.sessions.add(Session(date = day, subjectId = subject, marks = emptyList(), createdAt = 0))
        fun said(day: String): String? { on(day); return own.reminders.message(own.todayModels.list)?.body }
        val scales = series("Scales", 1, 3, 5); series("Bach", 2, 3); series("Reading", 6); log("2026-12-07"); own.tasks.setDone(listOf(scales), true)
        assertNull(said("2026-12-09"), "one day missed"); assertEquals("Last practice: Mon, Dec 7. Furthest behind: Scales (2 times), Bach (2).", said("2026-12-12"));
        log("2026-12-14"); assertNull(said("2026-12-14"), "practiced today"); assertEquals(listOf("Nothing is planned for today.", "Last practice: Mon, Dec 14. Furthest behind: Scales (5 times), Bach (4)."), said("2026-12-20")?.lines())
        val exam = own.performances.save(PerformanceEvent(name = "Exam", kind = PerformanceKind.exam, date = "2026-12-16"), emptyList()).id; assertEquals("Last practice: Mon, Dec 14. Furthest behind: Scales (4 times), Bach (3).", said("2026-12-20")?.lines()?.last()); own.performances.remove(exam)
        own.routines.pause(own.routines.running(), Pause("2026-12-20", "2026-12-23"), emptySet()); assertNull(said("2026-12-20"), "a paused day");
    }
    @Test fun `the alarm follows the settings, and those of before are taken back`() {
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)); graph.profiles.update { it.copy(reminderEnabled = true) }; context.arm(graph.reminders.next()); assertEquals(1, alarms.scheduledAlarms.size)
        val old = android.app.PendingIntent.getBroadcast(context, 2003, Intent(context, NoticeReceiver::class.java).putExtra("id", 2003), android.app.PendingIntent.FLAG_IMMUTABLE); context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC_WAKEUP, 1, old)
        NoticeReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED)); assertEquals(1, alarms.scheduledAlarms.size); context.arm(null); assertEquals(0, alarms.scheduledAlarms.size)
        // The end of a timed block brings its own words.
        NoticeReceiver().onReceive(context, Intent().putExtra("id", 3000).putExtra("title", "Virtuoso").putExtra("body", "Time is up")); val shown = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications.single(); assertEquals("Time is up", shown.extras.getCharSequence("android.text"))
    }
    @Test fun `the reminder lists what is open, and can be put off or acted on`() {
        val manager = shadowOf(context.getSystemService(NotificationManager::class.java)); val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)); graph.profiles.update { it.copy(reminderEnabled = true) }; val open = graph.todayModels.list.filter { !it.done && it.skipped != true }; val ring = { intent: Intent -> NoticeReceiver().onReceive(context, intent) }
        ring(Intent().putExtra("id", 1000)); val shown = manager.allNotifications.single(); assertTrue(open.take(5).all { it.title in "${shown.extras.getCharSequence("android.bigText")}" })
        assertEquals(listOf("Start", "In an hour"), shown.actions.map { "${it.title}" }); assertEquals(open.first().id, shadowOf(shown.actions[0].actionIntent).savedIntent.getIntExtra("task", 0)); assertEquals(0, shadowOf(shown.contentIntent).savedIntent.getIntExtra("task", -1))
        val before = alarms.scheduledAlarms.size; ring(shadowOf(shown.actions[1].actionIntent).savedIntent); assertEquals(0, manager.size()); assertEquals(before + 1, alarms.scheduledAlarms.size)
        context.arm(graph.reminders.next()); assertEquals(before + 1, alarms.scheduledAlarms.size, "a change of the journal keeps the one put off")
        graph.tasks.setDone(open.map { it.id }, true); ring(Intent().putExtra("id", 1001)); assertEquals(0, manager.size(), "nothing left to say")
        graph.tasks.setDone(open.map { it.id }, false); graph.profiles.update { it.copy(reminderEnabled = false) }; ring(Intent().putExtra("id", 1001)); assertEquals(0, manager.size())
    }
    @Test fun `the widget is drawn in every state and size`() {
        val manager = android.appwidget.AppWidgetManager.getInstance(context); val shadow = shadowOf(manager); val id = shadow.createWidget(PracticeWidget::class.java, com.virtuoso.practicejournal.R.layout.widget)
        fun words(view: android.view.View = shadow.getViewFor(id)): List<String> = if (view.visibility != android.view.View.VISIBLE) emptyList() else if (view is android.view.ViewGroup) (0 until view.childCount).flatMap { words(view.getChildAt(it)) } else listOf("${(view as? android.widget.TextView)?.text ?: view.contentDescription}")
        fun tap(name: String, n: Int = 0) { PracticeWidget().onReceive(context, Intent("$name:$n").putExtra("n", n)); shadowOf(android.os.Looper.getMainLooper()).idle() }
        fun height(dp: Int) { manager.updateAppWidgetOptions(id, android.os.Bundle().apply { putInt("appWidgetMaxHeight", dp); putInt("appWidgetMinHeight", dp) }); PracticeWidget().onAppWidgetOptionsChanged(context, manager, id, android.os.Bundle()) }
        PracticeWidget().onUpdate(context, manager, intArrayOf(id)); height(400); val open = graph.todayModels.list.first { !it.done }
        assertTrue(words().containsAll(listOf(open.title, "Practice", "Open")), "${words()}"); height(100); assertTrue(words().count { it == "Open" } == 1); tap("page", 1); assertFalse(open.title in words())
        height(460); tap("practice", open.id); assertTrue(words().containsAll(listOf(open.title, "Start", "Quality *", "Relaxation", "Save session", "Pause", "Open app")), "${words()}")
        height(250); assertFalse("Quality *" in words()); assertEquals(graph.library[open.itemId]?.memorized == true, "From memory" in words().also { tap("part", 1) } + words()); height(460); height(250); assertTrue("Quality *" in words()); assertFalse("Start" in words()); tap("save"); assertTrue(words().any { it.startsWith("Rate the") || it.startsWith("Pick") }, "${words()}")
        graph.subjects.setPracticeModifiers(open.subjectId, (1..9).map { "Method $it" }); shadowOf(android.os.Looper.getMainLooper()).idle()
        tap("choose", 1); assertTrue(words().containsAll(listOf("Methods", "Back")), "${words()}"); assertFalse("Save session" in words()); assertTrue("Method 9" !in words()); tap("page", 1); assertTrue("Method 9" in words() || "More ›" in words(), "${words()}"); tap("page", 0)
        tap("method", 0); assertTrue("✓  Method 1" in words(), "${words()}"); tap("choose", 0); assertTrue("Methods · 1" in words(), "${words()}")
        graph.profiles.update { it.copy(lang = Lang.it) }; shadowOf(android.os.Looper.getMainLooper()).idle(); assertTrue("Salva sessione" in words(), "it follows the language of the app: ${words()}"); tap("leave"); assertTrue(open.title in words() || "Oggi" in words().first())
    }
    @Test fun `days to the next lesson read naturally`() {
        assertEquals(listOf("today", "tomorrow", "in 2 days", "in 5 days"), listOf(0, 1, 2, 5).map { relativeDay(it, Lang.en) }); assertEquals(listOf("übermorgen", "in 3 Tagen"), listOf(2, 3).map { relativeDay(it, Lang.de) })
        assertEquals(listOf("dopodomani", "tra 3 giorni"), listOf(2, 3).map { relativeDay(it, Lang.it) })
    }
    @Test fun `the printed summary shows the period and escapes what was typed`() {
        val en = I18n.of(Lang.en); val period = shiftDay(graph.clock.today(), -13).let { SummaryPeriod(it, graph.clock.today(), it) }
        graph.profiles.update { it.copy(name = "Ada <b>") }; val page = graph.progress.summary(period, null, en).html(en)
        assertTrue("Ada &lt;b&gt;" in page && "Ballade No. 1" in page); assertFalse("Ada <b>" in page); assertFalse("{{" in page)
        assertTrue(en("print.noPieces") in graph.progress.summary(SummaryPeriod("2001-01-01", "2001-01-07", "2001-01-01"), null, en).html(en))
    }
}
