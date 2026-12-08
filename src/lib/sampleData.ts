import { db } from "@/infrastructure/dexie/db";
import { THEORY_LAYERS } from "@/domain/constants/theoryLayers";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import type { NoteVal, SegmentEntry, SegmentMark } from "@/domain/entities/common";
import { sessionContext } from "@/domain/logic/sessionContext";
import { tempoContextKey } from "@/domain/logic/tempoProgression";
import { buildSessionSnapshot } from "@/infrastructure/repositories/dexie/sessionRepository";
import { buildLessonSnapshot } from "@/infrastructure/repositories/dexie/lessonRepository";
import { backupRepository } from "@/infrastructure/repositories/dexie/backupRepository";
import { lessonsService } from "./services";
import { dayKey, parseDayKey, addDays } from "./date";
import { sessionTempoIndexes } from "@/domain/entities/session";
import { seedPianoScenarios } from "./pianoFixtureScenarios";
import { firstThemeRepetitions, practiceModifiers } from "./repetitionFixtures";
const clamp = (n: number, lo: number, hi: number) => Math.max(lo, Math.min(hi, n));
// Deterministic pseudo-random in [0,1) from a seed (so re-seeding is stable).
const rand = (seed: number) => {
  const x = Math.sin(seed * 9301 + 49297) * 233280;
  return x - Math.floor(x);
};

export async function seedSampleData() {
  await backupRepository.wipeAll();
  const now = Date.now();
  const todayDate = new Date(now); todayDate.setHours(0, 0, 0, 0);
  const timestamp = (offset: number, hours = 0) => Math.min(addDays(new Date(now), offset).getTime() + hours * 3600000, now);
  const D = 86400000;

  // ---------- Profile ----------
  await db.profile.put({
    id: "me",
    name: "Wolfgang",
    lang: "it",
    reminderTime: "18:30",
    reminderFreq: "daily",
    reminderDays: [0, 1, 2, 3, 4, 5, 6],
    reminderEnabled: true,
    reminderPreset: "motivational",
    reminderIncludeContext: true,
    recurringAlertEnabled: true, recurringAlertDays: [1, 2, 3, 4, 5],
    missedAlertEnabled: true, missedAlertAfter: 3, alertTime: "09:00",
    lateRecoveryDays: 3,
    carryoverDays: 7,
    graceDay: true,
    groupByPhase: true,
    hideHeroQuote: false,
    weekStartsOn: 1,
    onboarded: true,
    introSeen: true,
    createdAt: timestamp(-200),
  });


  // ---------- Subjects ----------
  const pianoId = (await db.subjects.add({
    name: "Piano", type: "instrument", practiceModifiers,
    layers: ["RH", "LH", "Both", "Slow", "In rhythm", "Memorized"],
    createdAt: timestamp(-200),
  })) as number;
  const harmonyId = (await db.subjects.add({
    name: "Harmony", type: "theory",
    createdAt: timestamp(-200),
  })) as number;

  // ---------- Techniques ----------
  const tech = async (subjectId: number, name: string) =>
    (await db.techniques.add({ subjectId, name, createdAt: now })) as number;

  const tPedal      = await tech(pianoId, "Pedal");
  const tNoPedal    = await tech(pianoId, "Without pedal");
  const tLegato     = await tech(pianoId, "Legato");
  const tStaccato   = await tech(pianoId, "Staccato");
  const tOctaves    = await tech(pianoId, "Octaves");
  const tArpeggios  = await tech(pianoId, "Arpeggios");
  const tTrills     = await tech(pianoId, "Trills");
  const tVoicing    = await tech(pianoId, "Voicing");

  const tFigured    = await tech(harmonyId, "Figured bass");
  const tChorale    = await tech(harmonyId, "Chorale writing");
  const tModulation = await tech(harmonyId, "Modulation");
  const tCounter    = await tech(harmonyId, "Counterpoint");

  // ---------- Library ----------
  // Repertoire (4)
  const chopinBallade = (await db.library.add({
    subjectId: pianoId, kind: "piece",
    title: "Ballade No. 1 in G minor, Op. 23", composer: "Chopin",
targetBpm: 76, noteVal: "quarter",
    techniqueIds: [tPedal, tArpeggios, tOctaves, tVoicing],
    createdAt: timestamp(-90),
  })) as number;

  const bachWtcCsh = (await db.library.add({
    subjectId: pianoId, kind: "piece",
    title: "WTC I — Prelude & Fugue in C# minor, BWV 849", composer: "Bach",
targetBpm: 60, noteVal: "quarter",
    techniqueIds: [tNoPedal, tLegato, tVoicing],
    createdAt: timestamp(-60),
  })) as number;

  const beethoven110 = (await db.library.add({
    subjectId: pianoId, kind: "piece",
    title: "Sonata Op. 110 in A♭ major", composer: "Beethoven",
targetBpm: 92, noteVal: "quarter",
    techniqueIds: [tPedal, tLegato, tVoicing],
    createdAt: timestamp(-180),
  })) as number;

  const nocturne9_2 = (await db.library.add({
    subjectId: pianoId, kind: "piece",
    title: "Nocturne in E♭ major, Op. 9 No. 2", composer: "Chopin",
targetBpm: 132, noteVal: "eighth",
    techniqueIds: [tPedal, tLegato, tTrills],
    createdAt: timestamp(-220),
  })) as number;

  const nocturne9_1 = (await db.library.add({
    subjectId: pianoId, kind: "piece",
    title: "Nocturne in B♭ minor, Op. 9 No. 1", composer: "Chopin",
targetBpm: 116, noteVal: "eighth",
    techniqueIds: [tPedal, tLegato, tVoicing],
    createdAt: timestamp(-40),
  })) as number;

  const wtcCmaj = (await db.library.add({
    subjectId: pianoId, kind: "piece",
    title: "WTC I — Prelude & Fugue in C major, BWV 846", composer: "Bach",
targetBpm: 72, noteVal: "quarter",
    techniqueIds: [tNoPedal, tLegato, tVoicing],
    createdAt: timestamp(-240),
  })) as number;

  const beethoven109 = (await db.library.add({
    subjectId: pianoId, kind: "piece",
    title: "Sonata Op. 109 in E major", composer: "Beethoven",
targetBpm: 84, noteVal: "quarter",
    techniqueIds: [tPedal, tLegato, tVoicing, tTrills],
    createdAt: timestamp(-35),
  })) as number;

  // Manuals (4)
  const hanon = (await db.library.add({
    subjectId: pianoId, kind: "technique",
    title: "Hanon — Exercise 18", composer: "Hanon",
    targetBpm: 104, noteVal: "sixteenth",
    techniqueIds: [tNoPedal, tLegato],
    createdAt: timestamp(-150),
  })) as number;

  const cortot = (await db.library.add({
    subjectId: pianoId, kind: "technique",
    title: "Cortot — Finger equality", composer: "Cortot",
    targetBpm: 80, noteVal: "eighth",
    techniqueIds: [tArpeggios, tTrills],
    createdAt: timestamp(-80),
  })) as number;

  const czerny740 = (await db.library.add({
    subjectId: pianoId, kind: "study",
    title: "Czerny — Study No. 5, Op. 740", composer: "Czerny",
    targetBpm: 120, noteVal: "sixteenth",
    techniqueIds: [tLegato, tStaccato, tArpeggios],
    createdAt: timestamp(-70),
  })) as number;

  const piston = (await db.library.add({
    subjectId: harmonyId, kind: "exercise",
    title: "Piston — Figured bass, Chapter 12", composer: "Walter Piston",
    techniqueIds: [tFigured, tChorale],
    createdAt: timestamp(-70),
  })) as number;

  // Technique items (extra, not counted toward minimums)
  const scales = (await db.library.add({
    subjectId: pianoId, kind: "technique",
    title: "24 scales — major & minor (4 octaves, hands together)",
    startBpm: 80, targetBpm: 132, noteVal: "sixteenth",
    techniqueIds: [tLegato, tStaccato],
    createdAt: timestamp(-120),
  })) as number;

  // 24 segments — one per major and minor key (12 + 12)
  const MAJORS = ["C","G","D","A","E","B","F#","C#","F","Bb","Eb","Ab"];
  const MINORS = ["a","e","b","f#","c#","g#","d#","a#","d","g","c","f"];
  const majorSegmentIds: number[] = [];
  const minorSegmentIds: number[] = [];
  for (const key of MAJORS) {
    const id = (await db.segments.add({
      position: majorSegmentIds.length, itemId: scales, label: `${key} major`, targetBpm: 132, noteVal: "sixteenth",
      layers: ["RH","LH","Both"], techniqueIds: [tLegato],
      createdAt: timestamp(-120),
    })) as number;
    majorSegmentIds.push(id);
  }
  for (const key of MINORS) {
    const id = (await db.segments.add({
      position: MAJORS.length + minorSegmentIds.length, itemId: scales, label: `${key} minor`, targetBpm: 132, noteVal: "sixteenth",
      layers: ["RH","LH","Both"], techniqueIds: [tLegato],
      createdAt: timestamp(-120),
    })) as number;
    minorSegmentIds.push(id);
  }


  await db.library.add({
    subjectId: pianoId, kind: "technique",
    title: "Dominant 7th arpeggios — all keys",
    startBpm: 70, targetBpm: 120, noteVal: "sixteenth",
    techniqueIds: [tArpeggios],
    createdAt: timestamp(-110),
  });

  // Theory (4)
  const secDom = (await db.library.add({
    subjectId: harmonyId, kind: "theory",
    title: "Secondary dominants & tonicization",
    techniqueIds: [tChorale, tModulation],
    createdAt: timestamp(-50),
  })) as number;

  await db.library.add({
    subjectId: harmonyId, kind: "theory",
    title: "Modal mixture & Neapolitan",
    techniqueIds: [tChorale],
    createdAt: timestamp(-30),
  });

  await db.library.add({
    subjectId: harmonyId, kind: "theory",
    title: "Species counterpoint — first & second species",
    techniqueIds: [tCounter, tChorale],
    createdAt: timestamp(-45),
  });

  await db.library.add({
    subjectId: harmonyId, kind: "theory",
    title: "Augmented sixth chords (It / Fr / Ger)",
    techniqueIds: [tChorale, tModulation],
    createdAt: timestamp(-20),
  });

  // ---------- Collections (4) ----------
  const colNocturnesOp9 = (await db.collections.add({
    kind: "collection",
    name: "Nocturnes, Op. 9", composer: "Chopin", catalog: "Op. 9",
    notes: "Three nocturnes dedicated to Madame Camille Pleyel.",
    color: "plum", defaultSubjectId: pianoId,
    createdAt: timestamp(-60), updatedAt: now,
  })) as number;

  const colWtcI = (await db.collections.add({
    kind: "collection",
    name: "Well-Tempered Clavier, Book I", composer: "Bach", catalog: "BWV 846–869",
    color: "blue", defaultSubjectId: pianoId,
    createdAt: timestamp(-60), updatedAt: now,
  })) as number;

  const colBeethovenLate = (await db.collections.add({
    kind: "collection",
    name: "Late Beethoven Sonatas", composer: "Beethoven", catalog: "Op. 101–111",
    color: "terracotta", defaultSubjectId: pianoId,
    createdAt: timestamp(-60), updatedAt: now,
  })) as number;

  const colCzerny = (await db.collections.add({
    kind: "manual",
    name: "Czerny Studies", composer: "Czerny", catalog: "Op. 740",
    notes: "Daily finger-dexterity studies.",
    color: "gold", defaultSubjectId: pianoId,
    createdAt: timestamp(-60), updatedAt: now,
  })) as number;

  const colHanon = await db.collections.add({ kind: "manual", name: "The Virtuoso Pianist", composer: "Hanon", edition: "Student edition", defaultSubjectId: pianoId, createdAt: now, updatedAt: now });
  const colCortot = await db.collections.add({ kind: "manual", name: "Rational Principles of Pianoforte Technique", composer: "Cortot", defaultSubjectId: pianoId, createdAt: now, updatedAt: now });
  const colPiston = await db.collections.add({ kind: "manual", name: "Harmony", composer: "Walter Piston", defaultSubjectId: harmonyId, createdAt: now, updatedAt: now });
  const colDaily = await db.collections.add({ kind: "collection", name: "Daily studies", defaultSubjectId: pianoId, createdAt: now, updatedAt: now });
  const pianoTheory = await db.library.add({ subjectId: pianoId, kind: "theory", title: "Articulation and relaxed touch", notes: "Read before practicing the study.", createdAt: now });
  await db.collectionItems.bulkAdd([
    { collectionId: colHanon, itemId: hanon, position: 0, reference: "Exercise 18", pageStart: 12, pageEnd: 13, createdAt: now },
    { collectionId: colCortot, itemId: cortot, position: 0, reference: "Chapter 1", pageStart: 5, createdAt: now },
    { collectionId: colPiston, itemId: piston, position: 0, reference: "Chapter 12 — Exercise 1", pageStart: 37, createdAt: now },
    { collectionId: colPiston, itemId: secDom, position: 1, reference: "Secondary dominants", pageStart: 42, createdAt: now },
    { collectionId: colCzerny, itemId: pianoTheory, position: 0, reference: "Introduction", pageStart: 1, createdAt: now },
    { collectionId: colDaily, itemId: czerny740, position: 0, reference: "First study", createdAt: now },
    { collectionId: colDaily, itemId: scales, position: 1, createdAt: now },
    { collectionId: colNocturnesOp9, itemId: nocturne9_1, position: 1, createdAt: now },
    { collectionId: colNocturnesOp9, itemId: nocturne9_2, position: 2, createdAt: now },
    { collectionId: colWtcI,         itemId: bachWtcCsh,  position: 1, createdAt: now },
    { collectionId: colWtcI,         itemId: wtcCmaj,     position: 2, createdAt: now },
    { collectionId: colBeethovenLate, itemId: beethoven109, position: 1, createdAt: now },
    { collectionId: colBeethovenLate, itemId: beethoven110, position: 2, createdAt: now },
    { collectionId: colCzerny,       itemId: czerny740,   position: 1, createdAt: now },
  ]);

  // ---------- Repertoire ----------
  for (const itemId of [czerny740, nocturne9_2, wtcCmaj, beethoven110, chopinBallade, bachWtcCsh]) {
    await db.library.update(itemId, { inRepertoire: true, repertoireAddedAt: now });
  }

  // ---------- Performance events + programmes ----------
  const concertId = (await db.performances.add({
    name: "Autumn recital — Sala Verdi",
    kind: "concert",
    date: dayKey(addDays(todayDate, 45)),
    subjectId: pianoId,
    venue: "Sala Verdi, Milano",
    notes: "45-minute programme, no interval.",
    createdAt: timestamp(-30),
  })) as number;

  const examId = (await db.performances.add({
    name: "End-of-year exam",
    kind: "exam",
    date: dayKey(addDays(todayDate, 90)),
    subjectId: pianoId,
    venue: "Conservatorio — Aula magna",
    notes: "Bach + a Classical sonata required.",
    createdAt: timestamp(-20),
  })) as number;

  const auditionId = (await db.performances.add({
    name: "Chamber series audition",
    kind: "audition",
    date: dayKey(addDays(todayDate, 12)),
    subjectId: pianoId,
    venue: "Teatro Comunale",
    createdAt: timestamp(-10),
  })) as number;

  await db.performanceItems.bulkAdd([
    { eventId: concertId, itemId: czerny740, createdAt: now },
    { eventId: concertId,  itemId: chopinBallade, createdAt: now },
    { eventId: concertId,  itemId: nocturne9_2,   createdAt: now },
    { eventId: concertId,  itemId: beethoven110,  createdAt: now },
    { eventId: examId,     itemId: bachWtcCsh,    createdAt: now },
    { eventId: examId,     itemId: beethoven109,  createdAt: now },
    { eventId: auditionId, itemId: nocturne9_1,   createdAt: now },
    { eventId: auditionId, itemId: wtcCmaj,       createdAt: now },
  ]);



  // ---------- Segments ----------
  const seg = async (
    itemId: number, label: string, targetBpm: number,
    noteVal: NoteVal,
    layers: string[], techniqueIds: number[]
  ) => (await db.segments.add({
    itemId, label, position: await db.segments.where("itemId").equals(itemId).count(), targetBpm, noteVal, layers, techniqueIds,
    createdAt: timestamp(-60),
  })) as number;

  const balladeIntro = await seg(chopinBallade, "mm. 1–8 — Introduction",   72, "quarter", ["RH","LH","Both"], [tVoicing, tPedal]);
  const balladeA     = await seg(chopinBallade, "mm. 9–36 — First theme",   76, "quarter", ["RH","LH","Both","Slow"], [tLegato, tVoicing]);
  const balladeB     = await seg(chopinBallade, "mm. 68–94 — Second theme", 84, "quarter", ["Both","In rhythm"], [tPedal, tVoicing]);
  const balladeCoda  = await seg(chopinBallade, "Presto con fuoco — Coda", 132, "quarter", ["RH","Slow"], [tOctaves, tArpeggios]);

  await db.segments.update(balladeIntro, { barStart: 0, barEnd: 8, targetBpm: undefined, noteVal: undefined });
  await db.segments.update(balladeA, { barStart: 9, barEnd: 36 });
  await db.segments.update(balladeB, { barStart: 68, barEnd: 94 });
  await db.segments.update(balladeCoda, { barStart: 208, barEnd: 264 });

  const wtcPrelude = await seg(bachWtcCsh, "Prelude — full",       60, "quarter", ["Both","Memorized"], [tLegato]);
  const wtcFugue   = await seg(bachWtcCsh, "Fugue — exposition",   56, "quarter", ["RH","LH","Both"], [tVoicing]);

  const hanonEx18 = await seg(hanon, "Exercise 18", 104, "sixteenth", ["RH","LH","Both"], [tLegato]);
  const cortotCh1 = await seg(cortot, "Chapter 1 — finger equality", 76, "eighth", ["RH","LH"], [tLegato]);

  // ---------- Lesson recurrences ----------
  const wedDow = 3;
  const lessonRecId = (await db.recurrences.add({
    subjectId: pianoId, teacher: "Prof. Aldo Ferri",
    schedules: [{ dayOfWeek: wedDow, startTime: "17:00", endTime: "18:00", frequency: "weekly" }],
    startDate: dayKey(addDays(todayDate, -90)), color: "terracotta",
    createdAt: timestamp(-100),
  })) as number;

  // Harmony has two weekly slots (Tuesday & Friday)
  const harmonyRecId = (await db.recurrences.add({
    subjectId: harmonyId, teacher: "Prof.ssa Lia Conti",
    schedules: [
      { dayOfWeek: 2, startTime: "15:00", endTime: "16:00", frequency: "weekly" },
      { dayOfWeek: 5, startTime: "10:00", endTime: "11:30", frequency: "weekly" },
    ],
    startDate: dayKey(addDays(todayDate, -84)), color: "blue",
    createdAt: timestamp(-100),
  })) as number;


  // ---------- Past lessons + assignments ----------
  // Build the last 6 Wednesdays (from todayDate)
  const lastSixWeds: Date[] = [];
  {
    const todayDow = todayDate.getDay();
    const offsetToLastWed = ((todayDow - wedDow + 7) % 7) || 7; // strictly past
    let d = addDays(todayDate, -offsetToLastWed);
    for (let i = 0; i < 6; i++) {
      lastSixWeds.push(new Date(d));
      d = addDays(d, -7);
    }
  }
  lastSixWeds.reverse();

  const linkedHomework: { assignmentId: number; itemId: number }[] = [];
  const lessonAssignmentTexts: { text: string; transformed: boolean; pieces: number[] }[][] = [
    [
      { text: "Slow practice mm. 9–36 hands separately at ♩=60", transformed: true, pieces: [chopinBallade] },
      { text: "Hanon 18 at ♩=96, then ♩=104 next week",          transformed: true, pieces: [hanon] },
      { text: "Memorize Bach Prelude entirely",                  transformed: false, pieces: [bachWtcCsh] },
    ],
    [
      { text: "Voicing of inner lines — Ballade first theme",    transformed: true, pieces: [chopinBallade] },
      { text: "Czerny 740 No. 5 — staccato touch, ♩=120",        transformed: true, pieces: [czerny740] },
    ],
    [
      { text: "Op. 110 — work the fugato slowly",                transformed: true, pieces: [beethoven110] },
      { text: "Nocturne Op.9 No.2 — ornament fingerings",        transformed: true, pieces: [nocturne9_2] },
      { text: "Pick up Cortot Ch. 1 again, daily",               transformed: false, pieces: [cortot] },
    ],
    [
      { text: "Bach Fugue — exposition memorized",               transformed: true, pieces: [bachWtcCsh] },
      { text: "Ballade Coda — octaves, slow",                    transformed: true, pieces: [chopinBallade] },
    ],
    [
      { text: "Op. 109 — variations theme, voicing",             transformed: true, pieces: [beethoven109] },
      { text: "Hanon 18 at ♩=104, evenness across both hands",   transformed: true, pieces: [hanon] },
      { text: "Add a recording session this week",               transformed: false, pieces: [] },
    ],
    [
      { text: "Ballade — bring Intro + First theme run-through", transformed: true, pieces: [chopinBallade] },
      { text: "Nocturne Op.9 No.1 — left-hand evenness",         transformed: true, pieces: [nocturne9_1] },
    ],
  ];

  for (let li = 0; li < lastSixWeds.length; li++) {
    const d = lastSixWeds[li];
    const items = lessonAssignmentTexts[li];
    const pieceIds = Array.from(new Set(items.flatMap((a) => a.pieces)));
    const { snapshot, piecesPlayedTitles } = await buildLessonSnapshot(
      pianoId,
      { subjectId: pianoId, teacher: "Prof. Aldo Ferri",
        schedules: [{ dayOfWeek: wedDow, startTime: "17:00", endTime: "18:00", frequency: "weekly" }],
        startDate: dayKey(addDays(todayDate, -90)), color: "terracotta", createdAt: now } satisfies LessonRecurrence,
      pieceIds,
    );

    const lessonId = (await db.lessons.add({
      recurrenceId: lessonRecId, subjectId: pianoId, date: dayKey(d),
      notes: [{ id: "n1", text: "Voicing of inner lines; pedaling for legato bass; tempo control." }],
      piecesPlayed: pieceIds, piecesPlayedTitles, snapshot,
      createdAt: d.getTime(),
    })) as number;
    for (const a of items) {
      const assignmentId = await lessonsService.addAssignment(lessonId, a.text);
      if (a.transformed && a.pieces[0]) linkedHomework.push({ assignmentId, itemId: a.pieces[0] });
    }
  }

  // One past harmony lesson
  {
    const d = addDays(todayDate, -14 - (todayDate.getDay() - 2 + 7) % 7);
    const pieceIds = [piston, secDom];
    const { snapshot, piecesPlayedTitles } = await buildLessonSnapshot(
      harmonyId,
      { subjectId: harmonyId, teacher: "Prof.ssa Lia Conti",
        schedules: [
          { dayOfWeek: 2, startTime: "15:00", endTime: "16:00", frequency: "weekly" },
          { dayOfWeek: 5, startTime: "10:00", endTime: "11:30", frequency: "weekly" },
        ],
        startDate: dayKey(addDays(todayDate, -84)), color: "blue", createdAt: now } satisfies LessonRecurrence,
      pieceIds,
    );

    const lessonId = (await db.lessons.add({
      recurrenceId: harmonyRecId, subjectId: harmonyId, date: dayKey(d),
      notes: [{ id: "n1", text: "Reviewed secondary dominants; introduced Neapolitan sixth." }],
      piecesPlayed: pieceIds, piecesPlayedTitles, snapshot,
      createdAt: d.getTime(),
    })) as number;
    linkedHomework.push({ assignmentId: await lessonsService.addAssignment(lessonId, "Realize 4 figured-bass exercises (Piston ch. 12)"), itemId: piston });
    linkedHomework.push({ assignmentId: await lessonsService.addAssignment(lessonId, "Aural drill: identify V/V vs V in 10 examples"), itemId: secDom });
    await lessonsService.addAssignment(lessonId, "Compose a short period using Neapolitan sixth");
  }

  // ---------- Tasks: history with sessions ----------
  type TaskRow = Parameters<typeof db.tasks.add>[0];

  /** One plan entry per section (or a single whole-task entry) sharing the same targets. */
  const plan = (layers: string[], techniques: number[], bpm?: number, noteVal?: NoteVal, segmentIds?: number[]): SegmentEntry[] =>
    (segmentIds?.length ? segmentIds : [undefined]).map((segmentId) => ({ segmentId, bpm, noteVal, layers, techniques }));

  /** Deterministic session marks for a plan: confidence follows `trend`, `bias` shifts each section. */
  const sessionMarks = (entries: SegmentEntry[], trend: number, seed: number, bias: (k: number) => number = () => 0): SegmentMark[] =>
    entries.map((e, k) => ({
      ...e,
      repetitions: e.repetitions?.map(row => ({ ...row, targetCount: row.count, count: row.count - k })),
      targetBpm: e.bpm,
      targetNoteVal: e.noteVal,
      bpm: e.bpm ? clamp(Math.round(e.bpm - 6 + bias(k) / 2 + rand(seed + k * 17) * 10), 20, 400) : undefined,
      mood: 2 + seed % 4,
      focus: 2 + (seed + k) % 4,
      beatsPerBar: 4,
      confidence: clamp(Math.round((trend + bias(k) - 8 + rand(seed + k * 31) * 18) / 20), 1, 5),
    }));

  const histDays = 84;
  const pastTasks: TaskRow[] = [];

  for (let i = histDays; i >= 1; i--) {
    const dateObj = addDays(todayDate, -i);
    const d = dayKey(dateObj);
    const dow = dateObj.getDay();
    // Rest days keep streak breaks and missed-practice history visible.
    if (i > 7 && i % 11 === 0) continue;

    // Daily Hanon
    pastTasks.push({
      date: d, subjectId: pianoId, linkType: "item", itemId: hanon,
      title: "Hanon — Exercise 18", plan: plan(["RH","LH","Both"], [tLegato], 96, "sixteenth", [hanonEx18]),
      done: true, createdAt: timestamp(-i),
    });

    // Scales 5x/week
    if ([1,2,3,4,5].includes(dow)) {
      pastTasks.push({
        date: d, subjectId: pianoId, linkType: "item", itemId: scales,
        title: "Scales — 4 octaves HT",
        plan: plan(["Both"], [tLegato, tStaccato], 100 + Math.min(20, Math.floor((histDays - i) / 2)), "sixteenth"),
        done: true, createdAt: timestamp(-i),
      });
    }

    // Ballade — every other day
    if (i % 2 === 0) {
      pastTasks.push({
        date: d, subjectId: pianoId, linkType: "item", itemId: chopinBallade,
        title: "Ballade — first theme", plan: plan(["RH","LH","Slow"], [tVoicing, tLegato], 66, "quarter", [balladeA]).map(entry => ({ ...entry, repetitions: firstThemeRepetitions })),
        done: true, createdAt: timestamp(-i),
      });
    }

    // Bach — 3x/week (a few skipped)
    if (i % 3 === 0) {
      pastTasks.push({
        date: d, subjectId: pianoId, linkType: "item", itemId: bachWtcCsh,
        title: "Bach — Fugue exposition", plan: plan(["RH","LH","Both"], [tVoicing], 56, "quarter", [wtcFugue]),
        done: i > 4, skipped: i <= 4 ? false : undefined,
        createdAt: timestamp(-i),
      });
    }

    // Czerny — 2x/week
    if ([2, 6].includes(dow)) {
      pastTasks.push({
        date: d, subjectId: pianoId, linkType: "item", itemId: czerny740,
        title: "Czerny 740 — No. 5 staccato",
        plan: plan(["RH","LH","Both"], [tStaccato, tLegato], 110 + Math.min(10, Math.floor((histDays - i) / 3)), "sixteenth"),
        done: true, createdAt: timestamp(-i),
      });
    }

    // Harmony — 2x/week (theory layers)
    if ([2, 5].includes(dow)) {
      pastTasks.push({
        date: d, subjectId: harmonyId, linkType: "item", itemId: piston,
        title: "Piston — chapter exercises", plan: plan([...THEORY_LAYERS], [tFigured, tChorale]),
        done: true, createdAt: timestamp(-i),
      });
    }

    // Theory aural drill — once a week
    if (dow === 4) {
      pastTasks.push({
        date: d, subjectId: harmonyId, linkType: "item", itemId: secDom,
        title: "Aural drill — secondary dominants", plan: plan(["aural", "analytical"], [tModulation]),
        done: true, createdAt: timestamp(-i),
      });
    }
  }

  // Insert + create sessions for done ones
  for (let idx = 0; idx < pastTasks.length; idx++) {
    const t = pastTasks[idx];
    const id = (await db.tasks.add(t)) as number;
    if (!t.done) continue;

    const fullTask = await db.tasks.get(id);
    if (!fullTask) continue;
    const snapshot = await buildSessionSnapshot(fullTask);

    // Trend: more recent → higher confidence
    const ageDays = Math.round((todayDate.getTime() - parseDayKey(t.date).getTime()) / D);
    const trend = clamp(70 + (histDays - ageDays) * 0.6, 40, 95);

    await db.sessions.add({
      taskId: id, ...sessionContext(fullTask), date: t.date,
      notes: idx % 5 === 0
        ? "Voci interne più chiare; pedale più leggero alla cadenza."
        : undefined,
      marks: sessionMarks(t.plan, trend, idx * 7 + 1),
      snapshot,
      createdAt: Math.min(parseDayKey(t.date).getTime() + 18 * 3600000, now),
    });
  }

  // ---------- Multi-section history: Ballade Intro + A theme run-throughs ----------
  // Adds 8 past sessions with one mark per section so the segment breakdown views have real data.
  for (let k = 0; k < 8; k++) {
    const ageDays = 2 + k * 3; // 2, 5, 8, 11, ... days ago
    const d = dayKey(addDays(todayDate, -ageDays));
    const taskPlan = plan(["RH", "LH", "Both", "Slow"], [tVoicing, tLegato, tPedal], 68, "quarter", [balladeIntro, balladeA]);
    const taskId = (await db.tasks.add({
      date: d,
      subjectId: pianoId,
      linkType: "item",
      itemId: chopinBallade,
      title: "Ballade — Intro + First theme (slow run-through)",
      plan: taskPlan,
      done: true,
      createdAt: timestamp(-ageDays),
    })) as number;
    const fullTask = await db.tasks.get(taskId);
    if (!fullTask) continue;
    const snapshot = await buildSessionSnapshot(fullTask);

    // Intro slightly ahead of the first theme, both improving over time.
    await db.sessions.add({
      taskId,
      ...sessionContext(fullTask),
      date: d,
      notes: k % 3 === 0
        ? "Intro voicing settled; first theme still needs pedal cleanup at bar 16."
        : undefined,
      marks: sessionMarks(taskPlan, clamp(68 + (30 - ageDays) * 0.8, 45, 92), k * 31, (si) => (si === 0 ? 6 : -4)),
      snapshot,
      createdAt: timestamp(-ageDays, 1),
    });
  }

  // ---------- Extra multi-section histories (Bach P&F, Hanon 18, Cortot Ch.1) ----------
  const extraMultiSeg: Array<{
    itemId: number; segmentIds: number[]; title: string;
    targetBpm: number; noteVal: NoteVal;
    layers: string[]; techniques: number[]; count: number; step: number;
  }> = [
    {
      itemId: bachWtcCsh, segmentIds: [wtcPrelude, wtcFugue],
      title: "Bach C# minor P&F — full run",
      targetBpm: 60, noteVal: "quarter",
      layers: ["RH", "LH", "Both", "Memorized"],
      techniques: [tVoicing, tLegato],
      count: 6, step: 4,
    },
    {
      itemId: hanon, segmentIds: [hanonEx18],
      title: "Hanon 18 — HS then HT",
      targetBpm: 104, noteVal: "sixteenth",
      layers: ["RH", "LH", "Both"],
      techniques: [tLegato],
      count: 5, step: 2,
    },
    {
      itemId: cortot, segmentIds: [cortotCh1],
      title: "Cortot Ch. 1 — finger equality drill",
      targetBpm: 80, noteVal: "eighth",
      layers: ["RH", "LH"],
      techniques: [tLegato],
      count: 4, step: 5,
    },
  ];

  let extraSeed = 1000;
  for (const scenario of extraMultiSeg) {
    for (let k = 0; k < scenario.count; k++) {
      const ageDays = 3 + k * scenario.step;
      const d = dayKey(addDays(todayDate, -ageDays));
      const taskPlan = plan(scenario.layers, scenario.techniques, scenario.targetBpm, scenario.noteVal, scenario.segmentIds);
      const taskId = (await db.tasks.add({
        date: d, subjectId: pianoId, linkType: "item",
        itemId: scenario.itemId, title: scenario.title, plan: taskPlan,
        done: true, createdAt: timestamp(-ageDays),
      })) as number;
      const fullTask = await db.tasks.get(taskId);
      if (!fullTask) continue;
      const snapshot = await buildSessionSnapshot(fullTask);

      await db.sessions.add({
        taskId, ...sessionContext(fullTask), date: d,
        marks: sessionMarks(taskPlan, clamp(60 + (30 - ageDays) * 0.9, 40, 92), extraSeed + k * 29, (si) => (si === 0 ? 4 : -3)),
        snapshot,
        createdAt: timestamp(-ageDays, 2),
      });
      extraSeed += 7;
    }
  }

  // ---------- Today + upcoming ----------
  const upcoming: TaskRow[] = [];
  const todayKey = dayKey(todayDate);

  // Hanon — daily template
  const hanonPlan = plan(["RH","LH","Both"], [tLegato], 104, "sixteenth", [hanonEx18]);
  const hanonTpl = (await db.tasks.add({
    date: todayKey, subjectId: pianoId, linkType: "item", itemId: hanon,
    title: "Hanon — Exercise 18", plan: hanonPlan,
    done: false, createdAt: now, importance: "warmup",
    tempoRule: { enabled: true, successes: 2, minConfidence: 4, increase: { kind: "fixed", value: 4, noteVal: "sixteenth" } },
    tempoRuleRevision: 1,
    recurrence: { kind: "interval", everyXDays: 1, startDate: todayKey, occurrences: 14 },
  })) as number;

  // The first task today has a completed cycle but already sits at its target (104): no suggestion.
  const hanonContext = { itemId: hanon, segmentId: hanonEx18, layers: ["RH", "LH", "Both"], techniques: [tLegato] };
  const progressionId = await db.tempoProgressions.add({
    owner: { kind: "recurrence", id: hanonTpl },
    context: hanonContext, contextKey: tempoContextKey(hanonContext),
    tempo: { bpm: 104, noteVal: "sixteenth" }, cycle: 1,
    startedAt: addDays(todayDate, -2).getTime(), ruleRevision: 1,
  });
  const reference = { id: progressionId, cycle: 1, minConfidence: 4 };
  for (const entry of hanonPlan) entry.progression = reference;
  await db.tasks.update(hanonTpl, { plan: hanonPlan });
  for (const age of [2, 1]) {
    const date = dayKey(addDays(todayDate, -age));
    const historicalTask = await db.tasks.where("date").equals(date)
      .filter(task => task.itemId === hanon && task.title === "Hanon — Exercise 18").first();
    if (historicalTask?.id === undefined) throw new Error("Missing Hanon fixture history");
    const historicalPlan = hanonPlan.map(entry => ({ ...entry }));
    await db.tasks.update(historicalTask.id, { recurrenceTaskId: hanonTpl, plan: historicalPlan });
    const snapshot = await buildSessionSnapshot({ ...historicalTask, plan: historicalPlan });
    await db.sessions.where("taskId").equals(historicalTask.id).modify({
      marks: historicalPlan.map((entry): SegmentMark => ({ ...entry, targetBpm: 104, targetNoteVal: "sixteenth", confidence: age === 2 ? 4 : 5 })),
      snapshot,
      createdAt: addDays(todayDate, -age).getTime() + 3600000,
    });
  }
  // Two more progression cases; the section's target tempo is the ceiling for the suggestion:
  // Cortot gets the full +4 step (64 → 68, target 76), Bach Fugue is capped (54 → 56, not 58).
  const progressionCase = async (c: { itemId: number; segmentId: number; title: string; layers: string[]; techniques: number[]; noteVal: NoteVal; working: number }) => {
    const rule = { enabled: true, successes: 2, minConfidence: 4, increase: { kind: "fixed" as const, value: 4, noteVal: c.noteVal } };
    const tplId = (await db.tasks.add({
      date: todayKey, subjectId: pianoId, linkType: "item", itemId: c.itemId, title: c.title,
      plan: plan(c.layers, c.techniques, c.working, c.noteVal, [c.segmentId]),
      done: false, createdAt: now, tempoRule: rule, tempoRuleRevision: 1,
      recurrence: { kind: "interval", everyXDays: 7, startDate: todayKey, occurrences: 1 },
    })) as number;
    const context = { itemId: c.itemId, segmentId: c.segmentId, layers: c.layers, techniques: c.techniques };
    const id = await db.tempoProgressions.add({
      owner: { kind: "recurrence", id: tplId }, context, contextKey: tempoContextKey(context),
      tempo: { bpm: c.working, noteVal: c.noteVal }, cycle: 1, startedAt: addDays(todayDate, -2).getTime(), ruleRevision: 1,
    });
    const ref = { id, cycle: 1, minConfidence: 4 };
    const tplPlan = plan(c.layers, c.techniques, c.working, c.noteVal, [c.segmentId]).map(e => ({ ...e, progression: ref }));
    await db.tasks.update(tplId, { plan: tplPlan });
    for (const age of [2, 1]) {
      const date = dayKey(addDays(todayDate, -age));
      const workPlan = plan(c.layers, c.techniques, c.working, c.noteVal, [c.segmentId]).map(e => ({ ...e, progression: ref }));
      const taskId = (await db.tasks.add({ date, subjectId: pianoId, linkType: "item", itemId: c.itemId, title: c.title, plan: workPlan, done: true, recurrenceTaskId: tplId, createdAt: now - age * D })) as number;
      const task = await db.tasks.get(taskId);
      if (!task) continue;
      await db.sessions.add({
        taskId, ...sessionContext(task), date,
        marks: workPlan.map((e): SegmentMark => ({ ...e, targetBpm: c.working, targetNoteVal: c.noteVal, confidence: age === 2 ? 4 : 5 })),
        snapshot: await buildSessionSnapshot(task), createdAt: addDays(todayDate, -age).getTime() + 3600000,
      });
    }
  };
  await progressionCase({ itemId: cortot, segmentId: cortotCh1, title: "Cortot Ch. 1 — tempo ladder", layers: ["RH","LH"], techniques: [tLegato], noteVal: "eighth", working: 64 });
  await progressionCase({ itemId: bachWtcCsh, segmentId: wtcFugue, title: "Bach Fugue — tempo ladder", layers: ["RH","LH","Both"], techniques: [tVoicing], noteVal: "quarter", working: 54 });

  for (let i = 1; i < 14; i++) {
    upcoming.push({
      date: dayKey(addDays(todayDate, i)), subjectId: pianoId, linkType: "item", itemId: hanon,
      title: "Hanon — Exercise 18", plan: hanonPlan,
      done: false, recurrenceTaskId: hanonTpl, createdAt: now,
    });
  }

  // Ballade — every other day
  const balladePlan = plan(["RH","LH","Slow"], [tVoicing, tLegato], 70, "quarter", [balladeA]).map(entry => ({ ...entry, repetitions: firstThemeRepetitions }));
  const balladeTpl = (await db.tasks.add({
    date: todayKey, subjectId: pianoId, linkType: "item", itemId: chopinBallade,
    title: "Ballade — first theme (slow, voicing)", plan: balladePlan,
    done: false, createdAt: now,
    recurrence: { kind: "interval", everyXDays: 2, startDate: todayKey, occurrences: 7 },
  })) as number;
  for (let i = 2; i <= 12; i += 2) {
    upcoming.push({
      date: dayKey(addDays(todayDate, i)), subjectId: pianoId, linkType: "item", itemId: chopinBallade,
      title: "Ballade — first theme (slow, voicing)", plan: balladePlan,
      done: false, recurrenceTaskId: balladeTpl, createdAt: now,
    });
  }

  // Bach fugue — Mon/Wed/Fri
  const bachPlan = plan(["RH","LH","Both"], [tVoicing], 54, "quarter", [wtcFugue]);
  const bachTpl = (await db.tasks.add({
    date: todayKey, subjectId: pianoId, linkType: "item", itemId: bachWtcCsh,
    title: "Bach — Fugue exposition", plan: bachPlan,
    done: false, createdAt: now,
    recurrence: { kind: "weekdays", days: [1, 3, 5], startDate: todayKey, occurrences: 9 },
  })) as number;
  for (let i = 1; i < 14; i++) {
    const d = addDays(todayDate, i);
    if ([1, 3, 5].includes(d.getDay())) {
      upcoming.push({
        date: dayKey(d), subjectId: pianoId, linkType: "item", itemId: bachWtcCsh,
        title: "Bach — Fugue exposition", plan: bachPlan,
        done: false, recurrenceTaskId: bachTpl, createdAt: now,
      });
    }
  }

  // Harmony — Piston Tue/Fri
  const pistonPlan = plan([...THEORY_LAYERS], [tFigured, tChorale]);
  const pistonTpl = (await db.tasks.add({
    date: todayKey, subjectId: harmonyId, linkType: "item", itemId: piston,
    title: "Piston — chapter exercises", plan: pistonPlan,
    done: false, createdAt: now,
    recurrence: { kind: "weekdays", days: [2, 5], startDate: todayKey, occurrences: 8 },
  })) as number;
  for (let i = 1; i < 14; i++) {
    const d = addDays(todayDate, i);
    if ([2, 5].includes(d.getDay())) {
      upcoming.push({
        date: dayKey(d), subjectId: harmonyId, linkType: "item", itemId: piston,
        title: "Piston — chapter exercises", plan: pistonPlan,
        done: false, recurrenceTaskId: pistonTpl, createdAt: now,
      });
    }
  }

  // One-off tasks for today — coda, multi-section, theory, collection
  upcoming.push({
    date: todayKey, subjectId: pianoId, linkType: "item", itemId: chopinBallade,
    title: "Ballade — Coda octaves (slow)", plan: plan(["RH","Slow"], [tOctaves], 90, "quarter", [balladeCoda]),
    done: false, createdAt: now,
  });

  upcoming.push({
    date: todayKey, subjectId: pianoId, linkType: "item", itemId: chopinBallade,
    title: "Ballade — Intro + First theme (slow run-through)",
    plan: plan(["RH","LH","Both","Slow"], [tVoicing, tLegato, tPedal], 70, "quarter", [balladeIntro, balladeA]),
    done: false, createdAt: now,
  });

  upcoming.push({
    date: todayKey, subjectId: harmonyId, linkType: "item", itemId: secDom,
    title: "Aural drill — secondary dominants", plan: plan(["aural", "compositional"], [tChorale, tModulation]),
    done: false, createdAt: now,
  });

  upcoming.push({
    date: dayKey(addDays(todayDate, 1)), subjectId: pianoId,
    linkType: "collection", collectionId: colNocturnesOp9,
    title: "Nocturnes Op. 9 — review session", plan: plan(["Both", "Memorized"], [tVoicing, tPedal]),
    done: false, createdAt: now,
  });

  upcoming.push({
    date: dayKey(addDays(todayDate, 2)), subjectId: pianoId,
    linkType: "collection", collectionId: colCzerny,
    title: "Czerny — daily set", plan: plan(["RH","LH","Both"], [tLegato, tStaccato]),
    done: false, createdAt: now,
  });

  await db.tasks.bulkAdd(upcoming);

  // Homework from past lessons that already became tasks: link it to the first task of the same piece.
  for (const { assignmentId, itemId } of linkedHomework) {
    const assignment = await db.assignments.get(assignmentId);
    const lesson = assignment ? await db.lessons.get(assignment.lessonId) : undefined;
    const task = await db.tasks.where("itemId").equals(itemId).filter(task => !!lesson && task.date >= lesson.date).first();
    if (task?.id !== undefined) await lessonsService.linkTask(assignmentId, task.id);
  }

  // ---------- Study routine: 24 piano scales ----------
  // Mon/Tue/Thu/Fri (1, 2, 4, 5) — 3 majors + 3 minors per day.
  // Cap=1 per week so each scale is studied exactly once per week.
  {
    const majorsGroup = {
      id: "majors_" + now.toString(36),
      name: "Scale maggiori",
      pool: majorSegmentIds.map((id) => ({ type: "segment" as const, id, repetitions: [{ segmentId: id, repetitions: [
        { id: "scale-turn", fragment: "Cambio di direzione", bpm: 52, noteVal: "quarter" as const, count: 5, modifiers: [practiceModifiers[1], practiceModifiers[2]] },
      ] }] })),
    };
    const minorsGroup = {
      id: "minors_" + now.toString(36),
      name: "Scale minori",
      pool: minorSegmentIds.map((id) => ({ type: "segment" as const, id })),
    };
    const matrix: Record<string, Record<string, number>> = {};
    for (const dow of [1, 2, 4, 5]) {
      matrix[String(dow)] = { [majorsGroup.id]: 3, [minorsGroup.id]: 3 };
    }
    const { studyRoutinesService } = await import("./services");
    await studyRoutinesService.create({
      name: "Routine di scale",
      subjectId: pianoId,
      groups: [majorsGroup, minorsGroup],
      matrix,
      weeksAhead: 4,
      repetitionCap: 1,
      useSpacedRepetition: false,
      startDate: dayKey(todayDate),
    });
  }

  // ---------- Help requests ----------
  await db.helpRequests.bulkAdd([
    {
      itemId: chopinBallade, taskId: balladeTpl,
      question: "How do you shape the inner-voice crescendo in mm. 28–32 without losing the bass line?",
      resolved: false, createdAt: timestamp(-2),
    },
    {
      itemId: bachWtcCsh,
      question: "Best fingering for the stretto entries in the C# minor Fugue?",
      resolved: false, createdAt: now - D,
    },
    {
      itemId: hanon,
      question: "Should I keep Hanon 18 at ♩=104 for another week or push?",
      answer: "Stay at 104 until perfectly even, then jump in 4-bpm steps.",
      answeredAt: timestamp(-3), resolved: true, createdAt: timestamp(-5),
    },
  ]);

  // ---------- Homework captured live in the upcoming lessons ----------
  const nextOn = (dow: number) => dayKey(addDays(todayDate, ((dow - todayDate.getDay() + 7) % 7) || 7));
  const pianoLesson = await lessonsService.ensureFor(pianoId, await db.recurrences.get(lessonRecId), nextOn(wedDow));
  await lessonsService.addAssignment(pianoLesson, "Ballade — coda octaves at ♩=90, hands separately");
  await lessonsService.addAssignment(pianoLesson, "Record the Nocturne Op. 9 No. 2 and listen back");
  const harmonyLesson = await lessonsService.ensureFor(harmonyId, await db.recurrences.get(harmonyRecId), nextOn(2));
  await lessonsService.addAssignment(harmonyLesson, "Analizzare due corali con accordi di sesta aumentata");

  await seedPianoScenarios(todayDate, now, pianoId, harmonyId);
  await db.sessions.toCollection().modify(session => { Object.assign(session, sessionTempoIndexes(session.marks)); });
  // Root weekdays must include the root day; future slots stay inside the rolling window.
  for (const id of [bachTpl, pistonTpl]) {
    const root = await db.tasks.get(id);
    if (!root?.recurrence) continue;
    const days = [...new Set([...(root.recurrence.days ?? []), todayDate.getDay()])];
    await db.tasks.update(id, { recurrence: { ...root.recurrence, days, occurrences: undefined } });
  }
}
