package com.virtuoso.practicejournal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import com.virtuoso.practicejournal.core.ui.Dark
import com.virtuoso.practicejournal.core.ui.Light
import com.virtuoso.practicejournal.core.ui.LocalCalendar
import com.virtuoso.practicejournal.core.ui.LocalClips
import com.virtuoso.practicejournal.core.ui.LocalFeedback
import com.virtuoso.practicejournal.core.ui.LocalPalette
import com.virtuoso.practicejournal.core.ui.LocalTexts
import com.virtuoso.practicejournal.core.ui.LocalToasters
import com.virtuoso.practicejournal.feature.lessons.ui.LocalLessons
import com.virtuoso.practicejournal.feature.library.ui.LocalLibrary
import com.virtuoso.practicejournal.feature.maestro.ui.LocalMaestro
import com.virtuoso.practicejournal.feature.metronome.ui.LocalMetronome
import com.virtuoso.practicejournal.feature.performances.ui.LocalPerformances
import com.virtuoso.practicejournal.feature.planning.ui.LocalPlanning
import com.virtuoso.practicejournal.feature.practice.ui.LocalPractice
import com.virtuoso.practicejournal.feature.progress.ui.LocalProgress
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import com.virtuoso.practicejournal.feature.settings.ui.LocalSettings
import com.virtuoso.practicejournal.feature.subjects.ui.LocalSubjects
import com.virtuoso.practicejournal.feature.today.ui.LocalToday

/** Hands the parts of the app to the screens drawn inside: each feature asks for its own, none for the whole. */
@Composable
fun Provide(graph: AppGraph, content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalPalette provides if (graph.appearance.dark) Dark else Light, LocalTexts provides graph.texts, LocalCalendar provides graph.calendar, LocalFeedback provides graph.feedback, LocalToasters provides remember { mutableStateListOf() },
    LocalSubjects provides graph.subjectModels, LocalQuestions provides graph.questionModels, LocalLibrary provides graph.libraryModels,
    LocalPerformances provides graph.performanceModels, LocalLessons provides graph.lessonModels, LocalPlanning provides graph.planningModels,
    LocalPractice provides graph.practiceModels, LocalClips provides graph.practiceModels.player, LocalMetronome provides graph.metronomeModels, LocalToday provides graph.todayModels,
    LocalProgress provides graph.progressModels, LocalSettings provides graph.settingsModels, LocalMaestro provides graph.maestroModels, content = content,
)
