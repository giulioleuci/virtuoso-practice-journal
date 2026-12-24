# Architecture rules

> **Deprecated branch.** Replaced by the Kotlin app on `main`. No new features here, and no `v*` tags: releases are shared, and a tag would offer this app to everyone.

- Keep reference-tone audio in a dedicated hook with fade-in/out and cleanup; the metronome and tuning tone are mutually exclusive to keep the pitch reference clear.
- Keep chromatic pitch conversion in domain logic and microphone lifecycle in a hook; the tuner screen only presents readings and controls so audio cleanup and note math stay independently testable.
- Keep supplemental piano fixture scenarios in a dedicated seed module sharing a local-calendar anchor; this makes feature coverage and relative dates independently testable.

## README screenshots

`docs/readme-screenshots/*.png` are embedded in all four READMEs (`README.md`, `.it`, `.es`, `.de`, always the same English images). Retake the affected images in the same change whenever a UI edit alters that page:

| Image | Page | Regenerate when you change |
|---|---|---|
| `today.png` | Diary "Today" (`/`), incl. skip badges and routine cards | `Diary.tsx`, task cards, `SkipBadge`, week strip, app shell/nav, theme tokens |
| `library.png` | Library (`/library`) | `Library.tsx`, library item cards, tabs, app shell/nav, theme tokens |
| `routine.png` | Routine editor (`/tasks/routines/edit/<Adaptive workshop id>`) | `RoutineBuilder` and `src/components/schedule/*` editors |
| `practice.png` | Practice mode opened from "Ballade — first theme (slow, voicing)" | `PracticeMode.tsx`, metronome controls, passage/repetition rows |
| `metronome.png` | Standalone metronome (`/metronome`) | `Metronome.tsx`, shared metronome controls |
| `methods-hint.png` | Today card offering last time's methods | `MethodsHint.tsx`, task cards in `Diary.tsx` |
| `methods-practice.png` | Practice mode, a method ticked, Outcome tab with "with methods" | `MethodsField.tsx`, outcome tab of `PracticeMode.tsx` |
| `recent-sessions.png` | Practice mode, tempo-history chip opened | `RecentRunsSheet.tsx`, `MarkResult.tsx` |
| `merge-hint.png` / `merge-done.png` | Practice mode on "Ballade — Intro + First theme" before / after "Together from here on" | `MergeHint` in `WholePieceHint.tsx` |
| `library-editor.png` | Library "Edit item" sheet on "Ballade", first section opened | `NewLibraryItemSheet.tsx`, `SegmentsEditor.tsx`, `LibraryItemKindFields.tsx` |
| `teacher-questions.png` | "Ask the Teacher" sheet from the Library (a question being written, one open) | `ItemHelpSheet.tsx` |
| `teacher-answers.png` | "Teacher's answers" sheet opened from the Hanon card on Today | `TeacherAnswersSheet.tsx` |
| `repertoire.png` / `events.png` | Repertoire (`/library/repertoire`) and Performances (`?tab=performances`) tabs | `pages/Repertoire.tsx`, `PerformanceEventSheet.tsx` |

Global UI changes (fonts, colors, buttons, nav, density) affect all of them: retake all. Every image is 412x915 (the READMEs show each at `width="160"`): keep new ones the same size.

**Always generate them from the same fixture:** `docs/readme-screenshots/fixture.json`, a fictitious backup (English piano data: skipped runs at three levels, routines, a series whose last run added a method, sections ready to merge). `load.mjs` moves every date and weekday rule so the fixture's day becomes the real today (lessons are off that day, so Today opens on the tasks). Never hand-edit data for a screenshot.

Procedure: start a 1080x2400, 420 dpi emulator with the app installed and empty, then run `python3 docs/readme-screenshots/shots.py`. It imports the fixture, walks the app through `adb` and writes every image. To add a scenario or after a schema change: import the fixture, edit it in the app, export a backup, save it over `fixture.json` and keep `src/application/useCases/readmeFixture.test.ts` green (it checks the fixture still imports and that dates shift correctly).

## Releases and APK updates

- **Version:** `package.json` is the single source (SemVer). `app.config.js` reads it and sets the Android `versionCode` to the commit count (`BUILD_NUMBER` overrides it).
- **Release:** `npm version minor` (or `patch`/`major`), then `git push --follow-tags`. The tag `v*` triggers `.github/workflows/release.yml` (tag must equal `package.json` version): `expo prebuild`, `./gradlew assembleRelease`, GitHub Release with `virtuoso.apk` attached and generated notes.
- **In-app check:** `src/lib/updates.ts` + `UpdateNotice` (mounted in `Index.tsx`) read `releases/latest` on each launch; when newer, a toast offers `releases/latest/download/virtuoso.apk`, which opens in the browser. Installing is manual; there is no native installer.
- **Build tools:** JDK 21 and the Android SDK.
- **Package id:** `com.virtuoso.practicejournal.rn`, not the Capacitor app's: the two install side by side with separate storage, and data moves by backup export and import. The first release from this code reaches Capacitor users through the same update notice, so its notes must tell them to export a backup first.

### Releasing a new version

Releases are fully automated from a tag; never edit the version by hand or build/upload the APK manually.
1. Work committed and pushed on `react-native`; `npm run ci` green.
2. `npm version patch|minor|major` (bumps `package.json`, commits `chore(release): vX.Y.Z`, tags `vX.Y.Z`; needs a clean tracked tree).
3. `git push --follow-tags`.
4. Release APK workflow builds and publishes `virtuoso.apk` (check with `gh run watch` / `gh release view vX.Y.Z`). Installed Android apps show the update notice on next launch; the user taps it and installs the APK over the existing app.

### Signing limitation (important)

- Release APKs are signed with the **debug key** (`~/.android/debug.keystore`, password `android`), on purpose, so they install over the debug build already on the phone. Android refuses an update signed with a different key, and uninstalling erases the local data.
- CI needs that same file as repo secret `DEBUG_KEYSTORE_B64` (`base64 -w0 ~/.android/debug.keystore | gh secret set DEBUG_KEYSTORE_B64`); the workflow fails without it. Never commit the keystore.
- That key is public-known-password and shared by every debug build on the machine: acceptable only for personal distribution. Before any wider distribution or Play Store, switch to a dedicated keystore (strong passwords in secrets, offline backup) and have users reinstall once after exporting a backup.
- Release `versionCode` is the commit count, in local builds too: a build from fewer commits cannot be installed over a newer one.
