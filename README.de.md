# Virtuoso Practice Journal

> **Veraltet:** Dieser Branch enthält die React-Native-Version von Virtuoso. Sie wurde von der nativen Kotlin-App in [`main`](https://github.com/giulioleuci/virtuoso-practice-journal/tree/main) abgelöst; nur diese wird noch entwickelt. Zum Umziehen hier ein Backup exportieren (Einstellungen → Datensicherung exportieren) und in der Kotlin-App importieren. Dieser Code bleibt als Referenz erhalten.

Virtuoso ist ein lokales Übungstagebuch für Musikerinnen und Musiker. Es hilft, die tägliche Arbeit zu planen, festzuhalten, was in jeder Sitzung passiert ist, und Unterrichtsnotizen nahe am geübten Material zu halten.

## In anderen Sprachen lesen

- [English](README.md)
- [Italiano](README.it.md)
- [Español](README.es.md)

## Screenshots

Smartphone-Layout mit englischen Beispieldaten.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/today.png" alt="Tagebuch „Heute“" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/library.png" alt="Bibliothek" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/routine.png" alt="Routine-Editor" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/practice.png" alt="Übungsmodus" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/metronome.png" alt="Metronom" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Tagebuch „Heute“</sub></td>
    <td align="center"><sub>Bibliothek</sub></td>
    <td align="center"><sub>Routine-Editor</sub></td>
    <td align="center"><sub>Übungsmodus</sub></td>
    <td align="center"><sub>Metronom</sub></td>
  </tr>
</table>

Übungsmethoden und Zusammenlegen von Teilaufgaben.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/methods-hint.png" alt="Tagebuch „Heute“ mit den Methoden vom letzten Mal als Standard-Vorschlag" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/methods-practice.png" alt="Übungsmodus mit Übungsmethoden und Auswahl mit/ohne" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/recent-sessions.png" alt="Die letzten drei Sitzungen eines Abschnitts" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-hint.png" alt="Vorschlag, Abschnitte mit erreichtem Ziel gemeinsam zu üben" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-done.png" alt="Als eine Teilaufgabe geübte Abschnitte" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Methoden vom letzten Mal</sub></td>
    <td align="center"><sub>Methoden im Üben</sub></td>
    <td align="center"><sub>Letzte Sitzungen eines Abschnitts</sub></td>
    <td align="center"><sub>Vorschlag zum Zusammenlegen</sub></td>
    <td align="center"><sub>Zusammengelegte Abschnitte</sub></td>
  </tr>
</table>

Bibliothek, Fragen an die Lehrkraft, Repertoire und Auftritte.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/library-editor.png" alt="Editor eines Bibliothekseintrags mit seinen Abschnitten" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-questions.png" alt="Fragen an die Lehrkraft zu einem Stück" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-answers.png" alt="Aufgezeichnete Antworten der Lehrkraft zu einem Stück" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/repertoire.png" alt="Repertoire-Liste" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/events.png" alt="Liste der Auftritte" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Bibliothekseditor</sub></td>
    <td align="center"><sub>Fragen an die Lehrkraft</sub></td>
    <td align="center"><sub>Antworten der Lehrkraft</sub></td>
    <td align="center"><sub>Repertoire</sub></td>
    <td align="center"><sub>Auftritte</sub></td>
  </tr>
</table>

## Was die App macht

- **Tagebuch und tägliche Aufgaben.** Plane Übungsaufgaben für einen bestimmten Tag, gruppiere sie nach Fach, ordne sie neu, verschiebe unerledigtes Arbeit und markiere Erledigtes. Aufgaben können freier Text sein oder mit Material aus der Bibliothek und bestimmten Abschnitten verknüpft werden.
- **Übungsmodus.** Führe eine Sitzung mit eingebautem Metronom aus und erfasse BPM, Notenwert, Bewertungen, Notizen und Ergebnisse pro Abschnitt. Sitzungen lassen sich auch ohne Aufgabe protokollieren.
- **Übungsmethoden.** Wähle beim Üben die Hilfen, die du nutzt (getrennte Hände, rhythmische Varianten, Akzente …), plane sie in Aufgaben, Routinen und Wiederholungen und halte fest, ob jedes Ergebnis mit oder ohne sie gespielt wurde. Die Bereitschaft zählt nur Ergebnisse ohne Methoden. Unterwegs hinzugefügte Methoden werden beim nächsten Mal als Standard vorgeschlagen, und der Chip des letzten Tempos öffnet die letzten drei Sitzungen dieses Abschnitts.
- **Bibliothek.** Bewahre Stücke, Etüden, Technikarbeit, Übungen und Theoriematerial an einem Ort auf. Jeder Eintrag kann Abschnitte, Zieltempo, Tags, Techniken, Favoriten und Repertoire-Status haben.
- **Sammlungen und Repertoire.** Ordne Material in Sammlungen und markiere aufführbare Einträge als Teil deines Repertoires.
- **Unterricht.** Plane wiederkehrende Unterrichtsstunden, halte Notizen fest, nutze die Live-Unterrichtsansicht, bereite eine Zusammenfassung für die Lehrkraft vor und mache Aufgaben aus dem Unterricht zu Übungsaufgaben.
- **Werkzeuge.** Enthält ein Stimmgerät, eine eigene Metronom-Seite, Sitzungsverlauf, Auswertungen und eine druckbare Wochenübersicht.
- **Backup und Übertragbarkeit.** Exportiere und importiere JSON-Backups. Die App unterstützt außerdem CSV-Export und die im Projekt verwendeten lokalen Dateiabläufe.
- **Standardmäßig lokal.** Daten werden auf dem Gerät gespeichert (Dexie, dauerhaft in SQLite). In diesem Repository gibt es keine Konten und keine serverseitige Datenbank.
- **Android.** Eine mit Expo gebaute React-Native-App für Telefone und Tablets.

## Unterstützte Sprachen

Die Oberfläche ist auf Englisch, Italienisch, Spanisch und Deutsch verfügbar.

## Technischer Stack

- React Native (Expo) und TypeScript, mit den eigenen Komponenten von React Native und `StyleSheet`
- Dexie für Daten und Live-Abfragen, gespeichert in SQLite (`expo-sqlite`)
- React Router
- Vitest und Testing Library
- Material Symbols von Google für die Icons

## Lokale Entwicklung

Voraussetzungen: Node.js, npm, JDK 21 und das Android SDK, mit einem Emulator oder angeschlossenen Telefon.

```bash
# Abhängigkeiten installieren
npm install

# App bauen, installieren und mit Live-Reload starten
npm run android

# Tests ausführen
npm run test

# Lint
npm run lint

# Abdeckung der Übersetzungsschlüssel prüfen
npm run i18n:check

# Release-APK (android/app/build/outputs/apk/release)
npm run apk
```

Nützliche Projektbefehle:

```bash
# Vollständiger lokaler CI-Check
npm run ci
```

## Releases und Android-Updates

- Die Version steht in `package.json`. Zum Veröffentlichen: `npm version minor`, dann `git push --follow-tags`. Das Tag `v*` lässt GitHub Actions die Android-APK bauen und als GitHub Release (`virtuoso.apk`) veröffentlichen.
- Die Android-App prüft beim Start das neueste Release und zeigt einen Hinweis „Update verfügbar“ mit Download-Link. Die Installation erfolgt manuell.
- **Einschränkung bei der Signatur:** Release-APKs sind mit dem Debug-Schlüssel signiert, damit sie sich ohne Deinstallation über eine vorhandene Debug-Build installieren lassen (Deinstallieren löscht die lokalen Daten). Das Repo braucht das Secret `DEBUG_KEYSTORE_B64` mit demselben `~/.android/debug.keystore`. Der Debug-Schlüssel hat ein allgemein bekanntes Passwort und wird von allen Debug-Builds des Rechners geteilt: für den persönlichen Gebrauch in Ordnung, nicht für breitere Verteilung oder den Play Store. Vor dem Wechsel zu einem eigenen Schlüssel ein Backup exportieren; dafür ist einmal Neuinstallieren nötig.

**Neue Version veröffentlichen** (alles andere läuft automatisch):

1. Arbeit committen und nach `react-native` pushen.
2. `npm version patch` (oder `minor` / `major`): erhöht `package.json`, erstellt Commit und Tag.
3. `git push --follow-tags`: GitHub Actions baut die APK und veröffentlicht das Release.
4. Telefone mit installierter App zeigen beim nächsten Start „Update verfügbar“; Hinweis antippen und die APK über die vorhandene App installieren.

## Hinweise zum Projekt

- Übungsdaten bleiben auf dem Gerät, sofern du sie nicht exportierst.

## Lizenz

Copyright (C) 2026 Giulio Leuci

Dieses Projekt steht unter der GNU General Public License v3.0. Den vollständigen Text findest du in [LICENSE](LICENSE).
