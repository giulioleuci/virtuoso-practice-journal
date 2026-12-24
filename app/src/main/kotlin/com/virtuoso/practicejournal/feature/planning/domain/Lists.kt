package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.matchesSearch
import kotlinx.serialization.Serializable



enum class PlanStatus { all, active, done }
@Serializable
data class PlanFilter(val seriesOnly: Boolean = false, val upcomingOnly: Boolean = true, val status: PlanStatus = PlanStatus.all, val subjectId: Int? = null, val query: String = "")

/** Tasks of the plan page: open ones first by date, then the done ones, latest first. A series root is dated at its start, so "from today" would hide every running series. */
fun filterPlan(tasks: List<Task>, f: PlanFilter, today: String): List<Task> = tasks.filter {
    (!f.seriesOnly || it.recurrence != null) && (!f.upcomingOnly || it.recurrence != null || it.date >= today) && (f.status == PlanStatus.all || it.done == (f.status == PlanStatus.done)) &&
        (f.subjectId == null || it.subjectId == f.subjectId) && matchesSearch(f.query, it.title)
}.let { kept -> kept.filter { !it.done }.sortedBy { it.date } + kept.filter { it.done }.sortedByDescending { it.date } }
