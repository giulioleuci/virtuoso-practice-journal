package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.matchesSearch
import kotlinx.serialization.Serializable



enum class PlanStatus { all, active, done }
@Serializable
data class PlanFilter(val upcomingOnly: Boolean = true, val status: PlanStatus = PlanStatus.all, val subjectId: Int? = null, val query: String = "") {
    fun finds(subjectId: Int, title: String) = (this.subjectId == null || subjectId == this.subjectId) && matchesSearch(query, title)
}

/** Tasks of the plan page: open ones first by date, then the done ones, latest first. */
fun filterPlan(tasks: List<Task>, f: PlanFilter, today: String): List<Task> = tasks.filter {
    (!f.upcomingOnly || it.date >= today) && (f.status == PlanStatus.all || it.done == (f.status == PlanStatus.done)) && f.finds(it.subjectId, it.title)
}.let { kept -> kept.filter { !it.done }.sortedBy { it.date } + kept.filter { it.done }.sortedByDescending { it.date } }
