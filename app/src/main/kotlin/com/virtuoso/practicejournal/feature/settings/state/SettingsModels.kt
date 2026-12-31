package com.virtuoso.practicejournal.feature.settings.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.ThemeMode
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.state.Appearance
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LiveLesson
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.data.FREE
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.settings.data.Backup
import com.virtuoso.practicejournal.feature.settings.domain.Sample
import com.virtuoso.practicejournal.feature.settings.domain.practiceCsv
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** The musician's settings and the journal as a whole, and the first launch. `updates`: null in an app from a store, which updates it. */
@Stable
class SettingsModels(
    private val profiles: ProfileRepository, private val subjects: SubjectRepository, private val sessions: SessionRepository, private val backup: Backup, private val drafts: Drafts, private val liveLesson: LiveLesson, private val maestro: MaestroStore,
    private val appearance: Appearance, private val calendar: Calendar, val updates: UpdatesModel?, private val feedback: Feedback, private val t: Texts,
) {
    /** Null until the onboarding ends. */
    val profile by live { profiles.profile }
    fun change(change: (Profile) -> Profile) { feedback.attempt { profiles.update(change) } }
    fun rename(name: String) = feedback.attempt(done = t("toast.nameSaved")) { profiles.update { it.copy(name = name.trim()) } }
    fun remind(on: Boolean, allowed: Boolean = true) = if (allowed) change { it.copy(reminderEnabled = on) } else feedback.toast(t("profile.reminderPermissionDenied"))

    // `share` gets the name and the content of a file.
    fun export(share: (String, String) -> Unit) { feedback.attempt(done = t("toast.exported")) { share("virtuoso-${calendar.today}.json", backup.export()) } }
    fun exportCsv(from: String, to: String, share: (String, String) -> Unit) { feedback.attempt(done = t("toast.csvExported")) {
        val (logged, marks) = practiceCsv(sessions.between(from.orNull(), to.orNull())); share("practice-sessions-${calendar.today}.csv", logged); share("practice-marks-${calendar.today}.csv", marks)
    } }
    /** Replaces the journal with the one of a file; what is wrong in it throws, and nothing changes. */
    fun import(text: String) { val s = backup.import(text); forget(); feedback.toast(if (s.recordings > 0) t("toast.importedClips", "available" to s.available, "missing" to s.recordings - s.available) else t("toast.imported")) }
    /** Whether there is nothing a backup would keep. */
    val isEmpty by live { backup.isEmpty }
    fun loadSample(sample: Sample) = feedback.attempt(t("profile.sampleFailed"), t("toast.sampleDataCreated")) { backup.loadSample(sample); forget() }
    /** What is being written names records of the journal replaced, others in the new one. The practice of a task knows its own. */
    private fun forget() { drafts[FREE] = null; liveLesson.clear(); maestro.forgetResults() }
    /** Without a profile the app starts over from its first screen. */
    fun wipe() { if (feedback.attempt { backup.wipe() }) { drafts.clear(); liveLesson.clear(); maestro.wipe(); feedback.clear() } }

    fun onboarding() = OnboardingModel(subjects, appearance, feedback, t)
}

/** First launch: language, name, parts of the app, days off, what is studied. */
@Stable
class OnboardingModel(private val subjects: SubjectRepository, private val appearance: Appearance, feedback: Feedback, private val t: Texts) {
    val language get() = t.lang
    fun speak(lang: Lang) { t.picked = lang }
    val theme get() = appearance.mode
    fun paint(theme: ThemeMode) { appearance.picked = theme }
    /** The parts of the app that are on: at first, all that do not have to be asked for. */
    var shown by mutableStateOf(Feature.entries.filterNot { it.optIn }); private set
    fun show(feature: Feature, on: Boolean) { shown = if (on) shown + feature else shown - feature }
    /** The holidays to count like any other day: none until switched off. */
    var counted by mutableStateOf(emptyList<Holiday>()); private set
    fun setOff(holiday: Holiday, on: Boolean) { counted = if (on) counted - holiday else counted + holiday }
    /** Name and kind of the first subjects. */
    var chosen by mutableStateOf(emptyList<Pair<String, SubjectType>>()); private set
    fun has(name: String) = chosen.any { it.first == name }
    fun toggle(name: String, type: SubjectType) { chosen = if (has(name)) chosen.filter { it.first != name } else chosen + (name to type) }
    /** Adds a subject typed by hand; false when there is nothing to add, or it is there already. */
    fun add(typed: String, type: SubjectType): Boolean {
        val name = typed.trim(); val isNew = name.isNotEmpty() && chosen.none { it.first.equals(name, true) }
        if (isNew) chosen += name to type
        return isNew
    }
    private val once = SaveOnce(feedback)
    fun finish(name: String) = once {
        subjects.initialize(Profile(name = name.trim().ifEmpty { t("onb.defaultName") }, lang = t.lang, reminderDays = (0..6).toList(), reminderEnabled = false, onboarded = true, countedHolidays = counted.ifEmpty { null }, theme = appearance.picked).let { Feature.entries.fold(it) { profile, part -> profile.show(part, part in shown) } }, chosen.map { (subject, type) -> Subject(name = subject, type = type, createdAt = 0) })
    }
}
