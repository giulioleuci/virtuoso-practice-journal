# Maestro AI: how it behaves

Date: 2027-01-02. Status: approved, in 0.11.6.

## Intent

What Maestro AI does is fixed in its prompts and checks. The musician can only write "about me" and a word about today. They want to choose how it behaves: what it proposes, how far it goes, what it looks at, and to tell it about themselves through set questions. All of it in the settings of Maestro AI.

**Goals:** switches, choices and questions listed below; what an app can check, the app enforces.
**Not goals:** a prompt the musician edits; settings per subject; presets; any change to how routines draw tasks (everything here is Maestro AI only).
**Anti-goal:** a choice that looks applied and is not (see "Same question" below).

## Approaches

| | What | Trade-off |
|---|---|---|
| A | Set questions only | Little code, nothing guaranteed |
| **B (chosen)** | Switches and choices per function, plus the questions | Predictable; many texts in six languages and more tests |
| C | One "style" selector | Simple, no fine control |

Layout chosen from the mock (https://claude.ai/artifact/5QgsCtTkEex85qvQjyVaCg): **P1** a page of its own, **Q1** each question a row that opens a dialog.

## The settings

Numbers are the ones agreed in the conversation. **G**: the app enforces it. **R**: asked of the model, which may not follow.

### Every answer

| # | Setting | Values (default first in bold) | |
|---|---|---|---|
| 1 | Tone | **direct**, neutral, encouraging | R |
| 2 | Length | brief, **normal**, detailed | R |
| 5 | Opening comment (advice and analyses) | **on** | G |

### Advice for today

| # | Setting | Values | |
|---|---|---|---|
| 6, 7, 8 | Looks at performances, homework, skipped tasks | **on** | G (off = not sent) |
| 10-16 | May propose: where to start, tempo, methods, minutes, something not planned, questions for the teacher, put off | **on** each | G |
| 17 | Proposals at most | 1, 3, **5** | G |
| 18 | Tempo above the best clean one | +5%, **+10%**, +15% | G |
| 19 | No faster tempo when relaxation is up to | **2**, 3, never held back | G |
| 21 | Methods together | one, up to three, **no limit** | G |
| 22 | Extra materials at most | 1, **2** | G |
| 23 | Priority | **balance**, performance, homework, weak spots, skipped | R |
| 24 | Where the session starts | **warm-up**, the model decides, the hardest | see below |
| 52 | Lesson days | **no difference**, each hour of lesson takes 15, 30, 45, 60 minutes off | see below |

### Analyses of the sessions

| # | Setting | Values | |
|---|---|---|---|
| 25-28 | Parts: what goes well, where you are stuck, what to try, questions for the teacher | **on** each | G |
| 29 | Points per list, at most | 1, 2, 3, **5**, no limit | G |
| 30 | Looks mostly at (several) | **tempo, quality**, relaxation, steadiness, memory | R |
| 31 | "Stopped" after N sessions | 4, **6**, 10 | G in the hint, R in texts |
| 32 | "Tempo stopped" hint in practice mode | **on** | G |
| 53 | Reads the lessons held | **off** | G (off = not sent) |

### Routine analysis

| # | Setting | Values | |
|---|---|---|---|
| 33 | Works when done at least | **the model judges**, 60, 70, 80, 90% | G |
| 34, 35, 36 | May propose to change days, quantities, materials | **on** each | R |
| 37 | Priority | **continuity**, coverage | R |

### Homework, questions, scores

| # | Setting | Values | |
|---|---|---|---|
| 38 | Days when the homework does not say | 2, **3-5**, every day until the lesson | R |
| 40 | May recommend new pieces or studies unasked | **off** | R |
| 41 | Length of the sections read from a score | short (4-16 bars), **medium** (8-32), long | R |

Removed by the musician: 3 (technical language), 4 (tu/lei), 9 (related material), 20 (minutes per proposal), 39 (default minutes), 48-50 (practical limits, motivation, repertoire).

### Questions (free text, 200 characters, all empty)

42 goal now · 43 what is hard · 44 what not to propose · 45 how the teacher has you study · 46 when and how long you study · 47 a usual session · 51 what counts as progress.

"About me" stays as it is, for anything else.

## How the ones that need it work

- **24, warm-up.** Warm-up means a material of kind `technique` or `exercise`. While a task on one is open today, "where to start" is accepted only for such a task. Without one, the model chooses. "The hardest" is R.
- **40, off.** The model does not bring up new repertoire by itself; asked for it, it answers.
- **52, lesson days.** Hours come from the timetable (`lessonsOn`, end minus start), all subjects added up. Budget = planned minutes of the day minus hours × value, never below 0. The request carries hours and budget. Enforced on such a day: no extra material, no minutes raised, "put off" allowed without a word about today. Reaching the budget is R. Tasks without minutes: only "lighten". Homework planning gets the hours of each day and is asked to lighten those.
- **53, lessons held.** Held means a `Lesson` record: attended and not logged does not exist. Sent for the period read: date, duration when the timetable gives it, notes only with `MaestroStore.notes`. Never the teacher's name. The `sessions` function of a question gets them too, through `Extract.history`.
- **33, threshold.** The app works out the share from the routine's `PlanAsk`: done, plus half of each begun, over planned. It shows the verdict above the reading and sends it. At or above the threshold, `next` is dropped.
- **34-36** all off: a routine analysis has no `next`.
- **5, off.** The comment is still asked for and kept, only not shown. With 25-28 all off it is shown anyway.
- **29** covers all four lists, questions included (today 4 points and 3 questions at most).

## Constraints

- **Same question.** `MaestroDesk` compares the SHA of the data sent (`asked.text`) and answers "unchanged". Every choice that changes an answer must be in that text, not only in the system prompt.
- **Enforced means enforced:** in the schema (a proposal kind or a list that is off cannot be written) and in `checkAdvice` / `checkReview`. Numbers written in the prompts (a tenth faster, one to three methods, at most five, at most three points, 6 or more) follow the setting.
- **Defaults differ from today** for 1, 21, 24, 29, 30, 40, and 17 now holds in the app too (it allows 8). Whoever updates gets them without touching anything.
- **Consent.** Lesson hours and the lessons held are new data: `SENT` goes from 4 to 5, a new `maestro.sent.…` entry, the manual. The answers to 42-51 are "what you write about yourself", already on the list.
- **Storage.** One serializable record in `MaestroStore`, outside backups like "about me", cleared by reset. A button puts the defaults back.
- **Where the answers go.** With `musician`, labelled: advice, analyses, homework, text, questions. Not the test, the session told, the score or the model that only decides. A line in the prompts says that what they ask not to be proposed is not.
- **Screen.** New `Screen` opened from a row under "about me" in `MaestroScreen`; one folded section per table above. What belongs to a part switched off (performances, lessons) is not shown. Added to `ScreensTest`.
- Six languages (`TextsTest`), user manual in Italian and English, the Maestro AI section of `AGENTS.md`.

## Tests

For each G: one answer that breaks the choice is refused or dropped. A changed setting changes the SHA. Lesson data is absent while 52 and 53 are off.

## Left to the builder

Names of fields and keys; caps on characters for "detailed"; the controls (`Toggle`, `Select`, checkboxes for 30).
