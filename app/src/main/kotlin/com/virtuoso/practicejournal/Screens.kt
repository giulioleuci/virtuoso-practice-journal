package com.virtuoso.practicejournal

import android.provider.Settings
import androidx.compose.runtime.Composable
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.feature.lessons.ui.EditTeacherScreen
import com.virtuoso.practicejournal.feature.lessons.ui.HomeworkScreen
import com.virtuoso.practicejournal.feature.lessons.ui.LessonsScreen
import com.virtuoso.practicejournal.feature.lessons.ui.LiveLessonScreen
import com.virtuoso.practicejournal.feature.lessons.ui.PrepareLessonScreen
import com.virtuoso.practicejournal.feature.lessons.ui.address
import com.virtuoso.practicejournal.feature.library.ui.CollectionScreen
import com.virtuoso.practicejournal.feature.library.ui.CollectionsScreen
import com.virtuoso.practicejournal.feature.library.ui.EditItemScreen
import com.virtuoso.practicejournal.feature.library.ui.ItemScreen
import com.virtuoso.practicejournal.feature.library.ui.LibraryScreen
import com.virtuoso.practicejournal.feature.library.ui.SectionScreen
import com.virtuoso.practicejournal.feature.maestro.ui.FromTextScreen
import com.virtuoso.practicejournal.feature.maestro.ui.MaestroBehaviourScreen
import com.virtuoso.practicejournal.feature.maestro.ui.MaestroHomeScreen
import com.virtuoso.practicejournal.feature.maestro.ui.MaestroScreen
import com.virtuoso.practicejournal.feature.maestro.ui.PastScreen
import com.virtuoso.practicejournal.feature.maestro.ui.PastsScreen
import com.virtuoso.practicejournal.feature.maestro.ui.SuggestedScreen
import com.virtuoso.practicejournal.feature.metronome.ui.MetronomeScreen
import com.virtuoso.practicejournal.feature.metronome.ui.RhythmsScreen
import com.virtuoso.practicejournal.feature.performances.ui.EditEventScreen
import com.virtuoso.practicejournal.feature.performances.ui.EventScreen
import com.virtuoso.practicejournal.feature.performances.ui.PerformancesScreen
import com.virtuoso.practicejournal.feature.performances.ui.ReadinessScreen
import com.virtuoso.practicejournal.feature.performances.ui.RehearsalScreen
import com.virtuoso.practicejournal.feature.performances.ui.RepertoireScreen
import com.virtuoso.practicejournal.feature.planning.ui.EditSeriesScreen
import com.virtuoso.practicejournal.feature.planning.ui.EditTaskScreen
import com.virtuoso.practicejournal.feature.planning.ui.NewTaskScreen
import com.virtuoso.practicejournal.feature.planning.ui.PlanScreen
import com.virtuoso.practicejournal.feature.planning.ui.RoutineScreen
import com.virtuoso.practicejournal.feature.practice.ui.LogScreen
import com.virtuoso.practicejournal.feature.practice.ui.Queue
import com.virtuoso.practicejournal.feature.practice.ui.SessionScreen
import com.virtuoso.practicejournal.feature.progress.ui.HistoryScreen
import com.virtuoso.practicejournal.feature.progress.ui.PrintScreen
import com.virtuoso.practicejournal.feature.progress.ui.ProgressScreen
import com.virtuoso.practicejournal.feature.questions.ui.QuestionsScreen
import com.virtuoso.practicejournal.feature.settings.ui.SettingsScreen
import com.virtuoso.practicejournal.feature.subjects.ui.StudySetupScreen
import com.virtuoso.practicejournal.feature.today.ui.LocalToday
import com.virtuoso.practicejournal.feature.today.ui.TodayScreen

@Composable
fun Show(screen: Screen) = when (screen) {
    is Screen.Today -> TodayScreen(screen.date, screen.practice)
    is Screen.Log -> LocalToday.current.let { today -> LogScreen(screen.task, screen.fromPractice, Queue({ today.next(screen.task) }, { today.start = it }, { today.offering = true })) }
    is Screen.OneSession -> SessionScreen(screen.id)
    is Screen.Lessons -> LessonsScreen()
    is Screen.LiveLesson -> LiveLessonScreen(screen.address)
    is Screen.Homework -> HomeworkScreen()
    is Screen.PrepareLesson -> PrepareLessonScreen(screen.recurrence, screen.date)
    is Screen.EditTeacher -> EditTeacherScreen(screen.id)
    is Screen.Questions -> QuestionsScreen(screen.subject)
    is Screen.Progress -> ProgressScreen()
    is Screen.History -> HistoryScreen(screen)
    is Screen.Print -> PrintScreen(screen.subject, screen.from)
    is Screen.Settings -> SettingsScreen(screen.section)
    is Screen.StudySetup -> StudySetupScreen(screen.subject)
    is Screen.Plan -> PlanScreen(screen.tab)
    is Screen.NewTask -> NewTaskScreen(screen.date ?: today(), screen.prefill, screen.repeats)
    is Screen.EditTask -> EditTaskScreen(screen.id)
    is Screen.EditSeries -> EditSeriesScreen(screen.id)
    is Screen.Routine -> RoutineScreen(screen.id, screen.event, screen.subject, screen.copy)
    Screen.Library -> LibraryScreen()
    is Screen.Item -> ItemScreen(screen.id, screen.tab)
    is Screen.EditItem -> EditItemScreen(screen.id, screen.kind)
    is Screen.Section -> SectionScreen(screen.item, screen.id)
    is Screen.Collections -> CollectionsScreen(screen.kind)
    is Screen.OneCollection -> CollectionScreen(screen.id)
    Screen.Repertoire -> RepertoireScreen()
    Screen.Performances -> PerformancesScreen()
    is Screen.Event -> EventScreen(screen.id)
    is Screen.EditEvent -> EditEventScreen(screen.id)
    is Screen.Rehearsal -> RehearsalScreen(screen.event)
    is Screen.Readiness -> ReadinessScreen(screen.event, screen.item)
    Screen.Metronome -> MetronomeScreen()
    Screen.Rhythms -> RhythmsScreen()
    Screen.MaestroHome -> MaestroHomeScreen()
    Screen.Maestro -> MaestroScreen()
    Screen.MaestroBehaviour -> MaestroBehaviourScreen()
    is Screen.FromText -> FromTextScreen(screen.homework, screen.text, screen.question)
    is Screen.Suggested -> SuggestedScreen(screen.homework, screen.id, screen.question, screen.past)
    Screen.MaestroPasts -> PastsScreen()
    is Screen.MaestroPast -> PastScreen(screen.at)
}
