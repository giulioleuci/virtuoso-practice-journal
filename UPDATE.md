# UPDATE: from web-view habits to a native Android interface

A plan, not a changelog: nothing here is implemented yet. It comes from reading the code at `2f077b7`; line numbers refer to that commit. Scrolling, start-up and appearance have not been measured or tried on a device.

The app was first a React web view. Paged lists, oversized sheets and a double press to exit come from there. This plan replaces them with what Android offers, and adds a dark theme.

## Order of work

Each step can be released alone.

| Step | What | Why in this place |
|---|---|---|
| 1 | [Unsaved edits](#1-unsaved-edits) | The only data loss in the list |
| 2 | [Small fixes](#2-small-fixes) | Little work, no dependencies |
| 3 | [Lazy lists](#3-lists-without-pages) | Removes most pagers |
| 4 | [Pages instead of sheets](#4-pages-instead-of-sheets) | Uses the lazy page of step 3 |
| 5 | [Native bottom sheet, filters, pickers](#5-sheets-filters-and-pickers) | Fewer sheets left to convert after step 4 |
| 6 | [Bottom bar](#6-bottom-bar-one-stack-per-tab) | Changes navigation, so it wants the final set of screens |
| 7 | [Dark theme](#7-dark-theme) | Touches every screen, but depends on no other step: can be done at any time |

## 1. Unsaved edits

**Problem.** Pressing Back, or tapping beside a sheet, discards everything typed without a word. Only the session log and the lesson being held keep a draft.

**Affected**
- Sheets: `ItemSheet`, `CollectionSheet`, `EventSheet`, `TeacherSheet`.
- Pages: `RoutineScreen`, `NewTaskScreen`, `EditTaskScreen`, `BulkScreen`.

**Change**
- Each form says whether it differs from what it opened with (`changed`), by comparing its fields with a copy taken at the start. The fields already hold immutable records, so `!=` is enough. One small class in `core/state` does it for all forms.
- Every way out except saving goes through one function: unchanged closes, changed opens a `ConfirmDialog` ("Discard changes?"). That covers Back, a tap outside, the close button and Cancel.
- Pages use `BackHandler(form.changed)`, so the predictive back animation still plays when there is nothing to lose.
- On wide screens the sidebar stays visible beside a form: a tap there must ask too.

**Not covered:** Android ending the app in the background. Only logs and lessons survive that, as today.

**Done when** a test in `FlowsTest` changes a field, goes back, sees the question and finds the text still there after "keep editing"; an untouched form closes at once.

## 2. Small fixes

### 2.1 Dates in US English
`DateField` (`Controls.kt:238`) always writes `dd/MM/yyyy`, so 4 March reads as 3 April in US English. Use `formatDate` with the `short` pattern that `languages.json` already has for each language.

### 2.2 Leaving the app
Remove `ExitGuard` (`Page.kt:53`), its two uses (`Shell.kt`, `Onboarding.kt`) and the text `toast.pressBackAgainToExit`. Intercepting Back on the first screen [blocks Android's back-to-home animation](https://developer.android.com/codelabs/predictive-back). Drafts are already kept, so nothing is lost by leaving.

### 2.3 Archiving a studied item
`LibraryModels.delete` asks for confirmation when the item has been studied, although `removeItem` already returns the function that restores it. Use `feedback.undoable` in both cases and remove `deleting`, `archive`, the `ConfirmDialog` in `Library.kt` and the texts left unused.

Sessions, lessons, teachers, events, routines, questions and subjects keep their confirmation: they have no undo.

### 2.4 Haptic feedback
There is none. Use Compose's `LocalHapticFeedback` for: completing a task, switches, tap tempo, and the BPM buttons. It is silent while recording or tuning, because the microphone would pick it up. No setting of our own: Android has one.

### 2.5 App shortcuts
A long press on the icon offers **Today**, **Metronome** and **Log a session**.
- They must be dynamic (`ShortcutManager`): the texts live in `i18n/*.json` and follow the language of the app, not the phone's. Update them when the language changes.
- `ShellModel.asked` accepts only `Screen.Today`; widen it to `Screen`.
- `MainActivity` is exported: map a fixed set of action names to screens, and never build a screen from what an intent contains.

## 3. Lists without pages

`Page` is a `Column` in a `verticalScroll` (`Page.kt:71`): it composes every row. There is no `LazyColumn` in the app, so today the 17 pagers are what keeps long lists cheap. They cannot just be deleted.

### 3.1 A lazy page
Add `LazyPage` beside `Page`, with content of type `LazyListScope.() -> Unit`. Both share the frame: width, insets, pinned bar, focus kept above the bar.
- A `LazyColumn` cannot stand inside the scrolling `Page`: header, tabs and filters become its first items.
- The bottom bar hides from `scroll.value`; here the same rule reads `LazyListState`.
- Lists that are one tab of a page (`TaskList`, `Recorded`) become `LazyListScope` extensions.
- Give every row a `key` and a `contentType`. In the grouped Library the same item can appear in several collections: its key needs the collection id too, or Compose throws on the duplicate.
- What a row remembers when open must be `rememberSaveable`: rows off screen are forgotten.
- A new search, filter or order goes back to the top, as the pagers did.

### 3.2 Lists that grow for years: lazy

| List | Where | Note |
|---|---|---|
| Library | `LibraryScreen` | Plain and grouped |
| Collections | `CollectionsScreen` | |
| Add from library | `CollectionScreen` | The pieces already in it come first, as items above |
| All tasks | `TaskList` in `Plan.kt` | |
| Recorded lessons | `Recorded` in `Lessons.kt` | Read the homework of each lesson as its row appears |
| Homework to plan | `HomeworkScreen` | |
| History | `HistoryScreen` | See below |
| Notes of past sessions | `NotesHistory` in `Practice.kt` | In a sheet: `Sheet` needs a way to leave scrolling to its content |

**History** also pages its reads: 15 days at a time, so that ten years of sessions never load together. Keep that. `HistoryModel` holds how many groups are shown and adds 15 when the end of the list comes near. Grouping by task, item or section already reads the whole period, and still will. Paging 3 is not needed: reads are local and synchronous.

### 3.3 Short lists: shown whole

| List | Change |
|---|---|
| Later lessons, teachers, method boxes | Remove `Paged` |
| Sections in the item editor (`SectionsEditor`) | Remove the pager; bring a section just added into view |
| Sections of a piece in the routine picker | Remove `Paged` |
| Missed and ignored tasks on Today | First 4 and 5 rows, then "+N more…" with the existing text `history.more` |

### 3.4 Routine materials: last
`Pool` and `PoolOrder` stand inside a sheet of the routine editor. Give them a full-screen `Overlay(solid = true)` with a `LazyColumn`. It must not be a `Screen`: the routine being edited lives in the page and would be lost.

After this, delete `Paged`, `Pager` and the texts `pager.*`.

**Done when** ten years of data (11,000 sessions) scroll without visible stutter in a release build on a real phone, and going back finds each list where it was left.

## 4. Pages instead of sheets

| Now | New screen | Why |
|---|---|---|
| `ItemSheet` | `Screen.EditItem(id, kind)` | Long, with a list of sections; opens a second sheet over itself |
| `EventSheet` | `Screen.EditEvent(id)` | Holds a search and every performable piece, all composed at once: use `LazyPage` |
| `TeacherSheet` | `Screen.EditTeacher(id)` | Four more fields for each timetable slot |
| `RecapSheet` | `Screen.Questions(subject)` | Tabs, groups and answers to write. Opening a piece from it closes the sheet, and Back does not return to it |

As in the task and routine editors, id 0 is a new record, and saving goes back.

For each: the entry in `Nav.kt`, the call in `Screens.kt`, its feature in `Screen.feature` (events: performances; teachers and questions: lessons), its place in `Shell.kt`, `navGone` for the three forms, and a case in `ScreensTest`.

**They stay sheets:** `CollectionSheet` (also opened from the item editor), questions and answers during practice, click options, presets, recent runs, and the rows of `EditSection`. Practice mode and the tuner already fill the screen: moving them into navigation is much work for little gain.

## 5. Sheets, filters and pickers

### 5.1 Native bottom sheet
`Sheet` (`Overlay.kt:151`) draws a handle that cannot be dragged and closes without animation. On phones, replace its inside with Material 3's `ModalBottomSheet`, already a dependency; wide screens keep the dialog. The function keeps its parameters, so callers do not change.
- Keep: our shape and colours, the fixed footer, `tall`, keyboard and system bar insets, the toasts inside the window, and nothing drawn while the page is being left.
- Open it fully (no half-open stop).
- A changed form must refuse the drag *before* the sheet hides, then ask as in step 1.

### 5.2 Filters
On phones `FilterButton` (`Parts.kt`) opens a popover whose fields open more popovers on top. There, open a `Sheet` with a "Done" button; changes still apply live. Wide screens keep the popover. One change covers every filtered list.

### 5.3 Long choices
`Select` and `MultiPicker` list every option in a menu, including all pieces and all composers. Above about 12 options, open a sheet with a search field and a lazy list; reuse `matchesSearch`. Do not put a `LazyColumn` in `Popover`: it measures intrinsic sizes, which lazy lists do not support.

## 6. Bottom bar: one stack per tab

**Problem.** Every tap on a tab adds a page to a single stack. Back then retraces every tab visited, and tapping Library again starts it afresh, without its filters and position.

**Change.** Follow [Google's recipe for Navigation 3](https://developer.android.com/guide/navigation/navigation-3/recipes/multiple-backstacks):
- Each destination of the bar, the sidebar and "More" has its own stack.
- Back at the root of a tab goes to Today; Back on Today leaves the app.
- Tapping the open tab returns to its root.
- A page opened from another tab (a piece from Today) goes on the current stack, and the tab in use stays highlighted.
- State must be kept for each stack, also while it is not shown: a single decorator over the visible stack would drop it.

Keep what `Nav` does now: opening Today or a practice from a notification, `up`, and `forget` for features switched off, now on every stack. `FlowsTest` checks `nav.visits` and needs updating.

## 7. Dark theme

The same notebook at night: warm brown paper, cream ink, terracotta as the only action colour. No pure black, no grey, no dynamic colours. **Light stays the default**, whatever the phone uses.

### 7.1 Choosing it
- **Onboarding, first page:** under the language, a choice between Light and Dark. The page changes at once.
- **Settings, "Preferences and reminders":** a row right after the language.

| Key | en | it | es | pt-BR | de | zh |
|---|---|---|---|---|---|---|
| `onb.theme` | Theme | Tema | Tema | Tema | Design | 主题 |
| `theme.light` | Light | Chiaro | Claro | Claro | Hell | 浅色 |
| `theme.dark` | Dark | Scuro | Oscuro | Escuro | Dunkel | 深色 |

The varieties (`en-GB`, `es-419`, `pt-PT`) need nothing.

### 7.2 Data and state
- `Entities.kt`: `enum class ThemeMode { light, dark }`, and `val theme: ThemeMode? = null` in `Profile`, where absent means light. No schema change. It travels in backups by itself; this app ignores unknown fields, but check that the `react-native` branch does before releasing.
- `core/state`: a class like `Texts`, with the theme picked while there is no profile. Once a profile exists only its own value counts, so importing an old backup during onboarding gives light:

  ```kotlin
  class Appearance(profiles: ProfileRepository) {
      /** The theme picked while there is no profile yet. */
      var picked by mutableStateOf<ThemeMode?>(null)
      val dark by live { (profiles.profile?.let { it.theme ?: ThemeMode.light } ?: picked) == ThemeMode.dark }
  }
  ```
- `AppGraph` builds it, `OnboardingModel` sets `picked` and `finish` writes it to the profile.

### 7.3 Colours
Contrast is computed (WCAG 2) against the page background; the last column is the lowest value over all six surfaces.

| Token | HSL | Hex | On background | Lowest |
|---|---|---|---|---|
| `background` | 28 16 10 | `#1E1915` | | |
| `card` | 28 15 13 | `#26211C` | | |
| `popover` | 28 15 16 | `#2F2823` | | |
| `muted` | 28 13 17 | `#312B26` | | |
| `secondary` | 28 13 19 | `#37302A` | | |
| `accent` | 28 14 20 | `#3A332C` | | |
| `foreground` | 38 28 88 | `#E9E3D8` | 13.6 | 9.8 |
| `mutedForeground` | 34 16 68 | `#BAAFA0` | 8.1 | 5.8 |
| `primary` | 16 58 64 | `#D88A6E` | 6.5 | 4.7 |
| `destructive` | 4 72 70 | `#EA837B` | 6.6 | 4.8 |
| `success` | 138 28 62 | `#83B993` | 7.8 | 5.6 |
| `warning` | 38 62 62 | `#DAAE62` | 8.5 | 6.1 |
| `info` | 207 42 68 | `#8BB1D0` | 7.7 | 5.5 |
| `border` | 28 12 25 | `#473F38` | 1.7 | decorative |
| `input` | 28 13 44 | `#7F6F62` | 3.6 | 2.9 on `muted` |

- `onPrimary` is dark ink, `20 40 10` (`#24160F`): 6.5 on `primary`, 6.7 on `destructive`.
- Subtle fills: `successSubtle` `#213126`, `warningSubtle` `#372C1B`, `infoSubtle` `#212C36`. Their own state colour reaches at least 6.1 on them.
- `border` and `input` are stronger than in the light theme (1.4 and 1.5).

Key colours for subjects, teachers and collections, all at least 5.1 on background, card and popover:

| | Hex | | Hex |
|---|---|---|---|
| terracotta | `#D68466` | coral | `#E88273` |
| sage | `#76B288` | amber | `#E6944C` |
| gold | `#D4A954` | teal | `#5DB6B3` |
| blue | `#7DA7CA` | indigo | `#989EE1` |
| plum | `#C893B6` | slate | `#97A5BA` |

A subject may also have a colour typed as a hex code, possibly too dark for this paper. When it has less than 3:1 against the background, `Subject?.tint` blends it towards `foreground` until it does. The saved colour does not change.

### 7.4 How the code gets them
`object C` holds fixed values. Make it a class with two instances, and keep the name so that most call sites stay as they are:

```kotlin
val LocalPalette = staticCompositionLocalOf { Light }
val C: Palette @Composable get() = LocalPalette.current
```

What then stops compiling needs a decision each time:
- **Text looks** (`T.xs.muted`, `.primary`…) and **modifiers** with a colour in them (`ruleTop`, `ruleBottom`, `paperCard`, `paperRaised`, `field`, `floating`, `soft`, `raised`, `part`) become `@Composable`. Check that lint accepts it: warnings are errors here.
- **Drawing code** (`Canvas`, `drawBehind`: charts, pendulum, tuner dial, sparklines, sidebar line) reads the colour before the drawing block.
- **Top-level values**: `muted` in `Lessons.kt:140`, `SKIP_TONES` in `Today.kt:336`.

Two uses compile but look wrong, because they take `foreground` for "dark":
- the scrim of `Overlay` (`foreground` at 60%) would turn cream: add a `scrim` token;
- the shadows of `soft` and `raised` would glow: add a `shadow` token, black in the dark theme.

### 7.5 Outside Compose
- **System bars:** `MainActivity` and `Overlay` ask for dark icons on light bars; both must follow the theme, also when it changes with the app open.
- **Window background:** set it from the theme, or a light flash shows before the first frame.
- **Splash screen:** on Android 12 and later, `setSplashScreenTheme` chooses it for the next launch. Before that it stays light.
- **No `values-night`:** it follows the phone, not the choice made in the app, and would show dark parts in the light theme.
- **Calendar and clock:** Android's own dialogs. Pass them a dark style, tinted with the dark `primary`.
- **`rememberAsk`:** another platform dialog, titled "Virtuoso" with an "OK" button. Replace its four uses with `ConfirmDialog`, whose button names the action, and delete it.
- **Widget:** the launcher draws it, so it cannot read the theme. Add `dark` to `WidgetView` and set text colours, card, buttons, stars and hearts explicitly, in `widget.xml` and its three row layouts. It redraws when `view` changes.
- **PDF of Progress:** it is a picture of the screen. Provide `Light` while `exporting`, so the file is always on light paper. The printed report is HTML with its own colours: check that it stays light.
- **Unchanged:** launcher icon, notifications, landing page.

### 7.6 Checks
- One test computes the contrast of the text and surface pairs above in both palettes: 4.5 for text.
- `ScreensTest` opens every screen in dark too, in one language.
- `StateTest`: default light; picked in onboarding and saved by `finish`; changed in Settings; an old backup gives light.
- By eye on an emulator: practice mode, metronome, tuner, charts, a sheet, a dialog, the calendar, the widget, and the switch with the app open.

## For every step

- `./gradlew lintRelease testDebugUnitTest`, then a look at the changed screens on an emulator.
- UI tests that look for a row off screen must scroll to it first: a lazy list has not composed it.
- New texts in the six full languages; unused ones removed (`TextsTest`).
- Retake the screenshots listed in `AGENTS.md` for each page changed. They stay in the light theme. Step 7 changes `Theme.kt`: light should look the same, so compare before retaking all of them.
- Keep the documents true: `AGENTS.md` (screens, `LazyPage`, theme) and `DESIGN.md` (sheets, navigation, dark colours).

## Left out on purpose

| Idea | Why not |
|---|---|
| "Follow the phone" as a third theme | Not requested. `ThemeMode` can take a third value later |
| Material You dynamic colours | They would erase the notebook identity |
| Pull to refresh | All data is local and always current |
| Swipe actions on rows | Hidden, and the buttons are already there |
| List and detail side by side on tablets | Worth it only with real tablet users |
| Baseline profile | Only if start-up measured on a real phone is slow |
| Paging 3, ViewModels, new dependencies | Nothing here needs them |
