package com.virtuoso.practicejournal

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.ReminderFreq
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.lessons.ui.inDays
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPeriod
import com.virtuoso.practicejournal.feature.progress.ui.html
import com.virtuoso.practicejournal.feature.reminders.NoticeReceiver
import com.virtuoso.practicejournal.feature.reminders.arm
import com.virtuoso.practicejournal.feature.widget.PracticeWidget
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    private fun next(change: Profile.() -> Profile) = graph.apply { profiles.update { it.change() } }.reminders.notices(evening).filter { it.title.isEmpty() }.map { "${it.at}" }

    @Test fun `the reminder falls on the next chosen day`() {
        val plain: Profile.() -> Profile = { copy(reminderEnabled = true, reminderTime = "18:30", recurringAlertEnabled = false, missedAlertEnabled = false, reminderFreq = ReminderFreq.daily) }
        assertEquals(listOf("2026-12-25T18:30"), next(plain)); assertEquals(listOf("2026-12-24T19:30"), next { plain().copy(reminderTime = "19:30") })
        assertEquals(listOf("2026-12-30T18:30"), next { plain().copy(reminderFreq = ReminderFreq.custom, reminderDays = listOf(3)) }); assertEquals(emptyList(), next { plain().copy(reminderEnabled = false) })
        assertEquals(emptyList(), next { plain().copy(reminderFreq = ReminderFreq.custom, reminderDays = listOf(9)) }, "a day there is not, from a damaged backup")
    }
    @Test fun `alarms follow the journal and show what they announce`() {
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)); context.arm(graph.reminders.notices()); assertEquals(graph.reminders.notices().size, alarms.scheduledAlarms.size); assertTrue(alarms.scheduledAlarms.isNotEmpty())
        context.arm(emptyList()); assertEquals(0, alarms.scheduledAlarms.size)
        NoticeReceiver().onReceive(context, Intent().putExtra("id", 2000).putExtra("title", "Virtuoso").putExtra("body", "2 tasks"))
        val shown = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications.single(); assertEquals("2 tasks", shown.extras.getCharSequence("android.text")); assertTrue(alarms.scheduledAlarms.isNotEmpty(), "the next ones are planned")
    }
    @Test fun `the reminder lists what is open, and can be put off or acted on`() {
        val manager = shadowOf(context.getSystemService(NotificationManager::class.java)); val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)); val open = graph.todayModels.list.filter { !it.done }; val ring = { intent: Intent -> NoticeReceiver().onReceive(context, intent) }
        ring(Intent().putExtra("id", 1000)); val shown = manager.allNotifications.single(); assertTrue(open.all { it.title in "${shown.extras.getCharSequence("android.bigText")}" })
        assertEquals(listOf("Start", "In an hour"), shown.actions.map { "${it.title}" }); assertEquals(open.first().id, shadowOf(shown.actions[0].actionIntent).savedIntent.getIntExtra("task", 0)); assertEquals(0, shadowOf(shown.contentIntent).savedIntent.getIntExtra("task", -1))
        val before = alarms.scheduledAlarms.size; ring(shadowOf(shown.actions[1].actionIntent).savedIntent); assertEquals(0, manager.size()); assertEquals(before + 1, alarms.scheduledAlarms.size)
        context.arm(graph.reminders.notices()); assertEquals(before + 1, alarms.scheduledAlarms.size, "a change of the journal keeps the one put off")
        graph.tasks.setDone(open.map { it.id }, true); ring(Intent().putExtra("id", 1001)); assertTrue(manager.allNotifications.single().actions.isNullOrEmpty())
        manager.setNotificationsEnabled(true); manager.allNotifications; context.getSystemService(NotificationManager::class.java).cancelAll(); graph.profiles.update { it.copy(reminderEnabled = false) }; ring(Intent().putExtra("id", 1001)); assertEquals(0, manager.size())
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
        assertEquals(listOf("today", "tomorrow", "in 2 days", "in 5 days"), listOf(0, 1, 2, 5).map { inDays(it, Lang.en) }); assertEquals(listOf("übermorgen", "in 3 Tagen"), listOf(2, 3).map { inDays(it, Lang.de) })
        assertEquals(listOf("dopodomani", "tra 3 giorni"), listOf(2, 3).map { inDays(it, Lang.it) })
    }
    @Test fun `the printed summary shows the period and escapes what was typed`() {
        val en = I18n.of(Lang.en); val period = shiftDay(graph.clock.today(), -13).let { SummaryPeriod(it, graph.clock.today(), it) }
        graph.profiles.update { it.copy(name = "Ada <b>") }; val page = graph.progress.summary(period, null, en).html(en)
        assertTrue("Ada &lt;b&gt;" in page && "Ballade No. 1" in page); assertFalse("Ada <b>" in page); assertFalse("{{" in page)
        assertTrue(en("print.noPieces") in graph.progress.summary(SummaryPeriod("2001-01-01", "2001-01-07", "2001-01-01"), null, en).html(en))
    }
}
