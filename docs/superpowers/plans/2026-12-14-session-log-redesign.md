# Session log redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild `/log` and `/log?task=ID` as chips + compact per-subtask cards + pencil rows + one-button footer.

**Architecture:** New presentational components under `src/components/diary/log/` consume the existing draft (`useSessionDraft`), marks and validation unchanged; `SessionLogPage.tsx` only composes them. Optional controls move into `EditSection` sheets (`ResponsiveSheet`), the menu reuses `DropdownMenu`.

**Tech Stack:** React 18, TypeScript, Tailwind, shadcn/ui (Drawer/Dialog via `ResponsiveSheet`), Vitest + Testing Library + fake-indexeddb.

**Spec:** `docs/superpowers/specs/2026-12-14-session-log-redesign-design.md`

## Global Constraints
- Saved data, validation (`markErrors`), draft handling, summary sheet, routing: unchanged.
- Strings via `t()` in `en/it/es/de.json` (`src/lib/language/`); same keys in all four.
- Touch targets `min-h-11`+; DESIGN.md tokens only (no new colours).
- `MarksEditor` stays as is (still used by session edit pages); the log pages stop using it.
- Subtasks: order from `orderSubtasks`/`scheduledSubtaskOrder`, labels from `entryLabel` (merged parts "A + B"), one mark per subtask keyed by first section, toggle seeds via `seed(id)`.

## Review Focus
1. Missing confidence on a studied subtask after a failed save: row shows the error, first invalid star group takes focus (`focusFirstInvalid` selector `[role="group"][aria-invalid="true"] button`).
2. Edits made in a sheet (notes, layers, tempo) survive closing it and reach the saved session.
3. Free session without sections (single whole-scope entry, no switch) renders and saves.
4. Theory subjects: no tempo row; layers/techniques open by default behaviour kept in the "Other" sheet summary.
5. Recording in progress blocks save and is not interrupted by opening/closing any sheet.

---

### Task 1: Compact rating row with error state

**Files:** Modify `src/components/shared/RatingScale.tsx`, `src/components/shared/RatingFields.tsx`; Test `src/components/shared/RatingFields.test.tsx` (create).

**Interfaces:**
- Produces: `RatingFields` prop `part?: "confidence" | "extras"` (only with `compact`): `"confidence"` renders just the one-row confidence scale, `"extras"` renders mood, focus and the section-note textarea with no `<details>`. Compact `RatingScale` gains `aria-invalid` on its group and an error line when `required && showError && value === undefined`.

- [ ] **Step 1:** Write tests: `part="confidence"` renders one group named `session.confidenceLabel` and no `rating.moreDetails`; with `showErrors` and no value its group has `aria-invalid="true"` and the text `rating.missing`-style error is shown; `part="extras"` renders mood, focus groups and the note textbox.
- [ ] **Step 2:** Run `npx vitest run src/components/shared/RatingFields.test.tsx`; expect FAIL.
- [ ] **Step 3:** Implement `part` in `RatingFields` and the invalid/error state in the compact branch of `RatingScale` (error text from `t("rating.unanswered")`, `text-destructive`).
- [ ] **Step 4:** Run the test and `src/components/diary/PracticeMode.test.tsx`; expect PASS (practice mode unchanged).
- [ ] **Step 5:** Commit `feat(rating): one-row confidence part with error state`.

### Task 2: Context chips (last session, tempo progression)

**Files:** Create `src/components/diary/log/ContextChips.tsx`; Modify `src/components/diary/LastSessionStrip.tsx` (export `daysAgoLabel`, add `bare` prop rendering the details body without summary), `src/components/diary/BpmSuggestion.tsx` (prop `bare` renders the inner content without `<details>`; prop `onSuggestion?: (has: boolean) => void`); Test `src/components/diary/log/ContextChips.test.tsx`.

**Interfaces:**
- Produces: `ContextChips({ task, onRestart, onInitialized, showTempo }: { task: Task; onRestart: (m: SegmentMark[]) => void; onInitialized: BpmSuggestion's prop; showTempo: boolean })` renders a chip row; chips open `ResponsiveSheet`s. Last chip text: `session.lastSession · ♪ = bpm · daysAgoLabel`; renders nothing when no last session; tempo chip text `tempo.title`, shows a dot (`aria-label` `tempo.suggestionAvailable`) when a suggestion exists.

- [ ] **Step 1:** Tests: with a prior session the chip shows its tempo and opens a sheet containing `logPage.restartFrom` which calls `onRestart`; without prior session no last chip; tempo chip opens the sheet with `tempo.initial` spinbutton (port the flow of `SessionLogPage.test.tsx:168-175`).
- [ ] **Step 2:** Run; expect FAIL.
- [ ] **Step 3:** Implement `bare` variants and `ContextChips`; chip = `button` pill (`min-h-11`, `rounded-full border border-input`).
- [ ] **Step 4:** Run the new tests plus `BpmSuggestion*.test.tsx`; expect PASS.
- [ ] **Step 5:** Commit `feat(log): context chips open last-session and tempo sheets`.

### Task 3: Subtask cards

**Files:** Create `src/components/diary/log/SubtaskCards.tsx`; Test `src/components/diary/log/SubtaskCards.test.tsx`.

**Interfaces:**
- Consumes: `RatingFields part`, `EditSection`, `BpmCoupler`, `RepetitionsEditor`, `MultiChipPicker`.
- Produces: `SubtaskCards` with the same props as `MarksEditor` (`marks, onChange, sections, seed, layerOptions, techniqueOptions, modifiers, isTheory, showTempo, showErrors`). Per section: name + `Switch` (aria-label `"{label}: rating.studied"`); studied card shows confidence row, tempo row (target badge `diary.targetBpm` + `BpmCoupler` labelled `session.bpmReached`; theory/`showTempo=false` hides it) and an `EditSection` labelled `log.other` whose summary joins non-empty of mood/focus, `session.editWorkedOn`-style counts, note and repetitions count, `—` when empty; its sheet holds mood/focus/note (`part="extras"`), repetitions, layers, techniques and the "apply to others" button with `rating.applyReplaces` text and undo toast (same logic as `MarksEditor.applyToOthers`). When 2+ sections, a line `log.partsStudied` `{done, total}` precedes the list. `sections` empty → one whole-scope card without switch.

- [ ] **Step 1:** Tests: toggling studied adds/removes a mark seeded by `seed`; counter shows "1 / 3"-style via `log.partsStudied`; star click sets confidence; Other summary updates after editing a note in the sheet and the note persists after closing; whole-scope card has no switch; apply-to-others copies confidence/mood/focus to other marks and undo restores.
- [ ] **Step 2:** Run; expect FAIL.
- [ ] **Step 3:** Implement; share `applyToOthers` semantics with `MarksEditor` (copy logic, do not change `MarksEditor`).
- [ ] **Step 4:** Run; expect PASS.
- [ ] **Step 5:** Commit `feat(log): compact subtask cards`.

### Task 4: Session block rows

**Files:** Create `src/components/diary/log/SessionBlock.tsx`; Test `src/components/diary/log/SessionBlock.test.tsx`.

**Interfaces:**
- Produces: `SessionBlock({ draft, update, itemTitle, itemId }: { draft: SessionDraft; update: (p: Partial<SessionDraft>) => void; itemTitle?: string; itemId?: number })` replacing `NotesAndHelp`: `EditSection` rows `session.duration` (summary `"{n} min"` or `—`; sheet = `DurationField`), `session.notes` (summary first line of notes/reflections or `—`; sheet = notes, `reflection.improved`, `reflection.nextFocus` textareas), `session.needHelp` (summary on/off text; sheet = switch, question text, `QuestionSectionSelect`, link hint). Clips are not here (stay inline in the page).

- [ ] **Step 1:** Tests: duration summary reflects value; typing notes in the sheet calls `update({notes})` and the row summary shows it; enabling help in the sheet shows its textarea.
- [ ] **Step 2:** Run; expect FAIL.
- [ ] **Step 3:** Implement with `EditSection`.
- [ ] **Step 4:** Run; expect PASS.
- [ ] **Step 5:** Commit `feat(log): session block as summary rows`.

### Task 5: Page assembly, header menu, single footer

**Files:** Modify `src/pages/SessionLogPage.tsx`, `src/components/diary/SessionDraftActions.tsx` (split into `DraftNotice` status line and `DiscardDraftItem` used by the menu; keep the confirm dialog), create `src/components/diary/log/LogMenu.tsx`; Modify `src/pages/SessionLogPage.test.tsx`.

**Interfaces:**
- Produces: `LogMenu({ onLeave, onDiscard, canDiscard, disabled })`: "⋯" `DropdownMenu` with `draft.leave` and (when `canDiscard`) `draft.discard` opening the existing `ConfirmDialog`. `Footer` keeps only `session.saveSession` (`logPage.saving` while busy), bottom padding `pb-32`.

- [ ] **Step 1:** Update `SessionLogPage.test.tsx` to the new UI first: notes/duration/reflections/help reached by opening the matching row; discard through the menu; tempo flow through the chip; mood group check removed. Add: menu offers `draft.leave` and it calls go-back; footer has no `draft.leave` button; failed save with unrated studied subtask focuses its star group.
- [ ] **Step 2:** Run `npx vitest run src/pages/SessionLogPage.test.tsx`; expect FAIL.
- [ ] **Step 3:** Compose `ContextChips`, `SubtaskCards`, inline `ClipDrafts`, `SessionBlock`, `FormErrors`, `Footer` in both `TaskSessionForm` and `FreeSessionForm` (free form keeps its date/subject/item fields on top; no chips).
- [ ] **Step 4:** Run the page tests; expect PASS.
- [ ] **Step 5:** Commit `feat(log): redesigned session log page`.

### Task 6: i18n, checks, visual check

**Files:** Modify `src/lib/language/{en,it,es,de}.json` (keys `log.other`, `log.partsStudied`, `tempo.suggestionAvailable`, any menu label), plus an i18n key-parity test if the repo has one.

- [ ] **Step 1:** Add the keys in all four languages (earlier tasks may use temporary English keys; fix here).
- [ ] **Step 2:** Run `npm run test`, `npm run lint`, `npm run build`; expect all pass.
- [ ] **Step 3:** Run `npm run dev`, seed with `docs/readme-screenshots/seed.mjs`, open a task log at 412x915 with Playwright, screenshot (not committed), check the chips, 3+ subtasks, footer overlap, sheets.
- [ ] **Step 4:** Commit `chore(log): translations`.
