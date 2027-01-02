package com.virtuoso.practicejournal

import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.SectionRepetitions
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.difference
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.TempoAccepted
import com.virtuoso.practicejournal.feature.planning.domain.TempoChangeRequest
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.parseRoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.progress.domain.ProgressFilter
import java.util.TimeZone
import java.util.zip.GZIPInputStream
import kotlin.test.assertTrue
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Test

/** Weeks of use recorded from the TypeScript app this one replaces: every operation must leave the same rows behind and every read must find the same. */
class ScenarioTest {
    private val zone = TimeZone.getDefault()
    @After fun restore() { TimeZone.setDefault(zone) }

    private val app = Bench(); private val journal = app.journal; private val graph = app.graph
    private var removed: (() -> Unit)? = null
    private fun JsonElement?.has(name: String) = (this as? JsonObject)?.get(name).let { it != null && it != JsonNull }
    private inline fun <reified T> JsonElement?.to(): T = json.decodeFromJsonElement(this ?: JsonNull)
    private inline fun <reified T> T.js(): JsonElement = json.encodeToJsonElement(this)
    private operator fun JsonElement.get(name: String) = jsonObject[name]
    private operator fun JsonElement.get(i: Int) = jsonArray[i]
    private inline fun <reified T> T.patched(patch: JsonObject): T = JsonObject(js().jsonObject + patch).to()
    private fun entries(list: JsonElement?): JsonElement = JsonArray(list!!.jsonArray.map { JsonObject(mapOf("layers" to JsonArray(emptyList()), "techniques" to JsonArray(emptyList())) + it.jsonObject) })

    private fun skips(from: JsonElement) = SkipChoice(from["skipLevels"].to(), from["skipWindow"].to(), from["skipRunDays"].to())
    /** There a series had the id of its first task, which the steps recorded after it name: given to this one too. */
    private fun firstTask(series: Int): Int {
        val days = journal.tasks.ids("{seriesId} = ?", series); val own = journal.series[series]!!
        journal.series.delete(series); journal.series.add(own.copy(id = days[0])); journal.tasks.updateAll(days) { it.copy(seriesId = days[0]) }
        return days[0]
    }

    private fun run(op: String, a: JsonElement): JsonElement = when (op) {
        "reads" -> a[0].to<String>().let { d -> buildJsonObject {
            put("hints", JsonObject(graph.tasks.methodHints(d).entries.associate { (id, hints) -> "$id" to JsonArray(hints.map { h -> buildJsonObject { put("segmentId", h.segmentId); put("with", h.with.js()); put("methods", h.methods.js()) } }) }))
            put("progress", JsonObject(graph.tasks.dayProgress(d).entries.associate { (id, p) -> "$id" to buildJsonObject { put("attained", p.attained); put("confidence", p.confidence); put("relaxation", p.relaxation) } }))
            put("days", graph.sessions.practiceDays(shiftDay(d, -20), d).js())
        } }
        "marks" -> journal.tasks[a[0].to<Int>()]!!.let { t -> graph.sessions.lastMarks(t.id, t.itemId, t.plan.sectionIds(), t.date).js() }
        "weekly" -> JsonArray(graph.progress.progressWeeks(ProgressFilter(), 6, a[0].to()).map { w -> buildJsonArray { add(w.weekKey); add(w.bpm); add(w.activeDays); add(w.goalRate) } })
        "createTask" -> (JsonObject(mapOf("done" to JsonPrimitive(false), "createdAt" to JsonPrimitive(0)) + a.jsonObject) as JsonElement).let { t -> val task = t.to<Task>(); t["recurrence"].to<TaskRecurrence?>()?.let { graph.tasks.createSeries(task.repeated(it).copy(tempoRule = t["tempoRule"].to()).with(skips(t))).let(::firstTask) } ?: graph.tasks.createTask(task) }.js()
        "log" -> a["target"]!!.let { t -> a["input"]!!.let { i -> graph.log.logSession(
            SessionTarget(t["id"].to(), t["subjectId"].to(), t["linkType"].to(), t["itemId"].to(), t["collectionId"].to(), t["title"].to(), t["plan"].to()),
            SessionInput(i["date"].to(), i["marks"].to(), i["notes"].to(), i["durationMs"].to(), clips = i["clips"]?.jsonArray.orEmpty().map { AudioDraft(uid = it["uid"].to(), mimeType = it["mimeType"].to(), durationMs = it["durationMs"].to()) }, question = i["helpText"].to()),
        ).js() } }
        // There one form changed a task and its series; here each has its own.
        "updateTask" -> { val patch = a["patch"]!!.jsonObject; val id = a["id"].to<Int>(); val old = journal.tasks[id]!!; val repeat = a["repeat"].to<Boolean>(); val range = a["range"].to<Map<String, String>?>()
            val traits = setOf("tempoRule", "subtaskOrder", "skipLevels", "skipWindow", "skipRunDays"); val seq = a["seq"].to<List<Int>?>(); val new = old.patched(JsonObject(patch - traits))
            if (patch.has("customized") || repeat && range == null) graph.tasks.updateTask(id, repeat) { new }
            else graph.tasks.updateSeries(old.seriesId!!, DateRange(range?.get("from") ?: old.date, range?.get("to"))) { own ->
                val edited = own.patched(JsonObject(patch - traits - "plan")).let { if (patch.has("plan")) it.copy(plan = new.plan) else if (seq != null) it.copy(plan = it.plan.sortedBy { e -> seq.indexOf(e.segmentId) }) else it }
                edited.copy(tempoRule = if (patch.isEmpty() || patch.has("tempoRule")) patch["tempoRule"].to() else own.tempoRule, subtaskOrder = patch["subtaskOrder"].to() ?: own.subtaskOrder).let { if (patch.has("skipLevels")) it.with(skips(patch)) else it }
            }; JsonNull }
        "view" -> graph.tempo.tempoView(a["owner"].to(), a["context"].to()).let { v -> buildJsonObject {
            put("working", v.working.js()); put("initial", v.initial?.sessionId); put("released", v.released); put("evidence", v.evidence?.sessionId); put("state", v.state?.id); put("evaluated", v.evaluation?.evaluated)
            put("tempo", v.evaluation?.suggestion?.tempo.js()); put("click", v.evaluation?.suggestion?.click.js())
        } }
        "accept" -> (graph.tempo.previewTempo(TempoChangeRequest(a["owner"].to(), a["context"].to(), a["initialTempo"].to(), a["sourceTaskId"].to()))?.let { if (graph.tempo.acceptTempo(it) is TempoAccepted.Applied) "applied" else "stale" } ?: "none").js()
        "carryOver" -> graph.tasks.carryOver(a[0].to<Int>(), a[1].to()).js()
        "merge" -> graph.tasks.mergeSubtasks(a[0].to(), a[1].to()).js()
        "whole" -> graph.tasks.studyWhole(a[0].to()).js()
        "skip" -> graph.tasks.setSkipped(a[0].to(), true).js(); "done" -> graph.tasks.setDone(a[0].to(), true).js(); "move" -> graph.tasks.moveTasks(a[0].to(), a[1].to()).js()
        "updateSession" -> { graph.log.updateSession(a[0].to()) { it.patched(a[1].jsonObject) }; JsonNull }
        "deleteSession" -> { graph.log.deleteSession(a[0].to()); JsonNull }
        "reopen" -> { graph.log.reopenTask(a[0].to()); JsonNull }
        "createRoutine" -> graph.routines.createRoutine(JsonObject(mapOf("createdAt" to JsonPrimitive(0)) + a.jsonObject).to()).js()
        "adapt" -> graph.routines.adaptRoutine(a[0].to(), a[1].to()).js()
        "updateRoutine" -> { graph.routines.updateRoutine(a["id"].to(), a["range"].to<Map<String, String>?>()?.let { DateRange(it.getValue("from"), it["to"]) }) { it.patched(a["patch"]!!.jsonObject) }; JsonNull }
        "routineOrder" -> { graph.routines.setRoutineOrder(a[0].to(), a[1].to()); JsonNull }
        "mergeSections" -> { graph.routines.mergeRoutineSections(a[0].to(), a[1].to(), a[2].to()); JsonNull }
        "addMethods" -> { graph.routines.addRoutineMethods(a[0].to(), a[1].jsonArray.map { MethodHint(it["segmentId"].to(), it["with"].to(), it["methods"].to()) }, a[2].to()); JsonNull }
        "removeRoutine" -> { graph.routines.removeRoutine(a[0].to()); JsonNull }
        "exportRoutine" -> json.parseToJsonElement(graph.sharing.exportRoutine(a[0].to()).second)
        "importRoutine" -> graph.sharing.importRoutine(parseRoutineFile("${a["file"]}"), a["subject"].to(), a["start"].to()).let { r -> buildJsonObject { put("routineId", r.routineId); put("created", r.created); put("skipped", r.skipped) } }
        "saveItem" -> graph.library.saveItem(a["item"].to(), entries(a["segments"]).to(), a["collections"].to()).js()
        "repertoire" -> { graph.library.setInRepertoire(a[0].to(), a[1].to()); JsonNull }
        "saveEvent" -> graph.performances.save(JsonObject(mapOf("createdAt" to JsonPrimitive(0)) + a["event"]!!.jsonObject).to(), a["items"].to()).id.js()
        "removeItem" -> { removed = graph.library.removeItem(a[0].to()); JsonNull }
        "restoreItem" -> { removed!!(); JsonNull }
        "mergeHint" -> { graph.library.dismissMergeHint(a[0].to(), a[1].to()); JsonNull }
        "saveCollection" -> graph.library.saveCollection(JsonObject(mapOf("createdAt" to JsonPrimitive(0), "updatedAt" to JsonPrimitive(0)) + a.jsonObject).to<Collection>()).js()
        "addItems" -> { graph.library.addToCollection(a[0].to(), a[1].to()); JsonNull }
        "reorder" -> { graph.library.reorderCollection(a[0].to(), a[1].to()); JsonNull }
        "removeItems" -> { graph.library.removeFromCollection(a[0].to(), a[1].to()); JsonNull }
        "itemCollections" -> { graph.library.setItemCollections(a[0].to(), a[1].to()); JsonNull }
        "removeCollection" -> { graph.library.removeCollection(a[0].to()); JsonNull }
        "createSubject" -> graph.subjects.createSubject(a[0].to(), a[1].to()).js()
        "addTechnique" -> graph.subjects.addTechnique(a[0].to(), a[1].to()).js()
        "addLayer" -> { graph.subjects.editLayers(a[0].to()) { it + a[1].to<String>() }; JsonNull }
        "removeTechnique" -> { graph.library.removeTechnique(a[0].to()); JsonNull }
        "removeSubject" -> { graph.subjects.removeSubject(a[0].to()); JsonNull }
        "ensureLesson" -> graph.lessons.ensureLesson(a[0].to(), journal.recurrences[a[1].to<Int>()], a[2].to()).js()
        "addAssignment" -> graph.lessons.addAssignment(a[0].to(), a[1].to()).js()
        "linkTask" -> { graph.lessons.linkTask(a[0].to(), a[1].to()); JsonNull }
        "lessonDate" -> graph.lessons.setLessonDate(a[0].to(), a[1].to()).js()
        "deleteLesson" -> { graph.lessons.deleteLesson(a[0].to()); JsonNull }
        "ask" -> graph.questions.ask(a[0].to(), a[1].to()).js()
        "answer" -> { graph.questions.answer(a[0].to(), a[1].to()); JsonNull }
        "removeTasks" -> { graph.tasks.removeTasks(a[0].to()); JsonNull }
        "removeSeries" -> { graph.tasks.removeSeries(a[0].to()); JsonNull }
        "clock" -> { val at = a[0].to<Long>(); app.clock = { at }; JsonNull }
        "extend" -> { graph.routines.extendSchedule(); JsonNull }
        // The TypeScript app knew no days off.
        "import" -> { graph.backup.import("$a"); graph.profiles.update { it.copy(countedHolidays = Holiday.entries) }; JsonNull }
        else -> error("Unknown operation $op")
    }

    private fun dump() = json.parseToJsonElement(graph.backup.export())["data"]!!.jsonObject.mapValues { (_, rows) -> rows.jsonArray.associate { r -> r["id"]!!.jsonPrimitive.content to JsonObject(r.jsonObject.filterValues { it != JsonNull }) } }.let { all ->
        // There the first task of a series held it.
        val series = all.getValue("series"); fun held(id: String) = series[id]?.let { s -> s - setOf("id", "subjectId", "linkType", "itemId", "collectionId", "title", "importance", "plan", "subtaskOrder", "executionNotes", "createdAt", "deletedAt", "rule") + ("recurrence" to s.getValue("rule")) }.orEmpty()
        all - "series" + ("tasks" to all.getValue("tasks").mapValues { (id, t) -> val own = t["seriesId"]?.jsonPrimitive?.content; JsonObject(t - "seriesId" + if (own == null) emptyMap() else if (own == id) held(id) else mapOf("recurrenceTaskId" to JsonPrimitive(own.toInt()))) })
    }
    /** A recorded task without what is now in the plan of its series, and what a copy of the first task took along. */
    private fun moved(task: JsonElement) = if (task is JsonNull) task else JsonObject(task.jsonObject - "seriesRepetitions" - if (task.has("recurrence")) emptySet() else setOf("materializedUntil", "skipLevels", "skipWindow", "skipRunDays"))
    // Fresh random ids, and results nobody reads.
    private val silent = setOf("removeTasks", "removeSeries", "skip", "done", "move", "updateTask", "adapt", "removeItems", "repertoire", "updateSession")

    @Test fun `weeks of recorded use leave the same data behind`() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        // The journal the use was recorded on: the one of the screenshots goes on changing.
        val fixture = GZIPInputStream(javaClass.getResourceAsStream("/scenario-journal.json.gz")!!).bufferedReader().readText(); val start = json.parseToJsonElement(fixture)["exportedAt"].to<Long>()
        app.clock = { start }; app.random = mulberry32(99)
        graph.backup.import(fixture)
        val steps = GZIPInputStream(javaClass.getResourceAsStream("/scenario.jsonl.gz")!!).bufferedReader().readLines().map { json.parseToJsonElement(it).jsonObject }
        assertTrue(steps.size > 500)
        var before = dump()
        val kept = mutableMapOf<Int, List<SectionRepetitions>>()
        steps.forEachIndexed { n, step ->
            val op = step["op"].to<String>()
            // There a programme took only pieces and studies; here it takes every kind of material.
            if (op == "saveEvent" && step["result"] == JsonPrimitive("error") && graph.library[step["args"]!!.jsonObject["items"]!!.to<List<Int>>()].any { !it.kind.performable }) return@forEachIndexed
            // There the repetitions of a series were kept apart from its plan, and came back with a section that had been merged with another: here the days to come are as the ones before.
            if (op == "extend") kept.forEach { (id, all) -> journal.series.update(id) { own -> own.copy(plan = own.plan.map { e -> all.entryFor(e)?.let { e.copy(repetitions = it.repetitions, methods = it.methods) } ?: e }) } }
            val result = try { run(op, step.getValue("args")) } catch (e: Exception) { if (step["result"] == JsonPrimitive("error")) JsonPrimitive("error") else throw AssertionError("step $n $op ${step["args"].toString().take(1000)}", e) }
            // The notices of skipped tasks have rules of their own here: see SkipsTest.
            // There a session on several materials counted for none of them, and a task on them stood nowhere: see RoutinesTest.
            fun mixed(id: String) = journal.tasks[id.toInt()]!!.let { t -> t.itemId?.let { item -> graph.library.sessionsOf(item).any { journal.sessions[it.id]!!.itemId == null } } ?: t.plan.sectionIds().isNotEmpty() }
            fun compared(r: JsonElement?) = if (op != "reads") r else JsonObject(r!!.jsonObject - "skip" + ("progress" to JsonObject(r["progress"]!!.jsonObject.filterKeys { !mixed(it) })))
            if (op !in silent) difference(compared(step["result"]), compared(result))?.let { throw AssertionError("step $n $op result$it\n${step["args"].toString().take(1000)}") }
            // The TypeScript app did not know what a task was drawn from, nor by which groups, and counted a piece written with its sections as never drawn: forgotten, its tasks count as they did there.
            journal.tasks.updateAll(journal.tasks.rows().filter { it.drawn != null || it.groups != null }.map { it.id }) { it.copy(drawn = null, groups = null) }
            // There a task moved to another day did not count as edited by hand, and the next draw could erase it: see RoutinesTest.
            if (op == "move") journal.tasks.updateAll(step["args"]!!.jsonArray[0].to()) { t -> t.copy(customized = true.takeIf { "customized" in before.getValue("tasks").getValue("${t.id}") }) }
            // There a new order of the sections reached the days gone by as well, and came from the task being edited: here it comes from the series and they stay as they were. See SingleDaysTest.
            if (op == "updateTask") step["args"]!!["seq"].to<List<Int>?>()?.let { seq ->
                val series = journal.tasks[step["args"]!!["id"].to<Int>()]!!.seriesId
                journal.tasks.updateAll(journal.tasks.rows("{seriesId} = ?", series).map { it.id }) { t -> t.copy(subtaskOrder = SubtaskOrder.custom, plan = t.plan.sortedBy { e -> seq.indexOf(e.segmentId).takeIf { it >= 0 } ?: seq.size }) }
            }
            val after = dump(); val expected = step.getValue("changes").jsonObject
            expected["tasks"]?.jsonObject?.forEach { (id, t) -> if (t.has("seriesRepetitions")) kept[id.toInt()] = t["seriesRepetitions"].to() }
            for ((table, rows) in after) for (id in rows.keys + before.getValue(table).keys) {
                val now = rows[id]; val then = before.getValue(table)[id]; val want = expected[table]?.jsonObject?.get(id)?.let { if (table == "tasks") moved(it) else it }
                // There the first task of a series stayed, deleted, as long as others needed it.
                if (now == null && want.has("deletedAt") && want.has("recurrence")) continue
                if (want == null && now == then) continue
                val skipIds = op == "importRoutine" && table == "studyRoutines"
                difference(want ?: then, now)?.takeIf { !skipIds }?.let { throw AssertionError("step $n $op $table/$id$it\nwant ${"${want ?: then}".take(1500)}\ngot  ${"$now".take(1500)}\nargs ${step["args"].toString().take(1500)}") }
            }
            before = after
        }
    }
}
