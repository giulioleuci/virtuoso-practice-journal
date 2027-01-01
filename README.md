# Virtuoso Practice Journal

Virtuoso is a local-first practice journal for musicians. It helps plan daily work, record what happened in each session, and keep lesson notes close to the material you are studying.

## Read this in other languages

- [Italiano](README.it.md)
- [Español](README.es.md)
- [Português](README.pt.md)
- [Deutsch](README.de.md)
- [简体中文](README.zh.md)

The [user manual](docs/user/en/README.md) explains how to use the app.

## Screenshots

Phone layout with English sample data.

<table>
  <tr>
    <td align="center"><img src="landing-page/shots/en/today.webp" alt="Today diary" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/library.webp" alt="Library" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/routine.webp" alt="Routine editor" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/practice.webp" alt="Practice mode" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/metronome.webp" alt="Standalone metronome" width="160"></td>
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
    <td align="center"><img src="landing-page/shots/en/methods-hint.webp" alt="Today diary offering last time's study methods as default" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/methods-practice.webp" alt="Practice mode with study methods and the with/without choice" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/recent-sessions.webp" alt="Last three sessions of a section" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/merge-hint.webp" alt="Offer to practice reached sections together" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/merge-done.webp" alt="Sections practiced as one subtask" width="160"></td>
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
    <td align="center"><img src="landing-page/shots/en/library-editor.webp" alt="Library item editor with its sections" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/teacher-questions.webp" alt="Ask the teacher sheet for a piece" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/teacher-answers.webp" alt="Teacher's answers recorded for a piece" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/repertoire.webp" alt="Repertoire list" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/events.webp" alt="Performance events list" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Library item editor</sub></td>
    <td align="center"><sub>Questions to the teacher</sub></td>
    <td align="center"><sub>Teacher's answers</sub></td>
    <td align="center"><sub>Repertoire</sub></td>
    <td align="center"><sub>Events</sub></td>
  </tr>
</table>

### Maestro AI

An optional part that asks a language model for suggestions, with an API key of your own from Google, OpenRouter or a compatible server. It starts switched off. It reads the tasks still open today and what you did lately on them, and suggests what to begin with, a study method, a tempo or a question for the teacher. From homework, or from a few lines you write, it prepares library items, tasks, series, routines and performances; you choose which of these it may suggest, and whether it may change what you already have.

> The AI services are run by other companies, not by Virtuoso. They need the internet and are not guaranteed: they may change or stop at any time without notice, and these functions with them.

Each suggestion can be saved, edited first or discarded. A change shows the value before and after. The app lists what is sent before the first request, and the [user manual](docs/user/en/README.md#maestro-ai) explains it in full. The answers in these images are examples.

<table>
  <tr>
    <td align="center"><img src="landing-page/shots/en/maestro-advice.webp" alt="Advice for today" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/maestro-text.webp" alt="What it may suggest" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/maestro-changes.webp" alt="A change, before and after" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Advice for today</sub></td>
    <td align="center"><sub>What it may suggest</sub></td>
    <td align="center"><sub>A change, before and after</sub></td>
  </tr>
</table>

### Widget

Today's tasks on the home screen, with the metronome, the time and the ratings of the one you are practicing. The session is the same as in the app: start it in one, save it from the other. The metronome is also controlled from its notification.

<img src="landing-page/shots/en/widget.webp" alt="Practice widget on the home screen" width="240">

### Tablet

On a tablet the menu stays at the side and the pages use the whole width, so the tablet can stand on the music rest.

<img src="landing-page/shots/en/tablet.webp" alt="Today on a tablet" width="480">

## What the app does

- **Daily diary and tasks.** Plan practice tasks for a specific day, group them by subject, reorder them, carry unfinished work forward, and mark completion. Tasks can be free text or linked to library material and specific sections.
- **Practice mode.** Run a timed session with a built-in metronome, record BPM, note value, ratings, notes, and per-section results. Start it from a task or straight from a piece in the library; notes, recordings and questions for the teacher are one tap away. Sessions can also be logged without a task.
- **Study methods.** Tick the study aids you use (hands apart, rhythmic variations, accents…) while practicing, plan them in tasks, routines and recurrences, and record whether each result was played with or without them. Readiness counts only results played without methods. Methods added on the fly are offered as the default next time, and the last tempo chip opens the last three sessions of that section.
- **Playing from memory.** Say whether you played a section from memory, and see how much of a piece or of a programme you know by heart.
- **Routines and series.** Let a routine draw tasks from groups of material, or repeat a task until a day or for a number of times. Suspend them while you are away and resume them later: the days in between are not counted as skipped.
- **Library.** Keep pieces, studies, technique work, exercises, and theory items in one place. Each item can have sections, target tempo, tags, techniques, favorites, and repertoire status.
- **Collections and repertoire.** Organize material into collections and mark performable items as part of your repertoire.
- **Performances.** Put concerts, exams and auditions in a page of their own, with a programme of any material, and let routines follow it until the day before.
- **Lessons.** Schedule recurring lessons and prepare each one on a page that gathers what you practiced, the homework and your questions. Take notes and answers while the lesson runs, tie homework to the pieces it is about, and turn it into practice tasks.
- **Tools.** Includes a tuner, a standalone metronome page, session history, analytics, and a printable weekly summary.
- **One reminder a day.** At your time, with what is true when it rings: the tasks still open, an empty day, or the days you have skipped.
- **Backup and portability.** Export and import JSON backups. CSV export too. Audio recordings are in no backup: share the ones you want to keep.
- **Maestro AI (optional).** With your own API key, a language model suggests what to change in the day, and turns homework or a text of yours into materials, tasks, series, routines and performances, reads the history of your sessions back to you, and fills in a piece and its sections, with their bars, from photos or a PDF of the score. Changes show before and after, and nothing is saved without a tap. It answers questions about your practice and, if you allow it, looks works up on IMSLP and Wikipedia.
- **Local-first by default.** Data is stored on the device (SQLite). There is no account and no server-side database in this repository.
- **Android.** A native app for phones and tablets.

## Language support

The interface is available in English (US and UK), Italian, Spanish (Spain and Latin America), Portuguese (Brazil and Portugal), German, and Chinese.

## Tech stack

- Kotlin and Jetpack Compose
- SQLite (`androidx.sqlite`) for data, with screens that update as it changes
- Navigation 3 and kotlinx.serialization
- JUnit, Robolectric and Compose UI tests
- Google's Material Symbols for the icons

## Coming from the React or React Native version

The earlier versions, web/Capacitor (React) and React Native, are deprecated. The same goes for releases up to v0.4.0 of this app. Their journal moves here with a backup:

1. In the earlier app, open Settings and choose **Export data backup**. This app installs beside it: uninstall the old one once your journal is here.
2. Install this app and, at the first launch, tap **Import backup** on the screen that asks for your name. Later on, the same button is in Settings, where it replaces the journal already there.

Name, subjects, library, tasks and sessions all come along. Audio recordings are not part of a backup.

## Local development

Requirements: JDK 21 or later and the Android SDK (8.0 or later on the device), with an emulator or a phone connected.

```bash
# Build and install the debug app, beside the released one
./gradlew installDebug

# Lint and tests
./gradlew lintRelease testDebugUnitTest

# Tests on the connected device
./gradlew connectedDebugAndroidTest

# Debug APK, copied to ./virtuoso-debug.apk
./build-apk.sh

# Release APK (app/build/outputs/apk/release)
./gradlew assembleRelease
```

## Releases and Android updates

- The version is `versionName` in `gradle.properties`. A `v*` tag makes GitHub Actions test and build the Android APK and publish it as a GitHub Release (`virtuoso.apk`).
- **Signing:** release APKs are signed with the author's key, kept outside the repository in `~/.chiavi/virtuoso.jks`, with its password in the Gradle property `virtuosoKeyPassword` (`~/.gradle/gradle.properties`). The release workflow needs the secrets `RELEASE_KEYSTORE_B64` and `RELEASE_KEY_PASSWORD`. Losing the key means a new installation for everyone.

**Releasing a new version** (everything else is automatic):

1. Commit and push your work to `main`.
2. Set `versionName` in `gradle.properties`, commit, and tag: `git tag -a v1.2.3 -m v1.2.3`.
3. `git push --follow-tags`: GitHub Actions builds the APK and publishes the release.

## Project notes

- Practice data stays on the device unless you export it or connect Maestro AI. This optional part is off until you switch it on and give it your own API key; it then sends the provider you chose the names of what you study, with tempos, ratings and dates. Your notes are sent only if you allow it. If you switch on its online search, the words it looks for go to IMSLP, Wikipedia and, with paid models, a web search.

## License

Copyright (C) 2026 Giulio Leuci

This project is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE) for the full text.
