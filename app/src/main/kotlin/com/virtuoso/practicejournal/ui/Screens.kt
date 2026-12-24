package com.virtuoso.practicejournal.ui

import android.provider.Settings
import androidx.compose.runtime.Composable

@Composable
fun Show(screen: Screen) = when (screen) {
    is Screen.Today -> TodayScreen(screen.date, screen.practice)
    is Screen.Log -> LogScreen(screen.task, screen.fromPractice)
    is Screen.OneSession -> SessionScreen(screen.id)
    is Screen.Lessons -> LessonsScreen()
    is Screen.LiveLesson -> LiveLessonScreen(screen)
    is Screen.Homework -> HomeworkScreen()
    is Screen.Progress -> ProgressScreen()
    is Screen.History -> HistoryScreen(screen)
    is Screen.Print -> PrintScreen(screen.subject)
    is Screen.Settings -> SettingsScreen(screen.section)
    is Screen.StudySetup -> StudySetupScreen(screen.subject)
    is Screen.Plan -> PlanScreen(screen.tab)
    is Screen.NewTask -> NewTaskScreen(screen.date ?: today(), screen.prefill)
    is Screen.BulkTasks -> BulkScreen(screen.subject)
    is Screen.EditTask -> EditTaskScreen(screen.id)
    is Screen.Routine -> RoutineScreen(screen.id)
    Screen.Library -> LibraryScreen()
    is Screen.Item -> ItemScreen(screen.id, screen.tab)
    is Screen.Section -> SectionScreen(screen.item, screen.id)
    is Screen.Collections -> CollectionsScreen(screen.kind)
    is Screen.OneCollection -> CollectionScreen(screen.id)
    is Screen.Repertoire -> RepertoireScreen(screen.performances)
    is Screen.Event -> EventScreen(screen.id)
    is Screen.Readiness -> ReadinessScreen(screen.event, screen.item)
    Screen.Metronome -> MetronomeScreen()
    Screen.Rhythms -> RhythmsScreen()
}
