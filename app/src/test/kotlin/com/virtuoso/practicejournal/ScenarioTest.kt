package com.virtuoso.practicejournal

import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.difference
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.SeriesEdit
import com.virtuoso.practicejournal.feature.planning.domain.SkipAlert
import com.virtuoso.practicejournal.feature.planning.domain.TempoAccepted
import com.virtuoso.practicejournal.feature.planning.domain.TempoChangeRequest
import com.virtuoso.practicejournal.feature.planning.domain.TempoEdit
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.occurrence
import com.virtuoso.practicejournal.feature.planning.domain.parseRoutineFile
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.progress.domain.ProgressFilter
import java.io.File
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
    private fun JsonObject.has(name: String) = this[name].let { it != null && it != JsonNull }
    private inline fun <reified T> JsonElement?.to(): T = json.decodeFromJsonElement(this ?: JsonNull)
    private inline fun <reified T> T.js(): JsonElement = json.encodeToJsonElement(this)
    private operator fun JsonElement.get(name: String) = jsonObject[name]
    private operator fun JsonElement.get(i: Int) = jsonArray[i]
    private inline fun <reified T> T.patched(patch: JsonObject): T = JsonObject(js().jsonObject + patch).to()
    private fun entries(list: JsonElement?): JsonElement = JsonArray(list!!.jsonArray.map { JsonObject(mapOf("layers" to JsonArray(emptyList()), "techniques" to JsonArray(emptyList())) + it.jsonObject) })

    private fun alert(a: SkipAlert): JsonObject = buildJsonObject {
        put("count", a.count); put("partial", a.partial); a.recent?.let { putJsonObject("recent") { put("count", it.count); put("partial", it.partial) } }; put("days", a.days); a.levels?.let { put("levels", it.js()) }
        if (a.subtasks.isNotEmpty()) { put("subtasks", JsonObject(a.subtasks.entries.associate { "${it.key}" to alert(it.value) })); if (a.unplanned) put("unplanned", true) }
    }

    private fun run(op: String, a: JsonElement): JsonElement = when (op) {
        "reads" -> a[0].to<String>().let { d -> buildJsonObject {
            put("skip", JsonObject(graph.tasks.skipAlerts(d).entries.associate { "${it.key}" to alert(it.value) }))
            put("hints", JsonObject(graph.tasks.methodHints(d).entries.associate { (id, hints) -> "$id" to JsonArray(hints.map { h -> buildJsonObject { put("segmentId", h.segmentId); put("with", h.with.js()); put("methods", h.methods.js()) } }) }))
            put("progress", JsonObject(graph.tasks.dayProgress(d).entries.associate { (id, p) -> "$id" to buildJsonObject { put("attained", p.attained); put("confidence", p.confidence); put("relaxation", p.relaxation) } }))
            put("days", graph.sessions.practiceDays(shiftDay(d, -20), d).js())
        } }
        "marks" -> journal.tasks[a[0].to<Int>()]!!.let { t -> graph.sessions.lastMarks(t.id, t.itemId, t.plan.sectionIds(), t.date).js() }
        "weekly" -> JsonArray(graph.progress.progressWeeks(ProgressFilter(), 6, a[0].to()).map { w -> buildJsonArray { add(w.weekKey); add(w.bpm); add(w.activeDays); add(w.goalRate) } })
        "createTask" -> graph.tasks.createTask(JsonObject(mapOf("done" to JsonPrimitive(false), "createdAt" to JsonPrimitive(0)) + a.jsonObject).to()).js()
        "log" -> a["target"]!!.let { t -> a["input"]!!.let { i -> graph.log.logSession(
            SessionTarget(t["id"].to(), t["subjectId"].to(), t["linkType"].to(), t["itemId"].to(), t["collectionId"].to(), t["title"].to(), t["plan"].to()),
            SessionInput(i["date"].to(), i["marks"].to(), i["notes"].to(), i["durationMs"].to(), clips = i["clips"]?.jsonArray.orEmpty().map { AudioDraft(uid = it["uid"].to(), mimeType = it["mimeType"].to(), durationMs = it["durationMs"].to()) }, question = i["helpText"].to()),
        ).js() } }
        "updateTask" -> { val patch = a["patch"]!!.jsonObject
            graph.tasks.updateTask(a["id"].to(), SeriesEdit(
                tempo = if (patch.isEmpty() || patch.has("tempoRule")) TempoEdit(patch["tempoRule"].to()) else null,
                skip = if (patch.has("skipLevels")) journal.tasks[a["id"].to<Int>()]!!.patched(patch) else null, order = patch["subtaskOrder"].to(),
            ), a["seq"].to(), a["repeat"].to(), a["range"].to<Map<String, String>?>()?.let { DateRange(it.getValue("from"), it["to"]) }) { it.patched(JsonObject(patch - setOf("tempoRule", "subtaskOrder", "skipLevels", "skipWindow", "skipRunDays"))) }; JsonNull }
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

    private fun dump() = json.parseToJsonElement(graph.backup.export())["data"]!!.jsonObject.mapValues { (_, rows) -> rows.jsonArray.associate { r -> r["id"]!!.jsonPrimitive.content to JsonObject(r.jsonObject.filterValues { it != JsonNull }) } }
    // Fresh random ids, and results nobody reads.
    private val silent = setOf("removeTasks", "removeSeries", "skip", "done", "move", "updateTask", "adapt", "removeItems", "repertoire", "updateSession")

    @Test fun `weeks of recorded use leave the same data behind`() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val fixture = File("../docs/readme-screenshots/fixture.json").readText(); val start = json.parseToJsonElement(fixture)["exportedAt"].to<Long>()
        app.clock = { start }; app.random = mulberry32(99)
        graph.backup.import(fixture)
        val steps = GZIPInputStream(javaClass.getResourceAsStream("/scenario.jsonl.gz")!!).bufferedReader().readLines().map { json.parseToJsonElement(it).jsonObject }
        assertTrue(steps.size > 500)
        var before = dump()
        steps.forEachIndexed { n, step ->
            val op = step["op"].to<String>()
            // There a programme took only pieces and studies; here it takes every kind of material.
            if (op == "saveEvent" && step["result"] == JsonPrimitive("error") && graph.library[step["args"]!!.jsonObject["items"]!!.to<List<Int>>()].any { !it.kind.performable }) return@forEachIndexed
            val result = try { run(op, step.getValue("args")) } catch (e: Exception) { if (step["result"] == JsonPrimitive("error")) JsonPrimitive("error") else throw AssertionError("step $n $op ${step["args"].toString().take(1000)}", e) }
            // There the task of a group lost count of its skips when the material drawn changed; here it counts them all.
            fun compared(r: JsonElement?) = if (op != "reads") r else JsonObject(r!!.jsonObject + ("skip" to JsonObject(r["skip"]!!.jsonObject.filterKeys { id -> journal.tasks[id.toInt()]!!.let { graph.routines[it.studyRoutineId]?.occurrence(it) { item -> graph.library.sectionIds(item).isNotEmpty() } }?.joined != true })))
            if (op !in silent) difference(compared(step["result"]), compared(result))?.let { throw AssertionError("step $n $op result$it\n${step["args"].toString().take(1000)}") }
            // The TypeScript app did not know what a task was drawn from, and counted a piece written with its sections as never drawn: forgotten, its tasks count as they did there.
            journal.tasks.updateAll(journal.tasks.rows().filter { it.drawn != null }.map { it.id }) { it.copy(drawn = null) }
            val after = dump(); val expected = step.getValue("changes").jsonObject
            for ((table, rows) in after) for (id in rows.keys + before.getValue(table).keys) {
                val now = rows[id]; val then = before.getValue(table)[id]; val want = expected[table]?.jsonObject?.get(id)
                if (want == null && now == then) continue
                val skipIds = op == "importRoutine" && table == "studyRoutines"
                difference(want ?: then, now)?.takeIf { !skipIds }?.let { throw AssertionError("step $n $op $table/$id$it\nwant ${"${want ?: then}".take(1500)}\ngot  ${"$now".take(1500)}\nargs ${step["args"].toString().take(1500)}") }
            }
            before = after
        }
    }
}
