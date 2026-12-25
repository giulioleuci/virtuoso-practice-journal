# Proposals: features, UI and UX

All of them are implemented in 0.6.4. Each proposal says how the app behaves today, what would change and why.

## Practice queue

**Today.** After a practice session you save the log, read the summary, go back to Today and look for the next task yourself.

**Proposal.** When the log was opened from practice mode, the summary offers two buttons:

- **Next: <task title>**, the primary button. It opens the first task still open, in the order Today shows, straight into practice mode.
- The current behaviour (close the summary and go back), as a secondary button.

If the summary is switched off, the same two choices appear in a bar at the bottom of Today.

**Why.** On a full day the musician repeats the same trip after every task, with the instrument in hand. The app already knows what comes next. The pause stays available to whoever wants it, so nothing advances by itself.

**Notes.** Today can already open a given task in practice mode, so no new navigation is needed.

## Foot pedal and keyboard

**Today.** The app handles no hardware keys. Bluetooth page-turner pedals act as keyboards and usually send arrow or Page Up / Page Down keys.

**Proposal.** In practice mode and on the standalone metronome:

| Key | Action |
|---|---|
| Page Down, Right arrow, Down arrow | Add a repetition to the current passage |
| Page Up, Left arrow, Up arrow, Space | Start or stop the metronome |

Where there is no passage to count, the first action raises the tempo by one BPM. Keys are ignored while a text field has the focus. Configurable keys only if a real pedal does not fit this scheme.

**Why.** The hands are on the instrument. This is the main situation the product is designed for.

**Notes.** It has to be tried with a real pedal: an emulator is not enough.

## Comparing recordings

**Today.** A clip can be heard only inside the session it was recorded in. The player already pauses one clip when another starts, so takes can be compared back to back.

**Proposal.** The page of each section lists its clips, newest first, each with its date and the tempo reached. Pieces without sections show the same list in their Sessions tab.

**Why.** Hearing how a passage sounded some weeks ago is the most convincing proof of progress a musician can have, and the recordings are already there.

**Notes.** The clip player has to move to `core/ui`, or the library and practice features would depend on each other. A separate Recordings tab was rejected: the tabs of a piece are already tight on a phone. Recordings are still left out of backups, which this proposal does not change.

## One name for each thing

**Today.** The Italian interface calls a thing to study on a given day "attività", "esercizio", "task" or "compito" depending on the screen. "Esercizi" is also a type of material in the library, and "compiti" also means what the teacher assigns. Sections are sometimes "segmenti".

**Proposal.**

| Italian word | Means only | Replaces |
|---|---|---|
| **Attività** | something to study on a given day | task, esercizio, compito |
| **Compito** | what the teacher assigns | (unchanged) |
| **Esercizi** | the type of material in the library | (unchanged, used nowhere else) |
| **Sezione** | a part of a piece | segmento |

In English the interface already says "task" for the first. "Segment" should become "section" there too, and the other languages need the same check.

**Why.** One word for two things, or four words for one, forces the user to work out what a button will do. The user manual currently has to explain it.

**Notes.** Only texts change, plus the user manual and the screenshots that show them.

## The same rating rules in the widget and the app

**Today.** The widget asks for both confidence and relaxation before saving. The log page requires confidence, and asks for relaxation only where the tempo progression counts it.

**Proposal.** The widget follows the rule of the log page.

**Why.** The same session should not be savable in one place and refused in the other. Requiring relaxation everywhere would add a tap to every session.

## Progress shown in the library

**Today.** A row of the library shows composer, tempo, number of sections, tags and techniques. On a phone it says nothing about how the piece is going; only wide screens draw a chart.

**Proposal.** Each row shows the same bar toward the target tempo, stars and hearts that Today shows. On phones, tags and techniques leave the row; search still finds them and the page of the piece still lists them.

**Why.** The library is where you decide what needs work, and today that means opening each piece.

**Notes.** The figures must come from a window of recent sessions, never from the whole history, which grows for years.
