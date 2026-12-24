package com.virtuoso.practicejournal

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.ReminderFreq
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.data.*
import com.virtuoso.practicejournal.feature.lessons.ui.inDays
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPeriod
import com.virtuoso.practicejournal.feature.progress.ui.html
import com.virtuoso.practicejournal.feature.progress.ui.summary
import com.virtuoso.practicejournal.feature.reminders.NoticeReceiver
import com.virtuoso.practicejournal.feature.reminders.arm
import com.virtuoso.practicejournal.feature.reminders.notices
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What reaches the musician outside the app: reminders and the printed summary. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class NoticesTest {
    @get:Rule val folder = TemporaryFolder()
    private val context = ApplicationProvider.getApplicationContext<Application>()
    @Before fun open() { db = Db(folder.root.resolve("journal.db").path, folder.root.resolve("clips")); db.importBackup(fixture()); shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS) }

    // Thursday 24 December 2026.
    private val evening = LocalDateTime.of(2026, 12, 24, 19, 0)
    private fun next(change: Profile.() -> Profile) = db.apply { updateProfile { it.change() } }.notices(evening).filter { it.title.isEmpty() }.map { "${it.at}" }

    @Test fun `the reminder falls on the next chosen day`() {
        val plain: Profile.() -> Profile = { copy(reminderEnabled = true, reminderTime = "18:30", recurringAlertEnabled = false, missedAlertEnabled = false, reminderFreq = ReminderFreq.daily) }
        assertEquals(listOf("2026-12-25T18:30"), next(plain)); assertEquals(listOf("2026-12-24T19:30"), next { plain().copy(reminderTime = "19:30") })
        assertEquals(listOf("2026-12-30T18:30"), next { plain().copy(reminderFreq = ReminderFreq.custom, reminderDays = listOf(3)) }); assertEquals(emptyList(), next { plain().copy(reminderEnabled = false) })
    }
    @Test fun `alarms follow the journal and show what they announce`() {
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)); context.arm(db.notices()); assertEquals(db.notices().size, alarms.scheduledAlarms.size); assertTrue(alarms.scheduledAlarms.isNotEmpty())
        context.arm(emptyList()); assertEquals(0, alarms.scheduledAlarms.size)
        NoticeReceiver().onReceive(context, Intent().putExtra("id", 2000).putExtra("title", "Virtuoso").putExtra("body", "2 tasks"))
        val shown = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications.single(); assertEquals("2 tasks", shown.extras.getCharSequence("android.text")); assertTrue(alarms.scheduledAlarms.isNotEmpty(), "the next ones are planned")
    }
    @Test fun `days to the next lesson read naturally`() {
        assertEquals(listOf("today", "tomorrow", "in 2 days", "in 5 days"), listOf(0, 1, 2, 5).map { inDays(it, Lang.en) }); assertEquals(listOf("übermorgen", "in 3 Tagen"), listOf(2, 3).map { inDays(it, Lang.de) })
        assertEquals(listOf("dopodomani", "tra 3 giorni"), listOf(2, 3).map { inDays(it, Lang.it) })
    }
    @Test fun `the printed summary shows the period and escapes what was typed`() {
        val en = I18n.of(Lang.en); val period = shiftDay(today(), -13).let { SummaryPeriod(it, today(), it) }
        db.updateProfile { it.copy(name = "Ada <b>") }; val page = db.summary(period, null, en).html(en)
        assertTrue("Ada &lt;b&gt;" in page && "Ballade No. 1" in page); assertFalse("Ada <b>" in page); assertFalse("{{" in page)
        assertTrue(en("print.noPieces") in db.summary(SummaryPeriod("2001-01-01", "2001-01-07", "2001-01-01"), null, en).html(en))
    }
}
