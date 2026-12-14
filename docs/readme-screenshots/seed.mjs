// Fixture for the README screenshots: English piano sample data plus unexecuted past occurrences, so the Today cards show "skipped" badges.
// Run in the dev app (npm run dev): `await (await import("/docs/readme-screenshots/seed.mjs")).default()`
import { seedSampleData } from "@/lib/sampleData";
import { db } from "@/infrastructure/dexie/db";
import { addDays, dayKey, parseDayKey } from "@/lib/date";

// The sample set still carries a few Italian strings; swap exact matches in every table.
const EN = {
  "Pianoforte": "Piano", "Armonia": "Harmony", "Prof.ssa Lia Conti": "Prof. Lia Conti",
  "Routine di scale": "Scales routine", "Scale maggiori": "Major scales", "Scale minori": "Minor scales",
  "Laboratorio adattivo — tecnica e repertorio": "Adaptive workshop — technique and repertoire",
  "Frammenti da consolidare": "Fragments to consolidate", "Ripasso del repertorio": "Repertoire review", "Raccolte di esercizi": "Exercise books",
  "Cambio di direzione": "Direction change", "Rallentato": "Slowed down",
  "Terzine · croma e tre semicrome in terzina": "Triplets",
  "Ritmo puntato · croma puntata e semicroma": "Dotted rhythm",
  "Battute 9–12": "Bars 9–12", "Battute 13–16": "Bars 13–16",
  "Ballata — introduzione completata, tema da riprendere": "Ballade — introduction done, first theme to revisit",
  "Riprendere dal primo tema, poi affrontare la coda lentamente.": "Start from the first theme, then take the coda slowly.",
  "Respirazione, postura e rilassamento del polso": "Breathing, posture and wrist relaxation",
  "Sonata op. 110 — recupero del fugato": "Sonata Op. 110 — fugato recovery",
  "Ascolto comparato di due interpretazioni": "Comparative listening to two interpretations",
  "Notturno — pausa programmata": "Nocturne — planned pause", "Notturno — autonomia dal metronomo": "Nocturne — independence from the metronome",
  "Sonata — confronto delle figure ritmiche": "Sonata — rhythmic figures comparison",
  "Bach in Do maggiore — ultimo ripasso": "Bach in C major — last review", "Arabesque — studio concluso": "Arabesque — study completed",
  "Adattato dopo la lezione: privilegiare il legato.": "Adapted after the lesson: favour legato.",
  "Evidenziare il canto senza irrigidire il polso.": "Bring out the melody without stiffening the wrist.",
  "Voci interne più chiare; pedale più leggero alla cadenza.": "Inner voices clearer; lighter pedal at the cadence.",
  "Introduzione fluida e memorizzata.": "Introduction fluent and memorized.",
  "Ascolto delle voci interne; annotazioni separate per ogni frammento.": "Listening to inner voices; separate notes for each fragment.",
  "Cantabile regolare; ascoltare l'accompagnamento.": "Even cantabile; listen to the accompaniment.",
  "Riconoscimento delle cadenze senza spartito.": "Recognizing cadences without the score.",
  "Sessione libera — dettato armonico": "Free session — harmonic dictation",
  "Burgmüller — Arabesque op. 100 n. 2 (archiviato)": "Burgmüller — Arabesque Op. 100 No. 2 (archived)",
  "Curare le voci interne e il cambio di pedale nelle cadenze.": "Shape the inner voices and change pedal at the cadences.",
  "Memoria": "Memorization", "Esame": "Exam", "Polifonia": "Polyphony", "Ripasso": "Review", "Saggio di classe — esperienza conclusa": "Class recital — experience completed",
  "Auditorium del conservatorio": "Conservatory auditorium", "Buon controllo del cantabile; riprendere la coda.": "Good cantabile control; revisit the coda.",
  "Esempio sintetico — La 440 Hz": "Synthetic example — A 440 Hz",
  "Analizzare due corali con accordi di sesta aumentata": "Analyze two chorales with augmented sixth chords",
};
const tr = (v) => typeof v === "string" ? EN[v] ?? v : Array.isArray(v) ? v.map(tr) : v && typeof v === "object" ? Object.fromEntries(Object.entries(v).map(([k, x]) => [k, tr(x)])) : v;

export default async function () {
  await seedSampleData();
  await db.profile.update("me", { lang: "en" });
  localStorage.setItem("lang", "en");
  for (const table of db.tables) if (table.name !== "profile") await table.bulkPut((await table.toArray()).map(tr));

  // Skipped runs: series root id by title → how many occurrences right before today went unexecuted (1, 3, 5 = badge levels 1–3).
  const today = dayKey(new Date());
  const tasks = await db.tasks.toArray();
  const runs = [["Hanon — Exercise 18", 5], ["Bach Fugue — tempo ladder", 3], ["Cortot Ch. 1 — tempo ladder", 1], ["24 scales — major & minor (4 octaves, hands together)", 2]];
  for (const [title, n] of runs) {
    const todays = tasks.find((t) => t.date === today && t.title === title);
    if (!todays) continue;
    const series = tasks.filter((t) => t.title === title && t.date < today && (t.recurrenceTaskId === todays.id || (todays.studyRoutineId !== undefined && t.studyRoutineId === todays.studyRoutineId)));
    const { id, ...base } = series[0] ?? todays;
    for (let i = 1; i <= n; i++) {
      const date = dayKey(addDays(parseDayKey(today), -i));
      const row = series.find((t) => t.date === date);
      if (row) await db.tasks.update(row.id, { done: false });
      else await db.tasks.add({ ...base, date, done: false, recurrence: undefined, recurrenceTaskId: todays.recurrenceTaskId ?? (todays.recurrence ? todays.id : undefined), studyRoutineId: todays.studyRoutineId });
    }
    await db.sessions.where("taskId").anyOf(series.map((t) => t.id)).delete();
  }

  // Study methods: short names for the chips, and a series whose last occurrence added "Hands apart" on the fly, so Today and practice offer it as a default.
  const piano = (await db.subjects.toArray()).find((x) => x.name === "Piano");
  await db.subjects.update(piano.id, { practiceModifiers: ["Hands apart", "Staccato", ...piano.practiceModifiers] });
  const series = (await db.tasks.toArray()).find((t) => t.date === today && t.title === "Ballade — first theme (slow, voicing)" && t.recurrence);
  const { id: _id, recurrence: _recurrence, ...base } = series;
  const mark = (entry, bpm, confidence, extra = {}) => ({ ...entry, bpm, noteVal: "quarter", beatsPerBar: 4, meter: "simple", confidence, ...extra });
  // The section's last five days are rewritten as three distinct sessions, the newest played with a method.
  const since = dayKey(addDays(parseDayKey(today), -5));
  await db.sessions.where("tempoSegmentIds").equals(series.plan[0].segmentId).filter((s) => s.date >= since).delete();
  const sessionsToAdd = [[1, 68, 3, { methods: ["Hands apart"], assisted: true, mood: 4, focus: 4 }], [3, 70, 4, { mood: 4, focus: 3 }], [5, 62, 3, { notes: "Left hand uneven in bar 20." }]];
  for (const [ago, bpm, confidence, extra] of sessionsToAdd) {
    const date = dayKey(addDays(parseDayKey(today), -ago));
    const taskId = await db.tasks.add({ ...base, date, done: true, recurrenceTaskId: series.id });
    await db.sessions.add({ taskId, subjectId: series.subjectId, linkType: "item", itemId: series.itemId, date, durationMs: 900000, createdAt: Date.now() - ago,
      tempoSegmentIds: series.plan.map((e) => e.segmentId), marks: series.plan.map((e) => mark(e, bpm, confidence, extra)) });
  }
}
