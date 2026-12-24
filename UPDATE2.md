# Virtuoso — Update 2 Specification

This document defines high-level requirements for the next set of product and UX improvements in **Virtuoso** (`com.virtuoso.practicejournal`). It specifies **what** must be achieved and **why**, leaving implementation details to the engineer or agent executing each item.

---

## 1. Optional Lessons & Teacher Questions

### Goal
Extend the existing optional-feature mechanism (currently used for recitals/performances) so users who study without a teacher can hide lesson-related workflows without losing data.

### Requirements
- **Disableable Lessons**: Allow `lessons` (lesson timetable, live lesson logging, and homework/assignments) to be switched on or off from Settings, matching the behavior of `performances`:
  - Hiding a feature removes its screens, navigation entries, and related cards/actions from the UI.
  - Existing data, backups, and underlying rules remain intact in the journal.
- **Coupled Teacher Questions**: When `lessons` is disabled, `questions` (*Ask the Teacher* / teacher questions across Library, Today, and item tabs) must also be hidden automatically, as it is only relevant when studying with a teacher.

---

## 2. Onboarding Optional Features Step

### Goal
Let new users tailor the app to their needs right from initial setup instead of discovering optional toggles later in Settings.

### Requirements
- Add a step/section during the initial onboarding flow listing all toggleable features (such as recitals/performances and lessons with teacher questions) with individual switches.
- **Default state**: All optional features must default to **enabled** (`true`), so users only turn off what they do not need.

---

## 3. Language Selection Screen Redesign

### Goal
Make choosing the app language clearer, more scalable as new languages are added, and immediately recognizable.

### Requirements
- Redesign the language selection screen using a **menu/picker pattern** where each option displays the **language name and its flag**.
- **Default language**: Set **English** as the default selection.

---

## 4. Chinese Language Support

### Goal
Expand Virtuoso's localization to support Chinese-speaking musicians.

### Requirements
- Add **Chinese** as a fully supported UI language in the i18n system (language metadata, localized UI strings, date/list formatting rules, and fallback behavior for any secondary localized content such as quotes).
- Include Chinese with its name and flag in the redesigned language selection menu.

---

## 5. Emergency "Switch Interface to English" in Settings

### Goal
Prevent users from getting stuck if they accidentally select a language they cannot read (especially non-Latin scripts like Chinese).

### Requirements
- Add a dedicated recovery control at the **bottom of Settings** (e.g., *"Switch interface to English"* with a flag icon).
- **Always in English**: This label and action must remain in English **across all active UI languages** (never translated into the current language), and tapping it immediately switches the app language back to English.

---

## 6. Standalone Metronome Page Redesign

### Goal
Align the standalone Metronome screen with the cleaner, more consistent UX used during Practice Mode.

### Requirements
- Replace the three separate configuration buttons on the standalone Metronome screen with a **single configuration button** that opens a **modal/sheet** containing the metronome settings, mirroring the pattern already used in the Practice Mode pages.
