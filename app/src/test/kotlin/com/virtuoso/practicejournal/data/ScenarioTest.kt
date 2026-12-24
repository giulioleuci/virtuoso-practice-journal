package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.clock
import com.virtuoso.practicejournal.core.domain.difference
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.SeriesEdit
import com.virtuoso.practicejournal.feature.planning.domain.SkipAlert
import com.virtuoso.practicejournal.feature.planning.domain.TempoEdit
import com.virtuoso.practicejournal.feature.planning.domain.chance
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.progress.domain.ProgressFilter
import com.virtuoso.practicejournal.mulberry32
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
    @After fun restore() { TimeZone.setDefault(zone); clock = System::currentTimeMillis; chance = kotlin.random.Random::nextDouble }

    private val db = Db(":memory:", File("build/none"))
    private var removed: RemovedItem? = null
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
            put("skip", JsonObject(db.skipAlerts(d).entries.associate { "${it.key}" to alert(it.value) }))
            put("hints", JsonObject(db.methodHints(d).entries.associate { (id, hints) -> "$id" to JsonArray(hints.map { h -> buildJsonObject { put("segmentId", h.segmentId); put("with", h.with.js()); put("methods", h.methods.js()) } }) }))
            put("progress", JsonObject(db.dayProgress(d).entries.associate { (id, p) -> "$id" to buildJsonObject { put("attained", p.attained); put("confidence", p.confidence); put("relaxation", p.relaxation) } }))
            put("days", db.practiceDays(shiftDay(d, -20), d).js())
        } }
        "marks" -> db.tasks[a[0].to<Int>()]!!.let { t -> db.lastMarks(t.id, t.itemId, t.plan.sectionIds(), t.date).js() }
        "weekly" -> JsonArray(db.progressWeeks(ProgressFilter(), 6, a[0].to()).map { w -> buildJsonArray { add(w.weekKey); add(w.bpm); add(w.activeDays); add(w.goalRate) } })
        "createTask" -> db.createTask(JsonObject(mapOf("done" to JsonPrimitive(false), "createdAt" to JsonPrimitive(0)) + a.jsonObject).to()).js()
        "log" -> a["target"]!!.let { t -> a["input"]!!.let { i -> db.logSession(
            SessionTarget(t["id"].to(), t["subjectId"].to(), t["linkType"].to(), t["itemId"].to(), t["collectionId"].to(), t["title"].to(), t["plan"].to()),
            SessionInput(i["date"].to(), i["marks"].to(), i["notes"].to(), i["durationMs"].to(), clips = i["clips"]?.jsonArray.orEmpty().map { AudioDraft(uid = it["uid"].to(), mimeType = it["mimeType"].to(), durationMs = it["durationMs"].to()) }, question = i["helpText"].to()),
        ).js() } }
        "updateTask" -> { val patch = a["patch"]!!.jsonObject
            db.updateTask(a["id"].to(), SeriesEdit(
                tempo = if (patch.isEmpty() || patch.has("tempoRule")) TempoEdit(patch["tempoRule"].to()) else null,
                skip = if (patch.has("skipLevels")) db.tasks[a["id"].to<Int>()]!!.patched(patch) else null, order = patch["subtaskOrder"].to(),
            ), a["seq"].to(), a["repeat"].to(), a["range"].to<Map<String, String>?>()?.let { DateRange(it.getValue("from"), it["to"]) }) { it.patched(JsonObject(patch - setOf("tempoRule", "subtaskOrder", "skipLevels", "skipWindow", "skipRunDays"))) }; JsonNull }
        "view" -> db.tempoView(a["owner"].to(), a["context"].to()).let { v -> buildJsonObject {
            put("working", v.working.js()); put("initial", v.initial?.sessionId); put("released", v.released); put("evidence", v.evidence?.sessionId); put("state", v.state?.id); put("evaluated", v.evaluation?.evaluated)
            put("tempo", v.evaluation?.suggestion?.tempo.js()); put("click", v.evaluation?.suggestion?.click.js())
        } }
        "accept" -> (db.previewTempo(TempoChangeRequest(a["owner"].to(), a["context"].to(), a["initialTempo"].to(), a["sourceTaskId"].to()))?.let { if (db.acceptTempo(it) is TempoAccepted.Applied) "applied" else "stale" } ?: "none").js()
        "carryOver" -> db.carryOver(a[0].to(), a[1].to()).js()
        "merge" -> db.mergeSubtasks(a[0].to(), a[1].to()).js()
        "whole" -> db.studyWhole(a[0].to()).js()
        "skip" -> db.setSkipped(a[0].to(), true).js(); "done" -> db.setDone(a[0].to(), true).js(); "move" -> db.moveTasks(a[0].to(), a[1].to()).js()
        "updateSession" -> { db.updateSession(a[0].to()) { it.patched(a[1].jsonObject) }; JsonNull }
        "deleteSession" -> { db.deleteSession(a[0].to()); JsonNull }
        "reopen" -> { db.reopenTask(a[0].to()); JsonNull }
        "createRoutine" -> db.createRoutine(JsonObject(mapOf("createdAt" to JsonPrimitive(0)) + a.jsonObject).to()).js()
        "adapt" -> db.adaptRoutine(a[0].to(), a[1].to()).js()
        "updateRoutine" -> { db.updateRoutine(a["id"].to(), a["range"].to<Map<String, String>?>()?.let { DateRange(it.getValue("from"), it["to"]) }) { it.patched(a["patch"]!!.jsonObject) }; JsonNull }
        "routineOrder" -> { db.setRoutineOrder(a[0].to(), a[1].to()); JsonNull }
        "mergeSections" -> { db.mergeRoutineSections(a[0].to(), a[1].to(), a[2].to()); JsonNull }
        "addMethods" -> { db.addRoutineMethods(a[0].to(), a[1].jsonArray.map { MethodHint(it["segmentId"].to(), it["with"].to(), it["methods"].to()) }, a[2].to()); JsonNull }
        "removeRoutine" -> { db.removeRoutine(a[0].to()); JsonNull }
        "exportRoutine" -> json.parseToJsonElement(db.exportRoutine(a[0].to()).second)
        "importRoutine" -> db.importRoutine(parseRoutineFile("${a["file"]}"), a["subject"].to(), a["start"].to()).let { r -> buildJsonObject { put("routineId", r.routineId); put("created", r.created); put("skipped", r.skipped) } }
        "saveItem" -> db.saveItem(a["item"].to(), entries(a["segments"]).to(), a["collections"].to()).js()
        "repertoire" -> { db.setInRepertoire(a[0].to(), a[1].to()); JsonNull }
        "saveEvent" -> db.saveEvent(JsonObject(mapOf("createdAt" to JsonPrimitive(0)) + a["event"]!!.jsonObject).to(), a["items"].to()).js()
        "removeItem" -> { removed = db.removeItem(a[0].to()); JsonNull }
        "restoreItem" -> { db.restoreItem(removed!!); JsonNull }
        "mergeHint" -> { db.dismissMergeHint(a[0].to(), a[1].to()); JsonNull }
        "saveCollection" -> db.saveCollection(JsonObject(mapOf("createdAt" to JsonPrimitive(0), "updatedAt" to JsonPrimitive(0)) + a.jsonObject).to<Collection>()).js()
        "addItems" -> { db.addToCollection(a[0].to(), a[1].to()); JsonNull }
        "reorder" -> { db.reorderCollection(a[0].to(), a[1].to()); JsonNull }
        "removeItems" -> { db.removeFromCollection(a[0].to(), a[1].to()); JsonNull }
        "itemCollections" -> { db.setItemCollections(a[0].to(), a[1].to()); JsonNull }
        "removeCollection" -> { db.removeCollection(a[0].to()); JsonNull }
        "createSubject" -> db.createSubject(a[0].to(), a[1].to()).js()
        "addTechnique" -> db.addTechnique(a[0].to(), a[1].to()).js()
        "addLayer" -> { db.editLayers(a[0].to()) { it + a[1].to<String>() }; JsonNull }
        "removeTechnique" -> { db.removeTechnique(a[0].to()); JsonNull }
        "removeSubject" -> { db.removeSubject(a[0].to()); JsonNull }
        "ensureLesson" -> db.ensureLesson(a[0].to(), db.recurrences[a[1].to<Int>()], a[2].to()).js()
        "addAssignment" -> db.addAssignment(a[0].to(), a[1].to()).js()
        "linkTask" -> { db.linkTask(a[0].to(), a[1].to()); JsonNull }
        "lessonDate" -> db.setLessonDate(a[0].to(), a[1].to()).js()
        "deleteLesson" -> { db.deleteLesson(a[0].to()); JsonNull }
        "ask" -> db.askQuestion(a[0].to(), a[1].to()).js()
        "answer" -> { db.saveAnswer(a[0].to(), a[1].to()); JsonNull }
        "removeTasks" -> { db.removeTasks(a[0].to()); JsonNull }
        "removeSeries" -> { db.removeSeries(a[0].to()); JsonNull }
        "clock" -> { val at = a[0].to<Long>(); clock = { at }; JsonNull }
        "extend" -> { db.extendSchedule(); JsonNull }
        "import" -> { db.importBackup("$a"); JsonNull }
        else -> error("Unknown operation $op")
    }

    private fun dump() = json.parseToJsonElement(db.exportBackup())["data"]!!.jsonObject.mapValues { (_, rows) -> rows.jsonArray.associate { r -> r["id"]!!.jsonPrimitive.content to JsonObject(r.jsonObject.filterValues { it != JsonNull }) } }
    // Fresh random ids, and results nobody reads.
    private val silent = setOf("removeTasks", "removeSeries", "skip", "done", "move", "updateTask", "adapt", "removeItems", "repertoire", "updateSession")

    @Test fun `weeks of recorded use leave the same data behind`() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val fixture = File("../docs/readme-screenshots/fixture.json").readText(); val start = json.parseToJsonElement(fixture)["exportedAt"].to<Long>()
        clock = { start }; chance = mulberry32(99)
        db.importBackup(fixture)
        val steps = GZIPInputStream(javaClass.getResourceAsStream("/scenario.jsonl.gz")!!).bufferedReader().readLines().map { json.parseToJsonElement(it).jsonObject }
        assertTrue(steps.size > 500)
        var before = dump()
        steps.forEachIndexed { n, step ->
            val op = step["op"].to<String>()
            val result = try { run(op, step.getValue("args")) } catch (e: Exception) { if (step["result"] == JsonPrimitive("error")) JsonPrimitive("error") else throw AssertionError("step $n $op ${step["args"].toString().take(1000)}", e) }
            if (op !in silent) difference(step["result"], result)?.let { throw AssertionError("step $n $op result$it\n${step["args"].toString().take(1000)}") }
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
