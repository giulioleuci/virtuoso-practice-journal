# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack
Native Android: Kotlin, Jetpack Compose, SQLite. The design was carried over from the earlier web and React Native apps: its own notebook look, not Material's.

## Users
(inferred from the repo and the request, not interviewed) A musician practicing an instrument or studying theory/composition, often with a teacher. Two situations drive design: logging practice quickly mid-session with an instrument in hand, and jotting down homework live during a lesson, then planning tasks calmly at home.

## Product Purpose
Local-first practice journal: plan daily tasks, log sessions per piece section, track repertoire, lessons, and teacher homework. Success: logging costs seconds, not minutes, and nothing the teacher assigned is lost.

## Positioning
Per-section practice tracking (tempo, quality, layers, techniques) plus lesson-to-task homework flow, fully offline but for the optional Maestro AI.

## Operating Context
Used at the instrument (hands busy, phone or tablet) and in lessons (fast typing). All data lives on the device; no backend. Only Maestro AI, off until switched on, sends an extract of it to the provider the musician chose. UI languages: en, it, es, pt, de, zh, with varieties for the UK, Latin America and Portugal.

## Capabilities and Constraints
- Tempo is expressed as a note value = bpm. Note values include whole, half, quarter, eighth, sixteenth plus dotted half/quarter/eighth for compound meters.
- Study materials have five types: piece, study, technical exercise, exercise and theory content. Manuals and collections are separate containers with mixed, ordered indexes and per-link references/pages; materials retain one identity and history across containers.
- Segments have stable IDs, positions, optional bar ranges and either a complete tempo override or the material’s tempo. New plans resolve defaults; saved plans and historical targets/results keep their own values and figures.
- Only pieces and studies enter the repertoire; a performance programme takes material of every kind. A routine can follow a performance: its groups take the programme as it changes and stop the day before. Whoever plays no events switches performances off in Settings: they leave the screens and stay in the journal. So do lessons, with their homework and the questions for the teacher, for whoever has none, and what is played from memory. The first launch asks for all three. The day of a performance is never a day missed, and its programme can be rehearsed in order, with a new draw each time of what an exam asks only in part.
- Backups export version 10 and import versions 4–10, validating owners, contexts and historical references before atomic replacement. Legacy backups have no inferred progression. Demo replacement remains an explicit user action; no startup reset.
- Four per-section ratings (1-5): mood, focus, relaxation, quality. Quality and relaxation are the two asked up front in practice mode (stars for how it sounded, hearts for how relaxed the body was). Quality is required for a new session; relaxation only when the progression rule sets a minimum relaxation; mood and focus are optional context only; quality alone feeds routine weighting. No quality scale, no per-layer or per-technique scores.
- Outside the app: the one reminder of the day says what is true when it rings, starts the first open task or waits an hour, a notification controls the metronome, and a home screen widget practices and logs one section at a time (quality and relaxation both required there). All of them write the same session in progress as practice mode. Recordings, notes, questions, editing and timed blocks stay in the app. Recordings are in no backup, not even Android's: they are shared one at a time.
- Whether a result was played from memory is a yes or no of its own beside the ratings, asked only of what is to be memorized. It feeds the repertoire and the performances, never the draw of the routines.
- Routines and series can be suspended for some days: nothing is planned, and neither skips nor continuity count them.
- Maestro AI is a mode, off at first, on the musician's own API key. It reads an extract chosen field by field and suggests: advice for today, tasks for homework, what the history of the sessions says, a log filled in from a few words, a material and its sections from the pages of a score, and from a homework or a free text new or changed materials, series, routines and performances. It answers one question at a time on the journal, and looks works up in open catalogues if the musician switches that on. A change names every field with its before and after. Nothing is written without a tap, everything can be edited first and undone after, and the requests of a day are limited.

## Product Principles
- Fewest taps to record a session; detail is opt-in.
- One concept, one record: no duplicated fields or tables.
- Capture first, organize later (homework).
- Offline and local-first. What needs the network is optional and says what it sends.

## Evidence on Hand
No users, testimonials or analytics. Sample data in `app/src/main/resources/samples/`.

## Tempo progression

Absolute BPM values are integers from 1 to 400; musical comparisons use exact BPM × note-value weights, with fractional conversions preserved. Stored and displayed original figures remain available.

Optional rules belong to a routine or recurrence root. Contexts separate material/section, layers and techniques. Success requires the planned working tempo and minimum quality, plus minimum relaxation when the rule sets one (default: ignored); rules choose consecutive successes or N within the last M evaluable sessions, with optional reduction after consecutive failures. Reduction takes priority. Missing data is neutral.

Before the first persisted cycle, the latest qualified result in the routine or series supplies the starting tempo. Compatible historical sessions can produce a suggestion immediately. Each accepted change or effective rule edit starts a new persisted cycle. Session references preserve their original cycle and historical quality threshold, including drafts saved later. Target evidence survives cycle changes.

Every change is previewed and explicitly accepted in one transaction. Changed previews require confirmation again; studied, closed, past, source and customized activities are protected. New compatible occurrences inherit only confirmed tempos. Counts derive from sessions, never persisted counters.
