# Architecture rules
- Keep reference-tone audio in a dedicated hook with fade-in/out and cleanup; the metronome and tuning tone are mutually exclusive to keep the pitch reference clear.
- Keep chromatic pitch conversion in domain logic and microphone lifecycle in a hook; the tuner screen only presents readings and controls so audio cleanup and note math stay independently testable.
- Keep supplemental piano fixture scenarios in a dedicated seed module sharing a local-calendar anchor; this makes feature coverage and relative dates independently testable.

## README screenshots

`docs/readme-screenshots/{today,library,routine,practice,metronome}.png` are embedded in all four READMEs (`README.md`, `.it`, `.es`, `.de`, always the same English images). Retake the affected images in the same change whenever a UI edit alters that page:

| Image | Page | Regenerate when you change |
|---|---|---|
| `today.png` | Diary "Today" (`/`), incl. skip badges | `Diary.tsx`, task cards, `SkipBadge`, week strip, app shell/nav, theme tokens |
| `library.png` | Library (`/library`) | `Library.tsx`, library item cards, tabs, app shell/nav, theme tokens |
| `routine.png` | Routine editor (`/tasks/routines/edit/<Adaptive workshop id>`) | `RoutineBuilder` and `src/components/schedule/*` editors |
| `practice.png` | Practice mode opened from "Ballade — first theme (slow, voicing)" | `PracticeMode.tsx`, metronome controls, passage/repetition rows |
| `metronome.png` | Standalone metronome (`/metronome`) | `Metronome.tsx`, shared metronome controls |

Global UI changes (fonts, colors, buttons, nav, density) affect all five: retake all. Procedure: `npm run dev`, open a fresh browser origin at 412x915, run `await (await import("/docs/readme-screenshots/seed.mjs")).default()` in the page (English sample data + unexecuted past occurrences for the skip badges), reload, hide scrollbars (`::-webkit-scrollbar{display:none}`), blur the focused `main` (`document.activeElement.blur()`), keep text size at 100%, and screenshot the viewport. If `seed.mjs` breaks, fix it rather than hand-editing data.
