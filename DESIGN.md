---
name: Virtuoso
description: Local-first practice journal for musicians — the Practice Taccuino.
colors:
  print-paper: "#fff"
  print-ink: "#000"
  terracotta-ink: "hsl(16 48% 36%)"
  paper-on-ink: "hsl(40 50% 96%)"
  warm-paper: "hsl(40 30% 96%)"
  warm-ink: "hsl(25 25% 18%)"
  card-paper: "hsl(38 28% 94%)"
  popover-paper: "hsl(38 28% 97%)"
  secondary-paper: "hsl(36 20% 89%)"
  muted-paper: "hsl(38 18% 90%)"
  muted-ink: "hsl(28 18% 33%)"
  accent-paper: "hsl(36 24% 87%)"
  rule-line: "hsl(32 20% 81%)"
  input-line: "hsl(32 25% 78%)"
  destructive-red: "hsl(0 60% 45%)"
  success-sage: "hsl(146 28% 30%)"
  success-subtle: "hsl(130 20% 90%)"
  warning-umber: "hsl(34 70% 30%)"
  warning-subtle: "hsl(40 65% 88%)"
  info-slate-blue: "hsl(207 35% 34%)"
  info-subtle: "hsl(205 30% 91%)"
  key-terracotta: "hsl(16 62% 38%)"
  key-sage: "hsl(146 28% 30%)"
  key-gold: "hsl(38 62% 32%)"
  key-blue: "hsl(207 35% 34%)"
  key-plum: "hsl(320 25% 42%)"
  key-coral: "hsl(8 70% 58%)"
  key-amber: "hsl(28 75% 50%)"
  key-teal: "hsl(178 45% 38%)"
  key-indigo: "hsl(235 40% 50%)"
  key-slate: "hsl(215 20% 45%)"
  dark-background: "#1E1915"
  dark-foreground: "#E9E3D8"
  dark-card: "#26211C"
  dark-popover: "#2F2823"
  dark-primary: "#D88A6E"
  dark-on-primary: "#24160F"
  dark-secondary: "#37302A"
  dark-muted: "#312B26"
  dark-muted-foreground: "#BAAFA0"
  dark-accent: "#3A332C"
  dark-border: "#473F38"
  dark-input: "#7F6F62"
  dark-destructive: "#EA837B"
  dark-success: "#83B993"
  dark-success-subtle: "#213126"
  dark-warning: "#DAAE62"
  dark-warning-subtle: "#372C1B"
  dark-info: "#8BB1D0"
  dark-info-subtle: "#212C36"
typography:
  display:
    fontFamily: "Cormorant Garamond, Georgia, serif"
    fontSize: "2.25rem"
    fontWeight: 600
    lineHeight: 1.15
    letterSpacing: "-0.01em"
  display-phone:
    fontFamily: "Cormorant Garamond, Georgia, serif"
    fontSize: "1.75rem"
    fontWeight: 600
    lineHeight: 1.15
  feature-title:
    fontFamily: "Cormorant Garamond, Georgia, serif"
    fontSize: "1.75rem"
    fontWeight: 600
    lineHeight: 1.25
  headline:
    fontFamily: "Cormorant Garamond, Georgia, serif"
    fontSize: "1.5rem"
    fontWeight: 400
    letterSpacing: "-0.01em"
  title:
    fontFamily: "Cormorant Garamond, Georgia, serif"
    fontSize: "1.25rem"
    fontWeight: 600
    lineHeight: 1.375
  body:
    fontFamily: "\"Atkinson Hyperlegible Next\", system-ui, sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
  control:
    fontFamily: "\"Atkinson Hyperlegible Next\", system-ui, sans-serif"
    fontSize: "0.8125rem"
    fontWeight: 500
  label:
    fontFamily: "\"Atkinson Hyperlegible Next\", system-ui, sans-serif"
    fontSize: "0.75rem"
    fontWeight: 600
    letterSpacing: "0.05em"
  practice-readout:
    fontFamily: "Manrope, "Atkinson Hyperlegible Next", system-ui, sans-serif"
    fontSize: "4.5rem"
    fontWeight: 600
    lineHeight: 1
  practice-readout-phone:
    fontFamily: "Manrope, "Atkinson Hyperlegible Next", system-ui, sans-serif"
    fontSize: "3rem"
    fontWeight: 600
    lineHeight: 1
  practice-readout-page:
    fontFamily: "Manrope, "Atkinson Hyperlegible Next", system-ui, sans-serif"
    fontSize: "8rem"
    fontWeight: 600
    lineHeight: 1
  practice-readout-page-phone:
    fontFamily: "Manrope, "Atkinson Hyperlegible Next", system-ui, sans-serif"
    fontSize: "6rem"
    fontWeight: 600
    lineHeight: 1
  calendar-caption:
    fontFamily: "\"Atkinson Hyperlegible Next\", system-ui, sans-serif"
    fontSize: "0.6875rem"
    fontWeight: 400
  status-badge:
    fontFamily: "\"Atkinson Hyperlegible Next\", system-ui, sans-serif"
    fontSize: "0.625rem"
    fontWeight: 500
  numeric:
    fontFamily: "Manrope, "Atkinson Hyperlegible Next", system-ui, sans-serif"
    fontWeight: 600
    letterSpacing: "-0.01em"
    fontFeature: "\"tnum\" 1, \"ss01\" 1"
rounded:
  sm: "4px"
  field-top: "8px"
  paper: "6px"
  lg: "10px"
  full: "9999px"
spacing:
  gutter-phone: "14px"
  gutter-tablet: "28px"
  gutter-desktop: "36px"
  section: "24px"
components:
  button-primary:
    backgroundColor: "{colors.terracotta-ink}"
    textColor: "{colors.paper-on-ink}"
    typography: "{typography.control}"
    rounded: "{rounded.full}"
    height: "44px"
    padding: "8px 16px"
  button-outline:
    backgroundColor: "{colors.card-paper}"
    textColor: "{colors.warm-ink}"
    rounded: "{rounded.full}"
    height: "44px"
  button-ghost:
    textColor: "{colors.muted-ink}"
    rounded: "{rounded.full}"
  switch:
    height: "44px"
    width: "44px"
  input:
    backgroundColor: "{colors.muted-paper}"
    textColor: "{colors.warm-ink}"
    rounded: "{rounded.field-top} {rounded.field-top} 0 0"
    height: "44px"
    padding: "10px 12px"
  paper-card:
    backgroundColor: "{colors.card-paper}"
    rounded: "{rounded.paper}"
  paper-raised:
    backgroundColor: "{colors.card-paper}"
    rounded: "{rounded.lg}"
  nav-item-active:
    textColor: "{colors.terracotta-ink}"
    rounded: "{rounded.lg}"
    height: "46px"
---

# Design System: Virtuoso

## Overview

**Creative North Star: "The Practice Taccuino"**

A warm paper notebook that lives on the music stand. Warm ink on quiet paper, a single terracotta voice for action, and a handful of colored tabs (the key colors) that mark recurring lessons and subjects. The serif is the handwriting on the cover and the section titles; everything the musician operates is set in a hyperlegible sans (Atkinson Hyperlegible Next), and every number that matters during practice (tempo, counts, durations) is set in tabular Manrope so it can be read at arm's length.

The app is an Operate surface: density is moderate, lists and sections stay open on the page instead of being boxed, and boxes appear only where something is selectable or tactile. Ambition shows as precision: aligned numerals, consistent 44px controls, calm transitions that respect reduced motion.

**Key Characteristics:**
- Warm paper and ink, never pure white or pure black on screen. Print uses plain white and black.
- One action color (terracotta); state colors (sage, umber, slate blue) never double as actions.
- Serif for headings only; sans for every control; Manrope tabular numerals for every measured value.
- Open lists separated by rules; outlined paper cards only for selectable tiles and nested fields.
- Phone first: five equally weighted bottom navigation destinations (the active one marked by a terracotta bookmark tab on the top edge), a floating action bar for save/cancel.

## Colors

Warm, low-chroma paper neutrals with one earthy action color and muted state hues; all tokens are in `core/ui/Theme.kt` (`Light` and `Dark`, read as `C`; the names below, in camel case).

### Primary
- **Terracotta Ink** (`--primary`): buttons, active navigation, links, focus outlines, the text caret. Tuned for AA contrast on paper and on the tinted active-nav background (`primary/10`).

### Neutral
- **Warm Paper** (`--background`): page background, sidebar.
- **Warm Ink** (`--foreground`): body text and headings.
- **Card Paper** (`--card`): cards, inputs, bottom navigation, floating bars.
- **Popover Paper** (`--popover`): menus and popovers, a touch lighter than cards.
- **Secondary / Muted / Accent Paper**: hover fills (`secondary/40`), skeletons, selection highlight.
- **Muted Ink** (`--muted-foreground`): secondary text, inactive nav, hints.
- **Rule Line / Input Line** (`--border`, `--input`): dividers, outlines, field strokes.

### State
- **Success Sage**, **Warning Umber**, **Info Slate Blue**, each with a `-subtle` fill: practice state (done, due, informational). **Destructive Red** for delete and errors.

### Key colors
- **Terracotta, Sage, Gold, Blue, Plum, Coral, Amber, Teal, Indigo, Slate** (`--key-*`): user-assigned color tabs for subjects and lesson recurrences. Data colors, not decoration.

### Dark
The same notebook at night: warm browns for paper, cream for ink, a lighter terracotta with dark text on it. Light is the default and dark is picked in the app, for the app and for the widget separately, never taken from the phone. Surfaces grow lighter as they rise (background, card, popover); shadows and the scrim (60%) are black. Key colors have their own dark values, and a colour typed by hand is blended towards the ink until it reaches 3:1 on the page. Text keeps 4.5:1 on every surface in both themes (`PaletteTest`). PDFs and prints stay on light paper.

### Named Rules
**The One Voice Rule.** Terracotta is the only action color. Success, warning and info hues mark state and never style a button.

**The Tab, Not Paint Rule.** Key colors mark an entity the user colored (a dot, a strip, a chip edge). They never fill large surfaces.

## Typography

**Display Font:** Cormorant Garamond (with Georgia, serif)
**Body Font:** Atkinson Hyperlegible Next (with system-ui, sans-serif), rescaled by `scripts/build-fonts.py` to the x-height of the previous face (0.54)
**Numeric Font:** Manrope with tabular figures (`Fonts.numeric`)

**Character:** A literary serif for titles against a neutral, workmanlike sans; the pairing reads as a notebook with printed headings and practical entries. Fonts are embedded in the app.

### Hierarchy
- **Display** (600, 2.25rem, 1.75rem on phone, 1.15): page titles.
- **Feature title** (600, 1.75rem): next-teacher title and compact wordmark; the desktop wordmark steps to 2rem.
- **Headline** (400, 1.5rem): section titles.
- **Title** (600, 1.25rem, snug): empty-state titles, card titles.
- **Body** (400, 0.875rem): running text, hints; long hints capped at 60ch.
- **Control** (500, 0.8125rem): buttons, nav items, desktop inputs. Inputs use 1rem.
- **Label** (600, 0.75rem, uppercase, wider tracking): small group labels.
- **Numeric** (Manrope 600, tabular): BPM, counts, durations, badges.
- **Practice readout** (Manrope 600, 4.5rem, 3rem on phone, line height 1): the metronome tempo, flanked by the ±1/±5 steps so practice mode fits one phone screen.
- **Free-practice readout** (Manrope 600, 8rem, 6rem on phone): the standalone metronome page, where the tempo is the whole screen.
- **Calendar caption** (0.6875rem): desktop calendar previews; full task text remains in the selected day list.
- **Status badge** (0.625rem): the secondary filter-count badge; the control’s accessible name includes its count.

### Named Rules
**The Serif Is For Titles Rule.** Headings use `.serif`; controls, labels and numbers never do.

**The Measured Numbers Rule.** Any value a musician compares over time (tempo, minutes, counts) uses tabular numerals so columns and readouts do not jitter.

## Layout

Mobile-first single column. Page gutters are 14px on phone, 28px from 700px, 36px from 1151px; phone list rows use 12px vertical padding. From 700px a fixed left sidebar (195px, 208px from 1151px, 250px from 1600px) replaces the bottom navigation. Pages use a 1200px max content width, forms a narrower column. Page headers sit 16px (phone) or 24px above content; section headers 12px above their list.

The phone bottom navigation is 72px tall plus the safe-area inset and hides on scroll down, while logging/planning in a form, or when the soft keyboard opens; the pinned bar stays above it and above the keyboard. Main content reserves 7rem of bottom padding on phone so the last row clears the navigation.

Pages run edge to edge: they scroll under the status bar, where the paper thickens (`StatusGuard`) so that its icons stay legible, and behind the gesture handle. Nothing to read or tap stays under the bars or the camera (`edges` in `Page.kt`). Behind Android's three buttons there is a strip of paper.

## Elevation & Depth

Mostly flat, depth by tonal layering (paper, card paper, popover paper) and 1px rules. Shadows are warm (ink-tinted) and quiet, used only for tactile or floating surfaces.

### Shadow Vocabulary
- **Soft** (`Modifier.soft`: `0 2px 6px hsl(25 25% 18% / 0.05)`): `paper-raised` surfaces (forms, next lesson, metronome).
- **Raised** (`Modifier.raised`: `0 6px 20px -4px hsl(25 25% 18% / 0.12)`): floating action bar.

### Named Rules
**The Open Page Rule.** Ordinary lists and sections stay open on the page, separated by rules. Outlines (`paper-card`) are for selectable tiles and nested fields; shadows (`paper-raised`) for tactile surfaces only.

## Shapes

Tight corners with pill buttons. Buttons and chips are fully rounded (`R4.full`; icon buttons are circles); fields have 8px top corners and a flat bottom edge; small radius 4px (`R4.sm`), paper cards 6px (`R4.md`), raised surfaces, floating bars and sheets 10px (`R4.lg`).

## Components

### Buttons
- **Shape:** pill (`R4.full`); icon buttons are circles.
- **Primary:** terracotta fill, paper text, 48px minimum on phones, 44px elsewhere, 13px medium label; it dims while pressed.
- **Outline:** card-paper fill with rule-line border; **Ghost:** muted ink; **Small:** the same hit height with a compact label and narrower padding.
- **Focus:** for hardware keyboards, a double ring in the shape of the control, ink outside and paper inside, so that it stands out on every fill (`Dim` in `Theme.kt`). Under a mouse a control darkens by 6%.

### Inputs / Fields
- **Style:** muted-paper fill, no outline, a 2px input-line bottom edge, 8px top corners, 44px tall (48px on phones), terracotta caret. Selects, date/time fields and the multi-select trigger share it.
- **Focus:** the bottom edge turns terracotta and the fill darkens slightly. **Disabled:** 50% opacity.
- **Capture field:** a one-line field that grows with its text up to 40% of the viewport, then scrolls. Enter adds homework. In a lesson note, Enter inserts a line break and the add button saves the note. Unsent text survives closing the app. A label-style caption sits above it and a 44px outline + button beside it. Used for live lesson homework and notes, which sit together under the header; their entries follow below a rule, newest first, under title-size serif headings.

### Switches, selects and menus
- Switches retain a quiet 24px track inside a 44px square hit area.
- Rows that touch one another (menu items, select options, radio buttons, checkboxes) are at least 48px tall, as nothing around them widens the target; more than 12 options open in a sheet with a search.
- Compact controls (rating symbols aside, 32px wide in one row) keep a 44px-tall hit area.
- Named controls expose pressed, checked or expanded state where applicable.

### Cards / Containers
- **paper-card:** card paper, 1px rule border, 6px radius. Selectable tiles and nested fields.
- **paper-raised:** card paper, soft shadow, 10px radius. Forms, next lesson panel, metronome.

### Navigation
- **Sidebar (≥700px):** serif wordmark, 46px nav rows, inactive muted ink, active terracotta text on `primary/10`; pending homework count as a terracotta badge.
- **Bottom nav (<700px):** Plan, Lessons, Today, Library, More; the active item shows a 34×3px terracotta tab on the top edge, a bolder label and a heavier icon stroke. More opens a popover with Performances (unless switched off), Progress, Study setup, Weekly summary, Settings (48px rows). Pending homework shows as a terracotta dot on the Lessons icon, with the count in its accessible name. Today stays active while logging. The nav cannot be reached while hidden on scroll or keyboard. Each destination keeps its own pages and place while another is open; tapping the active one returns to its first page, and Back from there leads to Today.
- **Back to lesson:** while a lesson is open, a terracotta "Back to lesson" row sits above the bottom navigation on phones and under the sidebar navigation from 700px. Floating bars and the page's bottom padding clear it.

Changing filters keeps focus in place. Settings section links wrap on phones.

### Chips
- **Removable chip:** secondary pill button, at least 44px tall, label then a small X; the whole chip removes it. Used by the filter toolbar and the multi-select picker.

### Action hierarchy on phones
One filled terracotta button per screen region: Today's Log session, a form's save. Row-level actions repeated down a list (plan, move to today) are outline, with the shortest verb that stays clear; the full action name lives in the accessible label. Secondary tools (metronome, tuner) are 48px icon buttons beside the primary. A header Back button is dropped where the floating bar already has Cancel. Batch actions appear only once something is selected.

### Floating action bar
Save/cancel bar fixed above the bottom navigation, the system bar or the keyboard, 10px radius, raised shadow. App-wide pattern for forms.

### Sheets and dialogs
A sheet is for a short task over the page: filters, a choice, a few fields. It is Android's own bottom sheet on phones, with a handle and dragged down to close, and a dialog on larger screens. What has more fields (a piece, an event, a teacher, a routine) is a page with the floating action bar. Keep a fixed, wrapping footer and a scrolling body; honor keyboard and safe-area insets. A list that ends a sheet scrolls behind the system bar and keeps the room for it under its last row (`drawerEnd`). Whatever way it is closed, unsaved edits are asked about first. Failed saves retain edits and explain retry. Every overlay has 10px corners, a dark scrim and a 44px close button.

### Task rows
Two round buttons, play and tick, stay beside the title; everything else is behind the ⋮ or on the detail a tap on the row opens. Where the teacher has answered, a filled info square with the count stands before the ⋮. The task of a routine has a 3dp stripe in the margin, a shade of its subject's colour, unbroken between neighbours and named in the legend under the list. In the plan, series and routines keep their actions behind the same ⋮, with Resume in sight while they are suspended.

### Ratings
Stars and hearts under a question in words ("How did it sound?"), never with a word beside the value: the number is in the accessible label.

### Tabs
Underline tabs share the width on phones and wrap between words; when large text or a very narrow window leaves too little room, they continue on a second row, so none is hidden.

### Page transitions
The old page fades (90ms) as the new one fades in with a short slide, from the right going ahead and from the left going back, 200ms in all. The back gesture drags the same motion. With "Remove animations" pages just change.

### Suggestions of Maestro AI
What a model suggests looks like the rest of the notebook: no color, icon or animation of its own beyond the three stars that lead to it, the same wherever Maestro AI can be asked and used for nothing else. Each suggestion is a ruled row with what it is about, what a tap does and why, then its buttons. A change names every field with "Before" and "After", or "Added" and "Removed", in words and never by color alone. A line under the list says who wrote it and that it can be wrong. Only the wait has a look: the three stars of the button twinkling, a blade of light along a thin line around it, and the margins of the screen lit by the app's own inks (terracotta, amber, teal, plum), which fade in and out. Words never move, and with "Remove animations" the lights stand still.

### Text and room
No word is cut for want of room. A control beside words moves below them when they would not fit; short names in fixed columns (days, bottom bar) shrink; a long word that must be divided takes the hyphen of its language.

### Charts and print
Dates under a chart are as many as fit without touching, both ends included. Bars stand on zero; ratings run from 1 to 5. Charts have a readable date/value table behind a 44px disclosure; tables are drawn only when requested. Color encodes secondary information, with numeric counts and named day links in the table. Missing data stays distinct from zero.

Where material stands is drawn alike on Today, in the repertoire, at the events and in the analysis: a bar for the share of the target tempo, stars for quality, hearts for relaxation (`StandingRow`, made of `TempoBar` and `RatingMeters`: never drawn by hand). The bar takes the whole row up to the place of stars and hearts, kept also when they are absent, so all bars are as long. It always has a row of its own under the names. It is info slate blue when the tempo is past the target, whatever the quality (`Standing.beyond`); up to the target it is success sage only when every part is there and quality is exactly 5 (`Standing.complete`), otherwise terracotta, also when full. The value is written beside them or in their accessible name.

Weekly print reports use fixed columns, wrap long titles and preserve material identity. Plain black ink on white paper, 11pt body, repeated table headings, 14mm margins, and natural page flow serve A4 and Letter.

### Metronome (practice mode)
Close at the top left, title, clock pill (filled while paused) and ⋮; sections as a bar each over the name of the one in hand. Under the metronome card one row of bare icons (record, question, note, tuner, click options); Start sits beside Finish in the bottom bar, and in the card on short landscape. Repetitions and Outcome are the two halves of a capsule. Beats are written into the sound itself; the pendulum swings to the other side on each scheduled beat and hides under reduced motion, while the beat dots flash by opacity on every beat. Two columns from 900px wide and on short landscape screens (readout left, tempo controls right); the finish bar joins the page flow on short landscape. Readout in Manrope tabular at 4.5rem, 3rem on phones. On phones the step buttons keep a fixed 44px hit area, so the screen fits and nothing reflows at large OS text sizes or during the count-in.

The standalone page and practice mode set the click up in the same sheet, "Click options", behind one button. The page has room to write the current setup on it; practice mode shows the icon alone, in the row of actions.

### Empty states
Open band between two rules, optional serif quote, muted icon, serif title, 60ch hint, primary CTA plus ghost secondary.

## Landing page

`landing-page/index.html` is one self-contained page in the same world, but it persuades where the app operates, so it takes its colours from the icon: a deep sage cover (`#2c4f3c`, paper text), paper pages, an espresso back cover (`#3a2d22`). Gold (`#dcae5c`) is only the pendulum's weight and what it points at. The screens hang on the icon's arc: scrolling the track swings the phones and the pendulum together (scroll-driven CSS; without it, or with reduced motion, a plain snapping row). That it turns must be plain at a glance: two gold arrows, a line that says so, and one swing by itself when it is first seen. A store that is not open yet is a grey tile that says so, not a link.

Both languages are in the markup (`<span lang="en">`, `<span lang="it">`); CSS shows the one of `<html lang>`, English unless the address says `?lang=it`. A new text is written in both.

The order sells: what it is and where to get it, the screens, practice at the instrument, the days between lessons, everything else, then privacy beside the download again.

## Do's and Don'ts

### Do:
- **Do** use the tokens of `core/ui/Theme.kt` (`C.card`, `C.mutedForeground`, `R4.md`, `T.sm`), never literals that duplicate them.
- **Do** set tempo, counts and durations with `.num`.
- **Do** aim for 48px touch targets on phones and respect Android's "Remove animations".
- **Do** place form save/cancel in the page's pinned `bar`.

### Don't:
- **Don't** use success, warning or info hues for buttons or links.
- **Don't** box ordinary lists in cards; use rules.
- **Don't** set controls or numbers in the serif.
- **Don't** use pure white or pure black on screen (print excepted).
