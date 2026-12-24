# Virtuoso App Evolution Plan (Post-Kotlin Conversion)

This document defines the strategic goals, intentions, and constraints for evolving **Virtuoso** (`com.virtuoso.practicejournal`) once the full conversion to native Kotlin and Jetpack Compose is complete.

It intentionally specifies **what** must be achieved and **why**, leaving specific technical and implementation choices to the engineer or agent executing each track.

---

## 1. New App Icon (`proposta_7_taccuino_croma_bpm`)

### Intention & Goal
Unify the visual identity of Virtuoso around the new circular notebook, eighth-note, and BPM progression design (`PROPOSTE_NUOVA_ICONA/proposta_7_taccuino_croma_bpm.svg` and `PROPOSTE_NUOVA_ICONA/proposta_7_taccuino_croma_bpm.png`).

### Requirements & Constraints
- **Full Android icon coverage**: Replace all launcher icon assets—both modern adaptive icons and legacy density bitmaps—as well as any in-app logo/branding surfaces.
- **Mask safety & legibility**: Ensure the adaptive foreground/background composition respects safe-zone margins so OEM launcher masks (circle, squircle, rounded square) never clip the notebook spine, eighth note, or BPM arc.
- **Visual clarity**: Verify crisp legibility at small launcher sizes (e.g., `48dp`) and balanced contrast against both light and dark system wallpapers.
- **Cross-channel consistency**: Reuse the same icon asset for store listings (Google Play, F-Droid) and the project website.

---

## 2. Semi-Modular Architecture

### Intention & Goal
Improve maintainability, testability, separation of concerns, and future extensibility of the native Kotlin codebase while keeping the build setup lightweight and avoiding unnecessary multi-module or framework overhead unless clearly justified.

### Requirements & Constraints
- **Feature-oriented organization**: Transition from flat technical layering toward clear domain/feature boundaries paired with a shared core layer. Features should interact through explicit public domain contracts rather than accessing another feature's internal data structures or persistence tables directly.
- **Eliminate global mutable state**: Remove package-level mutable globals/singletons in favor of explicit, scoped dependency wiring so screens, state holders, and repositories can be instantiated and tested in isolation.
- **Decouple UI from data access**: Separate reactive database reads and state computation from Compose UI rendering. Presentation components should focus on rendering state and emitting user intents/actions, keeping business and query logic independently testable.
- **Targeted extensibility**:
  - **Optional feature toggling**: Make it possible to enable or disable optional functional areas (such as recitals/performances) cleanly through configuration without losing existing persisted user data or requiring destructive database migrations.
  - **Declarative subject/instrument customization**: Replace scattered conditional logic per subject type with a centralized, declarative way to define subject-specific onboarding presets, extra fields, and active UI sections.
  - **Open internationalization**: Remove closed language enumerations and hardcoded per-language branches so new languages can be added smoothly, with graceful fallback to a default language when secondary localized assets (such as quotes) are incomplete.
- **Incremental adoptability**: Structure the refactoring so each improvement can be landed independently while keeping the app buildable and functional at every step.

---

## 3. Sustainability, Donations & Project Website

### Intention & Goal
Establish a voluntary sustainability model for Virtuoso that preserves its **100% free and open-source (`GPL-3.0-only`)** nature—with **no paywalls, no ads, no in-app purchases, and no proprietary payment SDKs**—while remaining fully compliant with Google Play and F-Droid policies.

### Requirements & Constraints
- **Dual donation channels**:
  - **GitHub Sponsors**: Target developers, GitHub users, and F-Droid users (leveraging 0% platform/gateway fees on personal accounts).
  - **Ko-fi**: Target non-technical musicians, teachers, students, and Play Store users who want a fast, account-free one-time contribution (configured with 0% optional platform fee on one-time donations, and without memberships or shop perks tied to the app).
- **GitHub Pages website as intermediary**:
  - Route all in-app support links through an official static project website hosted on GitHub Pages rather than embedding direct payment-gateway URLs inside the APK.
  - **Objectives of the website**:
    1. Minimize automated store-review friction around external payment links or billing-bypass heuristics.
    2. Allow updating donation channels, URLs, and messaging without releasing a new APK.
    3. Serve as a unified public hub hosting app presentation, screenshots, download links (Google Play, F-Droid, GitHub Releases), donation options, and the mandatory **Privacy Policy** (stating clearly that all practice data, audio processing, and backups stay strictly on-device with no servers or tracking).
- **Repository & ecosystem metadata**: Expose funding links via standard repository metadata so platforms like GitHub and F-Droid surface them automatically.
- **Store-compliant in-app integration**:
  - **Zero digital rewards**: Donations must never unlock in-app features, themes, or supporter badges.
  - **Discreet placement**: Place a single, low-key informational entry in Settings—no startup popups, nags, or intrusive banners.
  - **External browser handoff**: Open the project website in the user's external system browser rather than an in-app web view.
  - **Single unified binary**: Keep the APK identical across Google Play, F-Droid, and GitHub Releases.
