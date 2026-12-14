# Mobile schedule editors: routine and recurring task

Date: 2026-12-14. Status: awaiting approval. Scope: `RoutineBuilder` (create and edit) and the repeat section of `NewTaskPage`.

## Intent

Both editors are hard to use on a phone. The routine editor is one page about 2700 px tall with seven jobs stacked (name, groups, material picker, days, options, tempo rule, skip alert), a week grid folded behind "Personalizza la settimana", and its preview at the very bottom. The task editor buries "Ripeti" as the last section, and its pattern is three chained selects, seven single-letter day buttons ("L M M G V S D", two identical M) and an ISO date list as preview.

Goal: on a Pixel 7a (412 dp wide) with the OS text scale at 125%, a musician can build or change a schedule with one thumb, and sees the result of every change on the page they are editing. Both editors follow the same flow and look identical where they do the same job.

## Decisions (the user's)

- Routine: option B. The page is a live summary of tappable rows. Each row opens a bottom sheet with a single task.
- Recurring task: option R2. One summary row opens a sheet with presets, weekdays and a mini calendar.
- Every editable row carries a visible pencil icon. No kebab menus, no `<details>` folds around primary actions, no controls that appear only after a tap with no cue.
- Maximum sharing of components between the two editors; same flow, same look.

## Goals / non-goals / anti-goals

Goals: the flow below; localized, scannable summaries; 48 dp-class targets (repo convention `min-h-11`, 44 px, kept); everything readable at 125% text.

Non-goals: no data-model, Dexie, backup or schedule-generation change. `EditTaskPage`, the lesson `RecurrenceSheet` and the Tasks list are untouched. No new dependency.

Anti-goals: a wizard; actions hidden in menus; two different widgets for "pick weekdays"; fixed heights that clip at 125% text; the sheets turning into a second copy of the old long page.

## Shared flow

1. A page of rows. Each row: small label, value summary (wraps, never truncates), pencil icon button at the right. The whole row is also tappable. A row that is incomplete shows its missing item in text under the summary ("Aggiungi almeno un materiale"), in the warning colour.
2. A tap opens a `ResponsiveSheet` (already in the repo: Drawer on phone, Dialog on desktop). Title, content, one "Fatto" button in the footer.
3. Sheets edit the page's draft state live; "Fatto" only closes. The page-level Annulla/Salva (`FloatingActions`) decides whether the draft is kept. No per-sheet cancel semantics.
4. Save with problems: same pattern `NewTaskPage` already has (`attempted`, `FormErrors`, focus the first problem). The routine editor adopts it in place of the error box at the bottom.

## Shared components (new, in `src/components/schedule/`)

- `EditRow`: label, summary, optional hint (warning), pencil button. Used by every row in both editors.
- `WeekdayPicker`: seven toggles, locale week start, the language's own short weekday name ("lun", "Mon"), `aria-pressed`. Replaces the initials buttons in `RecurrenceFields`, the chips in `RoutineBuilder` and the day tabs' labels.
- `NumberStepper`: minus, value, plus. Extracted from `RoutineBuilder`'s `stepper` and `perDay`. Used for "ogni N giorni", "dopo N volte", "per giorno" and the per-group counts.
- `MonthPreview`: one month, days that get an activity marked, visible previous/next month buttons. Takes a set of ISO dates, so the task sheet (dates from `expandTaskRecurrence`) and the routine "Quando" sheet (weekday set between start date and weeks ahead) both feed it.
- Reused as they are: `ResponsiveSheet`, `ChoiceGroup` (presets and end modes, to be checked at build time), `Tabs`, `FloatingActions`, `FormErrors`, `TempoProgressionFields`, `SkipLevelsFields`. `summarizeRecurrence` moves from `Tasks.tsx` to a shared place and feeds the task row.

## Routine editor

Page: name and subject stay as plain fields, then four rows, then the total ("Fino a 36 attività in 4 settimane"), then `FloatingActions`.

| Row | Summary | Sheet content |
|---|---|---|
| Gruppi | "Brano, Tecnica" | Per group: name, importance, "Unisci i materiali" switch, visible buttons up, down, remove, clear. "Aggiungi gruppo". |
| Materiali | "14 scelti" | Tabs: **Scegli** (group chips, search, kind filter, checklist; a piece's sections open inline under it, not in a popover), **Ordine** (join/split and reorder, the current custom-order UI), **Ripetizioni** (the current repetitions editor, no `<details>`). |
| Quando | "Lun Mer Ven · ×1" | `WeekdayPicker`; per-day counts with `NumberStepper` (single group: one stepper; several groups: the day panel, always visible, not folded); copy-to-weekdays/all/rest as visible buttons; `MonthPreview`; the existing warnings. |
| Avanzate | "4 sett. · uniforme" | Start date, weeks, repetition cap, adaptivity, avoid back-to-back, then tempo rule and skip alert. |

The right-hand preview column is removed: the rows and the total are the preview. `RoutineBuilder.tsx` (693 lines) is split: the page keeps the draft state; each sheet is its own file.

## Recurring task

On `NewTaskPage` the "Ripeti" card becomes one row: "Non si ripete ✎" or "Ogni lun, mer · fino a fine anno ✎". The sheet holds: presets (Non si ripete, Ogni giorno, Lun–Ven, Giorni scelti, Ogni N giorni), `WeekdayPicker` for the chosen-days preset, `NumberStepper` for N, the end mode as chips (fine anno scolastico, prossima lezione, data, dopo N volte), `MonthPreview`. The start date is the page's existing "Data" field, which stays visible whether or not the task repeats, so it leaves the sheet. When the task repeats, a second row "Avanzate" opens the tempo rule and skip alert, the same sheet content as the routine's. `RecurrenceState` and `buildRecurrence` are unchanged; "Non si ripete" is `enabled: false`.

## Phone and 125% text

- Layout in rem and wrapping, never fixed heights. Sheet body scrolls; `ResponsiveSheet` already handles the keyboard inset and 92 dvh.
- Seven weekday toggles at 412 dp: about 44 px wide each. Short names ("mer") must fit at 125%; if not, the picker wraps to two rows rather than shrinking the text.
- Verify in the Playwright browser at 412 px with the root font at 125%, in light and dark, for both editors and every sheet, plus 320 px as the floor. No device or emulator was available for the earlier passes, so say which one produced the evidence.

## Calls I made (change any)

1. The Materiali sheet is a normal tall sheet (92 dvh) and the section list opens inline. If it feels cramped in the browser check, it becomes full height.
2. The desktop preview column is dropped, not kept for wide screens.
3. Tempo rule and skip alert move from page bottom into an "Avanzate" sheet, in the task editor too.
4. `MonthPreview` in the routine sheet shows the weekday pattern between start date and weeks ahead, not the exact generated dates.
5. The lesson `RecurrenceSheet` could use `WeekdayPicker` later; not touched now.

## Tests

Existing tests that touch `RoutineBuilder` and `RecurrenceFields` are updated to the new flow. New: one test per shared component (toggle, step bounds, month marks), one for the task row summary, one routine create-and-edit path through the sheets. i18n keys added in the four languages and unused ones removed.

## Approaches considered

- A, full-screen steps: rejected, bad for editing one thing.
- C, week-first: rejected as the main page; its day panel survives inside "Quando".
- B and R2: chosen by the user.
