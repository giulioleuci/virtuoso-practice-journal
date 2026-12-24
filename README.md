# Virtuoso Practice Journal

> **Deprecated:** this branch contains the React Native version of Virtuoso. It was replaced by the native Kotlin app on [`main`](https://github.com/giulioleuci/virtuoso-practice-journal/tree/main), the only one still developed. To move your journal, export a backup here (Settings → Export data backup) and import it in the Kotlin app. This code is kept for reference.

Virtuoso is a local-first practice journal for musicians. It helps plan daily work, record what happened in each session, and keep lesson notes close to the material you are studying.

## Read this in other languages

- [Italiano](README.it.md)
- [Español](README.es.md)
- [Deutsch](README.de.md)

## Screenshots

Phone layout with English sample data.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/today.png" alt="Today diary" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/library.png" alt="Library" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/routine.png" alt="Routine editor" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/practice.png" alt="Practice mode" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/metronome.png" alt="Standalone metronome" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Today diary</sub></td>
    <td align="center"><sub>Library</sub></td>
    <td align="center"><sub>Routine editor</sub></td>
    <td align="center"><sub>Practice mode</sub></td>
    <td align="center"><sub>Standalone metronome</sub></td>
  </tr>
</table>

Study methods and merging subtasks.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/methods-hint.png" alt="Today diary offering last time's study methods as default" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/methods-practice.png" alt="Practice mode with study methods and the with/without choice" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/recent-sessions.png" alt="Last three sessions of a section" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-hint.png" alt="Offer to practice reached sections together" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-done.png" alt="Sections practiced as one subtask" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Methods from last time</sub></td>
    <td align="center"><sub>Methods in practice</sub></td>
    <td align="center"><sub>Last sessions of a section</sub></td>
    <td align="center"><sub>Merge offer</sub></td>
    <td align="center"><sub>Sections merged</sub></td>
  </tr>
</table>

Library, teacher questions, repertoire and events.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/library-editor.png" alt="Library item editor with its sections" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-questions.png" alt="Ask the teacher sheet for a piece" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-answers.png" alt="Teacher's answers recorded for a piece" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/repertoire.png" alt="Repertoire list" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/events.png" alt="Performance events list" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Library item editor</sub></td>
    <td align="center"><sub>Questions to the teacher</sub></td>
    <td align="center"><sub>Teacher's answers</sub></td>
    <td align="center"><sub>Repertoire</sub></td>
    <td align="center"><sub>Events</sub></td>
  </tr>
</table>

## What the app does

- **Daily diary and tasks.** Plan practice tasks for a specific day, group them by subject, reorder them, carry unfinished work forward, and mark completion. Tasks can be free text or linked to library material and specific sections.
- **Practice mode.** Run a timed session with a built-in metronome, record BPM, note value, ratings, notes, and per-section results. Sessions can also be logged without a task.
- **Study methods.** Tick the study aids you use (hands apart, rhythmic variations, accents…) while practicing, plan them in tasks, routines and recurrences, and record whether each result was played with or without them. Readiness counts only results played without methods. Methods added on the fly are offered as the default next time, and the last tempo chip opens the last three sessions of that section.
- **Library.** Keep pieces, studies, technique work, exercises, and theory items in one place. Each item can have sections, target tempo, tags, techniques, favorites, and repertoire status.
- **Collections and repertoire.** Organize material into collections and mark performable items as part of your repertoire.
- **Lessons.** Schedule recurring lessons, record lesson notes, run a live lesson view, prepare teacher recap material, and turn lesson assignments into practice tasks.
- **Tools.** Includes a tuner, a standalone metronome page, session history, analytics, and a printable weekly summary.
- **Backup and portability.** Export and import JSON backups. The app also supports CSV export and local file workflows used by the project.
- **Local-first by default.** Data is stored on the device (Dexie, kept in SQLite). There is no account and no server-side database in this repository.
- **Android.** A React Native app built with Expo, for phones and tablets.

## Language support

The interface is available in English, Italian, Spanish, and German.

## Tech stack

- React Native (Expo) and TypeScript, with React Native's own components and `StyleSheet`
- Dexie for data and live queries, saved to SQLite (`expo-sqlite`)
- React Router
- Vitest and Testing Library
- Google's Material Symbols for the icons

## Local development

Requirements: Node.js, npm, JDK 21 and the Android SDK, with an emulator or a phone connected.

```bash
# Install dependencies
npm install

# Build, install and start the app with live reload
npm run android

# Run tests
npm run test

# Lint
npm run lint

# Check translation key coverage
npm run i18n:check

# Release APK (android/app/build/outputs/apk/release)
npm run apk
```

Useful project commands:

```bash
# Full local CI check
npm run ci
```

## Releases and Android updates

- The version lives in `package.json`. To release: `npm version minor`, then `git push --follow-tags`. The `v*` tag makes GitHub Actions build the Android APK and publish it as a GitHub Release (`virtuoso.apk`).
- The Android app checks the latest release at launch and shows an "update available" notice with a download link. Install is manual.
- **Signing limitation:** release APKs are signed with the debug key so they install over an existing debug build without uninstalling (uninstalling erases local data). The repo needs the secret `DEBUG_KEYSTORE_B64` with that same `~/.android/debug.keystore`. The debug key has a publicly known password and is shared by all debug builds on the machine: fine for personal use, not for wider distribution or Play Store. Export a backup before ever switching to a dedicated key, which requires one reinstall.

**Releasing a new version** (everything else is automatic):

1. Commit and push your work to `react-native`.
2. `npm version patch` (or `minor` / `major`): bumps `package.json`, commits and creates the tag.
3. `git push --follow-tags`: GitHub Actions builds the APK and publishes the release.
4. Phones with the app installed show "update available" at next launch; tap it and install the APK over the existing app.

## Project notes

- Practice data stays on the device unless you export it.

## License

Copyright (C) 2026 Giulio Leuci

This project is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE) for the full text.
