package com.virtuoso.practicejournal.core.domain

import com.virtuoso.practicejournal.feature.lessons.domain.lessonAgenda
import com.virtuoso.practicejournal.feature.lessons.domain.nextLessonDate
import com.virtuoso.practicejournal.feature.lessons.domain.slotForDate
import com.virtuoso.practicejournal.feature.lessons.domain.upcomingLessonDates
import com.virtuoso.practicejournal.feature.library.domain.DatedTempo
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.domain.pieceEvidence
import com.virtuoso.practicejournal.feature.library.domain.sortLibrary
import com.virtuoso.practicejournal.feature.planning.domain.PlanFilter
import com.virtuoso.practicejournal.feature.planning.domain.PlanStatus
import com.virtuoso.practicejournal.feature.planning.domain.PoolItem
import com.virtuoso.practicejournal.feature.planning.domain.PoolStat
import com.virtuoso.practicejournal.feature.planning.domain.RoutineRun
import com.virtuoso.practicejournal.feature.planning.domain.TempoEvaluation
import com.virtuoso.practicejournal.feature.planning.domain.TempoObservation
import com.virtuoso.practicejournal.feature.planning.domain.TempoSuggestion
import com.virtuoso.practicejournal.feature.planning.domain.capAtTarget
import com.virtuoso.practicejournal.feature.planning.domain.collectRoutineWarnings
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.decayedAverage
import com.virtuoso.practicejournal.feature.planning.domain.evaluateInitialProgression
import com.virtuoso.practicejournal.feature.planning.domain.evaluateTempoProgression
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.filterPlan
import com.virtuoso.practicejournal.feature.planning.domain.generateRoutineTasks
import com.virtuoso.practicejournal.feature.planning.domain.inheritTempoProgressions
import com.virtuoso.practicejournal.feature.planning.domain.planTempoUpdates
import com.virtuoso.practicejournal.feature.planning.domain.targetEvidence
import com.virtuoso.practicejournal.feature.planning.domain.taskProgress
import com.virtuoso.practicejournal.feature.planning.domain.tempoOffer
import com.virtuoso.practicejournal.feature.planning.domain.windowedRecurrenceDates
import com.virtuoso.practicejournal.feature.progress.domain.DayCount
import com.virtuoso.practicejournal.feature.progress.domain.HistoryGrouping
import com.virtuoso.practicejournal.feature.progress.domain.ProgressFilter
import com.virtuoso.practicejournal.feature.progress.domain.ReportRow
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPreset
import com.virtuoso.practicejournal.feature.progress.domain.groupSessions
import com.virtuoso.practicejournal.feature.progress.domain.pieceReport
import com.virtuoso.practicejournal.feature.progress.domain.practiceStats
import com.virtuoso.practicejournal.feature.progress.domain.sessionActivity
import com.virtuoso.practicejournal.feature.progress.domain.shareBy
import com.virtuoso.practicejournal.feature.progress.domain.streakOf
import com.virtuoso.practicejournal.feature.progress.domain.summaryPeriod
import com.virtuoso.practicejournal.feature.progress.domain.weeklyProgress
import com.virtuoso.practicejournal.feature.progress.domain.weeklySessionCounts
import com.virtuoso.practicejournal.feature.settings.domain.practiceCsv
import com.virtuoso.practicejournal.feature.today.domain.DiaryOrder
import com.virtuoso.practicejournal.feature.today.domain.diaryTaskGroups
import com.virtuoso.practicejournal.it
import com.virtuoso.practicejournal.mulberry32
import java.util.TimeZone
import java.util.zip.GZIPInputStream
import kotlin.math.abs
import kotlin.test.assertTrue
import kotlinx.serialization.json.*
import org.junit.Test

/** Where two recorded values part; null when they agree. An absent field equals null, and numbers may differ by rounding. */
internal fun difference(a: JsonElement?, b: JsonElement?, path: String = ""): String? = when {
    (a ?: JsonNull) is JsonNull && (b ?: JsonNull) is JsonNull -> null
    a is JsonArray && b is JsonArray && a.size == b.size -> a.indices.firstNotNullOfOrNull { difference(a[it], b[it], "$path[$it]") }
    a is JsonObject && b is JsonObject -> (a.keys + b.keys).firstNotNullOfOrNull { difference(a[it], b[it], "$path.$it") }
    a is JsonPrimitive && b is JsonPrimitive && a.isString == b.isString && (a.content == b.content || !a.isString && a.doubleOrNull != null && b.doubleOrNull != null && abs(a.double - b.double) < 1e-9) -> null
    else -> "$path: expected $a, got $b"
}

/** Results recorded from the TypeScript app this one replaces, on random and hand-picked inputs: the same input must still give the same output. */
class ParityTest {
    /** The day the results were recorded for. */
    private val today = "2026-10-14"
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private inline fun <reified T> JsonElement.to(): T = json.decodeFromJsonElement(this)
    private inline fun <reified T> T.js(): JsonElement = json.encodeToJsonElement(this)
    private inline fun <reified T> JsonArray.at(i: Int): T = this[i].to()
    private fun list(vararg items: Any?): JsonElement = JsonArray(items.map(::any))
    private fun obj(vararg fields: Pair<String, Any?>): JsonElement = JsonObject(fields.toMap().mapValues { any(it.value) })
    private fun any(x: Any?): JsonElement = when (x) { null -> JsonNull; is JsonElement -> x; is Number -> JsonPrimitive(x); is Boolean -> JsonPrimitive(x); is String -> JsonPrimitive(x); is Enum<*> -> JsonPrimitive(x.name); is Tempo -> x.js(); is SegmentMark -> x.js(); is List<*> -> JsonArray(x.map(::any)); is Pair<*, *> -> list(x.first, x.second); else -> error("$x") }

    private fun suggestion(s: TempoSuggestion?) = s?.let { obj("increase" to it.increase, "tempo" to it.tempo, "click" to it.click?.js()) }
    private fun evaluation(e: TempoEvaluation) = obj("evaluated" to e.evaluated, "successes" to e.successes, "trailingSuccesses" to e.trailingSuccesses, "trailingFailures" to e.trailingFailures, "outOfRange" to e.outOfRange, "suggestion" to suggestion(e.suggestion))
    private fun observations(e: JsonElement) = e.jsonArray.map { it.jsonObject }.map { TempoObservation(it["sessionId"]!!.to(), it["taskId"]!!.to(), it["date"]!!.to(), it["createdAt"]!!.to(), it["context"]!!.to(), it["mark"]!!.to()) }
    private fun evaluate(a: JsonArray) = evaluateTempoProgression(a.at(0), a.at(1), observations(a[2]), a.at(3), a.at(4))
    private fun poolItem(e: JsonElement): PoolItem = e.jsonObject.let { o ->
        PoolItem(o["key"]!!.to(), o["type"]!!.to(), o["title"]!!.to(), o["parentTitle"]?.to(), o["itemId"]?.to(), o["collectionId"]?.to(), o["linkType"]!!.to(), o["plan"]?.to() ?: emptyList(), o["sections"]?.jsonArray.orEmpty().map(::poolItem))
    }
    private fun row(r: ReportRow) = mapOf("key" to r.key, "title" to r.title, "count" to r.count, "top" to r.top, "delta" to r.delta)
    private fun dated(t: DatedTempo?) = t?.let { obj("bpm" to it.bpm, "noteVal" to it.noteVal?.js(), "date" to it.date) }

    private fun run(f: String, a: JsonArray): JsonElement = when (f) {
        "latestMarks" -> latestMarks(a.at(0)).values.toList().js()
        "orderSubtasks" -> orderSubtasks(a.at<List<SegmentEntry>>(0), a.at(1), a.at(2), "it", a.at(3)).js()
        "lastMarkFor" -> lastMarkFor(a.at(0), a.at<SegmentEntry>(1)).js()
        "entryLabel" -> entryLabel(a.at<SegmentEntry>(0), a.at(1)).js()
        "entryKey" -> a.at<SegmentEntry>(0).key.js()
        "mergeCandidate" -> mergeCandidate(a.at(0), a.at(1), a.at(2), a.at(3)).js()
        "marksFromPlan" -> marksFromPlan(a.at(0)).js()
        "alignMarks" -> alignMarks(a.at(0), a.at(1)).js()
        "mergeEntries" -> mergeEntries(a.at(0), a.at(1)).js()
        "splitEntry" -> splitEntry(a.at(0)).js()
        "carry" -> carryMarksToPlan(a.at(0), a.at(1), a.at<List<Int?>>(2).toSet(), a.at(3)).js()
        "tempoProposal" -> tempoProposal(a.at(0), a.at(1)).map { it ?: 0 }.js()
        "fasterThanPlan" -> fasterThanPlan(a.at(0), a.at(1)).map { it ?: 0 }.js()
        "restartFrom" -> restartFrom(a.at(0), a.at(1)).js()
        "syncPlan" -> syncPlan(a.at(0), a.at(1), a.at(2)).js()
        "marksFromHistory" -> marksFromHistory(a.at(0), latestMarks(a.at(1))).js()
        "planFromHistory" -> planFromHistory(a.at(0), latestMarks(a.at(1))).js()
        "remaining" -> remainingSegmentIds(a.at(0), a.at(1)).js()
        "planCovered" -> planCovered(a.at(0), a.at(1)).js()
        "methodsPending" -> methodsPending(a.at(0)).js()
        "repMethods" -> withRepetitionMethods(a.at(0), a.at(1), a.at(2)).js()
        "recentRuns" -> any(recentRuns(a.at(0), a.at<SegmentEntry>(1)).map { (s, marks) -> obj("id" to s.id, "marks" to marks) })
        "addedMethods" -> addedMethods(a.at(0), a[1].jsonArray.map { it.jsonObject["plan"]!!.to<List<SegmentEntry>>() to it.jsonObject["marks"]!!.to() }).js()
        "hinted" -> withHintedMethods(a.at<List<SegmentEntry>>(0), a[1].jsonArray.map { h -> h.to<SegmentEntry>().let { MethodHint(it.segmentId, it.with, it.methods!!) } }).js()
        "arrangeMarks" -> arrangeMarks(a.at(0), a.at(1), a.at(2), a.at(3), "it", a.at(4)).js()
        "startingMark" -> startingMark(a.at(0), a.at(1)).js()
        "followUp" -> followUpTasks(a.at(0), a.at(1), a.at(2)).map { it.id }.js()
        "shortfall" -> tempoShortfall(a.at(0), a.at(1)).js()
        "wholeReady" -> wholePieceReady(a.at(0), a.at<LibraryItem>(1).goal, a.at(2), a.at(3)).js()
        // There a session on several materials counted for none of them: see RoutinesTest.
        "taskProgress" -> a.at<Task>(0).let { t -> taskProgress(t, a.at<List<Session>>(1).filter { it.itemId != null || t.itemId == null }, a.at<List<LibraryItem>>(2).find { it.id == t.itemId }, a.at(3)) }.let { obj("attained" to it.attained, "confidence" to it.confidence, "relaxation" to it.relaxation) }
        "summary" -> any(sessionSummary(a.at(0), a.at(1), a.at(2)) { it.key }.map { obj("key" to it.key, "tempo" to it.tempo, "previous" to it.previous, "targetPct" to it.targetPct, "record" to it.record, "confidence" to it.confidence, "previousConfidence" to a.at<List<SegmentMark>>(0).find { m -> m.key == it.key }?.let { m -> lastMarkFor(a.at(1), m) }?.confidence) })
        "meanConfidence" -> meanConfidence(a.at(0)).js()
        "topMark" -> topMark(a.at(0)).js()
        "missing" -> any(a.at<List<SegmentMark>>(0).map { missingRatings(it) })
        "attainment" -> tempoAttainment(a.at(0)).js()
        "sessionLabel" -> sessionLabel(a.at(0), Lang.default).js()
        "isNewest" -> isNewestOfMaterial(a.at(0), a.at(1)).js()
        "loggedSections" -> any(loggedSections(a.at(0)) { it.label }.map { obj("id" to it.first, "label" to it.second) })
        "notStudied" -> notStudiedIds(a.at(0), a.at(1)).js()
        "stepTempo" -> stepTempo(a.at(0), a.at(1), a.at(2)).js()
        "evaluate" -> evaluation(evaluate(a))
        "cap" -> evaluation(capAtTarget(evaluate(a), a.at<TempoProgression>(1).tempo, a.at(4), a.at<TempoProgressionRule>(0).releaseClick == true, a.at<TempoProgression>(1).click))
        "evaluateInitial" -> any(evaluateInitialProgression(a.at(0), a.at(1), observations(a[2]), a.at(3))?.let { obj("session" to it.source.sessionId, "mark" to it.source.mark, "tempo" to it.tempo, "evaluation" to evaluation(it.evaluation)) })
        "targetEvidence" -> targetEvidence(a.at(0), observations(a[1]), a.at(2))?.sessionId.js()
        "contextKey" -> a.at<TempoContext>(0).contextKey.js()
        "planUpdates" -> planTempoUpdates(a.at(0), a.at(1), a.at(2), a.at(3), a.at(4), a.at(5), observations(a[6]), a.at(7), a.at(8), a.at(9)).let { (updates, excluded) ->
            obj("updates" to updates.map { obj("taskId" to it.taskId, "date" to it.date, "plan" to it.plan.js()) }, "excluded" to excluded.map { obj("taskId" to it.taskId, "reason" to it.reason) }) }
        "inherit" -> inheritTempoProgressions(a.at(0), a.at(1), a.at(2), a.at(3)).js()
        "offer" -> any(suggestion(tempoOffer(evaluate(a).suggestion, a.at(5))))
        "audible" -> List(20) { audible(it, a.at(0), a.at(1)) }.js()
        "lessClick" -> lessClick(a.at(0)).js()
        "moreClick" -> moreClick(a.at(0), a.at(1)).js()
        "beat" -> any(List(8) { list(beatSeconds(a.at(0), it, 90), beatSubdivisions(a.at(0), it), barBeats(a.at(0), 4)) })
        "meterLabel" -> I18n.of(a.at(1)).let { listOf(meterLabel(a.at(0), it), meterLabel(a.at(0), it, true)) }.js()
        "accents" -> List(7) { accentAt(it, 3, a.at(0)) }.js()
        "countIn" -> countInBeats(a.at(0), a.at(1)).js()
        "dropout" -> dropoutDecider(a.at(0), mulberry32(5)).let { muted -> List(60) { muted(it) } }.js()
        "tap" -> a.at<List<Long>>(0).fold(emptyList<Long>() to emptyList<Int>()) { (taps, out), at -> tap(taps, at).let { it.first to out + (it.second ?: 0) } }.second.js()
        "tuner" -> any(nearestNote(a.at(0))?.let { obj("noteIndex" to it.noteIndex, "octave" to it.octave, "cents" to it.cents, "frequency" to it.frequency) })
        "blocks" -> any(generateSequence(nextPhase(BlockPhase(false, 0, 0), a.at(0), a.at(1), a.at(2))) { nextPhase(it, a.at(0), a.at(1), a.at(2)) }.take(20).map { list(it.isBreak, it.index, it.round) }.toList())
        "practiceStats" -> practiceStats(a.at(0), a.at(1), a.at(2)).let { s -> obj("activeDays" to s.activeDays, "perDay" to s.sessionsPerActiveDay, "best" to s.bestDay, "weekdays" to s.weekdays, "minutes" to s.minutes?.let { listOf(it.total, it.perDay, it.perActiveDay, it.bestDay.second) }) }
        "shareBy" -> any(shareBy(a.at(0), "en", a.at(1)) { s -> s.itemId?.let { "$it" to listOf("Ballade", "étude", "Zeta", "azione")[it - 1] } }.map { obj("key" to it.key, "label" to it.label, "sessions" to it.sessions) })
        "weekly" -> any(weeklySessionCounts(a.at(0), a.at(1), a.at(2)).map { (week, count) -> obj("weekKey" to week, "count" to count) })
        "activity" -> sessionActivity(a.at(0), a.at(1), null, a.at(2)).let { x -> fun days(d: List<DayCount>) = d.map { obj("key" to it.key, "count" to it.count) }
            obj("daily" to days(x.daily), "recent" to days(x.recent), "weeks" to x.weeks.map { w -> w.map { it?.key.orEmpty() } }, "thisWeek" to x.thisWeek, "total" to x.total, "from" to x.from, "to" to x.to) }
        "streak" -> streakOf(a.at<List<String>>(0), today, grace = false) { false }.let { obj("streak" to it.streak, "best" to it.best) }
        "weeklyProgress" -> a[2].jsonObject.let { f -> ProgressFilter(f["subjectId"]?.to(), f["itemId"]?.to(), f["segmentId"]?.to(), f["from"]?.to(), f["to"]?.to()) }.let { any(weeklyProgress(a.at(0), a.at(1), it, a.at(3), a.at(4)).map { w ->
            obj("weekKey" to w.weekKey, "bpm" to w.bpm, "activeDays" to w.activeDays, "goalRate" to w.goalRate, *w.ratings.map { it.key.name to it.value }.toTypedArray()) }) }
        "evidence" -> pieceEvidence(a.at(0), a.at(1), a.at(2)).let { e -> obj("total" to e.total, "rated" to e.rated, "lastStudied" to e.lastStudied, "toDo" to e.toDo, "lowConfidence" to e.lowConfidence, "best" to e.best.map(::dated), "targetBpm" to e.targetBpm,
            "sections" to e.sections.map { obj("segmentId" to it.segmentId, "label" to it.label, "lastStudied" to it.lastStudied, "confidence" to it.lastConfidence, "tempo" to dated(it.lastTempo), "assisted" to it.lastAssisted?.bpm, "assistedOn" to it.assistedOn) }) }
        "history" -> any(groupSessions(a.at(0), HistoryGrouping.valueOf(a.at(1)), a.at<String>(2) == "newest", a.at<List<LibraryItem>>(3).associateBy { it.id }, a.at<List<Segment>>(4).associateBy { it.id }, a.at<List<Collection>>(5).associateBy { it.id }, I18n.of(Lang.it)).map { g ->
            obj("key" to g.key, "label" to g.label, "sub" to g.sub, "sessions" to g.sessions.map { it.id }, "subjectIds" to g.subjectIds) })
        "pieceReport" -> any(pieceReport(a.at(0), a.at(1), a.at(2), a.at(3), "?").map { p -> obj(*row(p.piece).toList().toTypedArray(), "composer" to p.composer, "fragments" to p.fragments.map { obj(*row(it).toList().toTypedArray()) }) })
        "csv" -> any(practiceCsv(a.at(0)))
        "diaryGroups" -> any(diaryTaskGroups(a.at(0), a.at(1), DiaryOrder.valueOf(a.at(2)), "it").map { (subject, tasks) -> listOf(subject) + tasks.map { it.id } })
        "filterPlan" -> a[1].jsonObject.let { f -> filterPlan(a.at(0), PlanFilter(f["upcomingOnly"]!!.to(), PlanStatus.valueOf(f["status"]!!.to()), f["subjectId"]?.to(), f["query"]!!.to()), today) }.map { it.id }.js()
        "sortLibrary" -> sortLibrary(a.at(0), LibrarySort.valueOf(a.at(1)), "it", a.at(2), a.at(3)).map { it.id }.js()
        "generate" -> a.at<StudyRoutine>(0).let { r -> generateRoutineTasks(r, a[1].jsonObject.mapValues { g -> g.value.jsonArray.map(::poolItem) }, RoutineRun(a.at(3), 77, stats = a[2].jsonObject.mapValues { (_, s) -> s.jsonObject.let { PoolStat(it["confidence"]?.to(), it["tempoShortfall"]?.to(), it["lastPracticed"]?.to()) } },
            lastUsed = mapOf("segment:1" to shiftDay(today, -1)), seedCounters = mapOf("segment:3" to 1), weekStartsOn = a.at(4), rng = mulberry32(a.at(5)),
            progressions = TempoContext(1, 1).let { listOf(TempoProgression(5, TempoOwner(OwnerKind.routine, 1), it, it.contextKey, Tempo(60, NoteVal.quarter), null, 2, 1, 1)) })) }
            // The TypeScript app did not know what a task was drawn from, nor by which groups.
            .map { it.copy(drawn = null, groups = null) }.js()
        "warnings" -> any(collectRoutineWarnings(a.at(0), a.at(1), a.at(2)).map { list(it.day, it.groupName) })
        "mulberry" -> mulberry32(a.at(0)).let { r -> List(10) { r() } }.js()
        "decayed" -> decayedAverage(a.at<List<Double>>(0)).js()
        "expand" -> expandTaskRecurrence(a.at(0)).js()
        "windowed" -> windowedRecurrenceDates(a.at(0), a.at(1), a.at(2)).js()
        "lessonDates" -> upcomingLessonDates(a.at(0), a.at(1), a.at(2)).js()
        "slots" -> List(40) { slotForDate(a.at(0), shiftDay(today, it))?.startTime.orEmpty() }.js()
        "nextLesson" -> nextLessonDate(a.at(0), a.at(1), a.at(2), emptyList(), today).js()
        "agenda" -> lessonAgenda(a.at(0), today).let { (next, later) -> list(next.map { list(it.rec.id, it.date) }, later.map { list(it.rec.id, it.date) }) }
        "period" -> summaryPeriod(SummaryPreset.valueOf(a.at(0)), a.at<String>(1) to a.at(2), today, a.at<List<String>>(3).map { Lesson(subjectId = 1, date = it, createdAt = 1) }).let { list(it.from, it.to, it.days, it.lessonFrom, it.previous.first, it.previous.second) }
        "monthGrid" -> monthGrid(a.at(0)).js()
        "monthStart" -> a.at<String>(0).let { listOf(monthStart(it), monthStart(it, 1), monthStart(it, -1)) }.js()
        "weekKey" -> a.at<String>(0).let { listOf(weekKey(it, 0), weekKey(it, 1)) }.js()
        "schoolYear" -> schoolYearEnd(a.at(0)).js()
        "formatDate" -> formatDate(a.at(0), a.at(1), DateStyle.valueOf(a.at(2))).js()
        "quote" -> pickQuote(QuotePool.valueOf(a.at(0)), a.at(1), a.at(2)).js()
        "nearDate" -> nearDate(a.at(0), a.at(1), today).js()
        "clock" -> formatClock(a.at(0)).js()
        "list" -> I18n.of(a.at(0)).list(a.at(1)).js()
        "t" -> I18n.of(a.at(0))(a.at(1), *a[2].jsonObject.map { it.key to it.value.jsonPrimitive.int }.toTypedArray()).js()
        else -> error("Unknown function $f")
    }

    /** The TypeScript app called a section a segment too: its wording is compared as it is said here. */
    private fun renamed(result: JsonElement) = json.parseToJsonElement("$result".replace("Nessun segmento", "Nessuna sezione").replace("No segment", "No section").replace(Regex("(\\d) segment"), "$1 section"))

    /** There a task of a series named the first one, which held it. */
    private fun named(e: JsonElement): JsonElement = when (e) {
        is JsonArray -> JsonArray(e.map(::named))
        is JsonObject -> (e["recurrenceTaskId"] ?: e["id"].takeIf { e["recurrence"] is JsonObject && "date" in e }).let { series -> JsonObject((if (series == null) e else e - "recurrenceTaskId" + ("seriesId" to series)).mapValues { named(it.value) }) }
        else -> e
    }

    /** Where two results first differ, or null; null and absent mean the same, numbers compare by value. */
    @Test fun `every recorded result is reproduced`() {
        val zone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        try {
            val cases = GZIPInputStream(javaClass.getResourceAsStream("/parity.jsonl.gz")!!).bufferedReader().readLines().map { named(json.parseToJsonElement(it)).jsonObject }
                // The series have a table of their own, and none is a task that "from today" must not hide.
                .filterNot { it["f"]!!.jsonPrimitive.content == "filterPlan" && ("\"seriesOnly\":true" in "${it["a"]}" || "\"recurrence\"" in "${it["a"]}") }
                // Notices of skipped tasks have rules of their own here: see SkipsTest.
                .filterNot { it["f"]!!.jsonPrimitive.content == "skip" }
                // The TypeScript app announced a monthly lesson every week, on days its own timetable had none: see StateTest.
                .filterNot { it["f"]!!.jsonPrimitive.content in listOf("lessonDates", "nextLesson", "agenda") && "monthly" in "${it["a"]}" }
                // Of sections studied together the TypeScript app called all but the first not studied: see StateTest.
                .filterNot { it["f"]!!.jsonPrimitive.content == "notStudied" && "\"with\"" in "${it["a"]}" }
                // One reminder a day, worked out when it rings, took the place of the planned alerts: see NoticesTest.
                .filterNot { it["f"]!!.jsonPrimitive.content == "alerts" }
                // There a series stopped after 200 days, whatever its end: see SingleDaysTest.
                .filterNot { it["f"]!!.jsonPrimitive.content == "expand" && it["r"]!!.jsonArray.size == 200 }
            val wrong = cases.mapNotNull { case ->
                val f = case["f"]!!.jsonPrimitive.content
                val got = runCatching { run(f, case["a"]!!.jsonArray) }.getOrElse { JsonPrimitive("$it at ${it.stackTrace.firstOrNull { s -> "domain" in s.className }}") }
                difference(renamed(case["r"]!!), got)?.let { f to it }
            }
            assertTrue(cases.size > 1500)
            assertTrue(wrong.isEmpty(), "${wrong.size} of ${cases.size} differ: ${wrong.groupingBy { it.first }.eachCount()}\n" + wrong.take(30).joinToString("\n") { "${it.first}${it.second.take(600)}" })
        } finally { TimeZone.setDefault(zone) }
    }
}
