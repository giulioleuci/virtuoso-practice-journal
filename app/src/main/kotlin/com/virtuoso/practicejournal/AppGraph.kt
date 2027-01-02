package com.virtuoso.practicejournal

import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Journal
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.state.Appearance
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.MetronomeDesk
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.lessons.data.LiveLesson
import com.virtuoso.practicejournal.feature.lessons.state.LessonModels
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.state.LibraryModels
import com.virtuoso.practicejournal.feature.maestro.data.Extract
import com.virtuoso.practicejournal.feature.maestro.data.KEYSTORE
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.maestro.data.Safe
import com.virtuoso.practicejournal.feature.maestro.data.connect
import com.virtuoso.practicejournal.feature.maestro.data.lookUp
import com.virtuoso.practicejournal.feature.maestro.data.models
import com.virtuoso.practicejournal.feature.maestro.data.page
import com.virtuoso.practicejournal.feature.maestro.data.readPage
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Send
import com.virtuoso.practicejournal.feature.maestro.state.MaestroDesk
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.metronome.state.MetronomeModels
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.performances.state.PerformanceModels
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineSharing
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.planning.state.PlanningModels
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.practice.state.PracticeModels
import com.virtuoso.practicejournal.feature.progress.data.ProgressRepository
import com.virtuoso.practicejournal.feature.progress.state.ProgressModels
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.questions.state.QuestionModels
import com.virtuoso.practicejournal.feature.reminders.data.Reminders
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.settings.data.Backup
import com.virtuoso.practicejournal.feature.settings.data.latestRelease
import com.virtuoso.practicejournal.feature.settings.state.SettingsModels
import com.virtuoso.practicejournal.feature.settings.state.UpdatesModel
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import com.virtuoso.practicejournal.feature.subjects.state.SubjectModels
import com.virtuoso.practicejournal.feature.today.state.TodayModels
import com.virtuoso.practicejournal.feature.widget.state.WidgetModel
import kotlin.random.Random

/**
 * What the app is made of, put together by hand: each part is given what it needs and reaches for nothing else. Every table goes to the feature that
 * owns it; what one feature needs of another it asks of its repository. `random`: from 0 to 1, for the draws of the routines and of the rehearsals; `release`: see [UpdatesModel]. `maestroStorage`, `safe`, `connect` and `listModels` are for Maestro AI: its own file, how its key is kept, the only ways to a provider, and the one to the open catalogues (`page`).
 */
class AppGraph(
    journal: Journal, clips: ClipStore, storage: Storage, val clock: Clock = Clock(), random: () -> Double = Random::nextDouble, maestroStorage: Storage, safe: Safe = KEYSTORE,
    connect: (Endpoint, String) -> Send = ::connect, listModels: suspend (Endpoint, String) -> List<String>? = ::models, page: suspend (String) -> String? = ::page, release: () -> String? = ::latestRelease,
) {
    private val db = journal.db
    val profiles = ProfileRepository(journal.profile)
    val texts = Texts(profiles)
    val appearance = Appearance(profiles)
    val calendar = Calendar(clock, profiles)
    val feedback = Feedback(texts)
    val desk = MetronomeDesk(profiles)

    val subjects = SubjectRepository(db, journal.subjects, journal.techniques, profiles, clock)
    val sessions = SessionRepository(journal.sessions, journal.recordings, clips, clock)
    val library = LibraryRepository(db, journal.library, journal.segments, journal.collections, journal.collectionItems, subjects, sessions, clock) { listOf(tasks, questions, performances, lessons) }
    val questions: QuestionRepository = QuestionRepository(journal.helpRequests, library, clock)
    val performances: PerformanceRepository = PerformanceRepository(db, journal.performances, journal.performanceItems, library, profiles, clock) { routines.follow(it) }
    val tempo = TempoRepository(db, journal.tasks, journal.series, journal.studyRoutines, journal.tempoProgressions, library, sessions, clock)
    val tasks: TaskRepository = TaskRepository(db, journal.tasks, journal.series, journal.studyRoutines, journal.tempoProgressions, library, sessions, profiles, tempo, performances, clock)
    val routines: RoutineRepository = RoutineRepository(db, journal.studyRoutines, journal.tasks, journal.tempoProgressions, library, sessions, profiles, tempo, tasks, performances, clock, random)
    val sharing = RoutineSharing(db, routines, library, subjects, clock)
    val lessons: LessonRepository = LessonRepository(db, journal.recurrences, journal.lessons, journal.assignments, subjects, library, tasks, clock)
    val log = SessionLog(db, sessions, tasks, tempo, library, subjects, questions, clips, clock)
    val progress = ProgressRepository(sessions, tasks, library, subjects, lessons, performances, profiles, clock)
    val reminders = Reminders(profiles, tasks, sessions, texts::current, clock)
    val backup = Backup(journal, clips, clock)

    private val drafts = Drafts(storage)
    val liveLesson = LiveLesson(storage)

    private val maestroStore = MaestroStore(maestroStorage, safe)
    private val extract = Extract(tasks, sessions, library, subjects, lessons, questions, performances, routines, profiles, clock, { texts.lang }, { maestroStore.behaviour.musician(maestroStore.about) }) { maestroStore.behaviour.within(profiles::shows) }
    val maestroDesk = MaestroDesk(maestroStore, extract, profiles, liveLesson, clock, connect) { links -> listOfNotNull(lookUp(texts.lang.code, page), readPage(links, page)) }

    // What the screens are given: state to draw and what can be done with it.
    val subjectModels = SubjectModels(subjects, library, feedback, texts)
    val questionModels = QuestionModels(questions, library, subjects, profiles, feedback, texts)
    val libraryModels = LibraryModels(library, subjects, sessions, questions, profiles, calendar, feedback, texts)
    val performanceModels = PerformanceModels(performances, routines, library, sessions, subjects, questions, log, profiles, clock, random, calendar, feedback, texts)
    val lessonModels = LessonModels(lessons, subjects, questions, library, sessions, tasks, performances, liveLesson, profiles, calendar, feedback, texts)
    val planningModels = PlanningModels(tasks, routines, sharing, tempo, performances, library, subjects, sessions, lessons, profiles, drafts, storage, calendar, feedback, texts)

    val practiceModels = PracticeModels(log, drafts, clips, sessions, tasks, routines, tempo, library, subjects, questions, profiles, desk, clock, calendar, feedback, texts)
    val metronomeModels = MetronomeModels(desk, profiles, feedback, texts)
    val maestroModels = MaestroModels(maestroStore, maestroDesk, extract, profiles, tasks, library, lessons, questions, subjects, routines, performances, libraryModels, planningModels, performanceModels, listModels, clock, calendar, feedback, texts)
    val todayModels = TodayModels(maestroModels, tasks, sessions, log, library, subjects, routines, questions, lessons, drafts, profiles, calendar, feedback, texts)
    val widget = WidgetModel(practiceModels, todayModels, drafts, tasks, desk, appearance, texts)
    val progressModels = ProgressModels(progress, sessions, tasks, library, subjects, lessons, profiles, calendar, feedback, texts)
    /** The one gate of the builds for a store, which forbids or repeats an app that offers its own updates. */
    private val updates = if (BuildConfig.STORE) null else UpdatesModel(storage, profiles, BuildConfig.VERSION_NAME, release, feedback, texts)
    val settingsModels = SettingsModels(profiles, subjects, sessions, backup, drafts, liveLesson, maestroStore, appearance, calendar, updates, feedback, texts)
    val shell = ShellModel(profiles, routines, reminders, maestroDesk, calendar)

    init { db.onFailure = { feedback.toast(texts("errors.couldNotSave")) } }
}
