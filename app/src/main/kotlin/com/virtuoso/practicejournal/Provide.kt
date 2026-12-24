package com.virtuoso.practicejournal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.virtuoso.practicejournal.feature.lessons.ui.LocalLessons
import com.virtuoso.practicejournal.feature.library.ui.LocalLibrary
import com.virtuoso.practicejournal.feature.metronome.ui.LocalMetronome
import com.virtuoso.practicejournal.feature.performances.ui.LocalPerformances
import com.virtuoso.practicejournal.feature.planning.ui.LocalPlanning
import com.virtuoso.practicejournal.feature.practice.ui.LocalPractice
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import com.virtuoso.practicejournal.feature.subjects.ui.LocalSubjects

/** Hands the parts of the app to the screens drawn inside: each feature asks for its own, none for the whole. */
@Composable
fun Provide(graph: AppGraph, content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalSubjects provides graph.subjectModels, LocalQuestions provides graph.questionModels, LocalLibrary provides graph.libraryModels,
    LocalPerformances provides graph.performanceModels, LocalLessons provides graph.lessonModels, LocalPlanning provides graph.planningModels,
    LocalPractice provides graph.practiceModels, LocalMetronome provides graph.metronomeModels, content = content,
)
