package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.isDay
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.practice.data.Drafts

/** What a task is about is finished for good; offers to take it back. */
fun Feedback.finish(task: Task, routines: RoutineRepository, drafts: Drafts, t: Texts) = undoable(t("toast.taskFinished", "title" to task.title), { routines.finish(task, drafts.tasks()) }) { it() }

/** Suspending series and routines, and going on with them. */
@Stable
class PauseModel(private val routines: RoutineRepository, private val drafts: Drafts, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    private val running by live { routines.running() }
    fun canPause(owner: TempoOwner) = owner in running
    fun pauseOf(owner: TempoOwner) = routines.pauseOf(owner)
    /** Whether a pause has begun. */
    fun isOn(pause: Pause) = pause.from <= calendar.today

    /** The one a pause is being written for. */
    var asked by mutableStateOf<TempoOwner?>(null); private set
    var from by mutableStateOf("")
    var to by mutableStateOf("")
    /** The other ones too. */
    var all by mutableStateOf(false)
    val others by live { running.count { it != asked } }
    private val owners by live { if (all) (listOfNotNull(asked) + running).distinct() else listOfNotNull(asked) }
    private val pause by live { Pause(from, to).takeIf { isDay(from) && isDay(to) && from >= calendar.today && to >= from } }
    /** How many tasks go and how many stay; null while a day is missing. */
    val tasks by live { pause?.let { routines.pausing(owners, it, drafts.tasks()) } }
    /** With the days of the pause it has, to change them. */
    fun ask(owner: TempoOwner) { val now = pauseOf(owner); from = maxOf(now?.from.orEmpty(), calendar.today); to = now?.to.orEmpty(); all = false; asked = owner }
    fun close() { asked = null }
    fun save() = feedback.attempt(done = t("toast.paused")) { routines.pause(owners, pause!!, drafts.tasks()) }

    /** The one to go on with, while it is to be said whether the others do too. */
    var resuming by mutableStateOf<TempoOwner?>(null)
    private val paused get() = running.filter { pauseOf(it) != null }
    fun resume(owner: TempoOwner) { if ((paused - owner).isEmpty()) resume(owner, false) else resuming = owner }
    fun resume(owner: TempoOwner, all: Boolean) = feedback.attempt(done = t("toast.resumed")) { routines.pause(if (all) (paused + owner).distinct() else listOf(owner), null, drafts.tasks()) }
}
