# Virtuoso Practice Journal

Virtuoso ist ein lokales Übungstagebuch für Musikerinnen und Musiker. Es hilft, die tägliche Arbeit zu planen, festzuhalten, was in jeder Sitzung passiert ist, und Unterrichtsnotizen nahe am geübten Material zu halten.

Demo: https://giulioleuci.github.io/virtuoso-practice-journal/ (installierbare PWA; Daten bleiben im Browser)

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

## Was die App macht

- **Tagebuch und tägliche Aufgaben.** Plane Übungsaufgaben für einen bestimmten Tag, gruppiere sie nach Fach, ordne sie neu, verschiebe unerledigtes Arbeit und markiere Erledigtes. Aufgaben können freier Text sein oder mit Material aus der Bibliothek und bestimmten Abschnitten verknüpft werden.
- **Übungsmodus.** Führe eine Sitzung mit eingebautem Metronom aus und erfasse BPM, Notenwert, Bewertungen, Notizen und Ergebnisse pro Abschnitt. Sitzungen lassen sich auch ohne Aufgabe protokollieren.
- **Bibliothek.** Bewahre Stücke, Etüden, Technikarbeit, Übungen und Theoriematerial an einem Ort auf. Jeder Eintrag kann Abschnitte, Zieltempo, Tags, Techniken, Favoriten und Repertoire-Status haben.
- **Sammlungen und Repertoire.** Ordne Material in Sammlungen und markiere aufführbare Einträge als Teil deines Repertoires.
- **Unterricht.** Plane wiederkehrende Unterrichtsstunden, halte Notizen fest, nutze die Live-Unterrichtsansicht, bereite eine Zusammenfassung für die Lehrkraft vor und mache Aufgaben aus dem Unterricht zu Übungsaufgaben.
- **Werkzeuge.** Enthält ein Stimmgerät, eine eigene Metronom-Seite, Sitzungsverlauf, Auswertungen und eine druckbare Wochenübersicht.
- **Backup und Übertragbarkeit.** Exportiere und importiere JSON-Backups. Die App unterstützt außerdem CSV-Export und die im Projekt verwendeten lokalen Dateiabläufe.
- **Standardmäßig lokal.** Daten werden lokal in IndexedDB (Dexie) gespeichert. In diesem Repository gibt es keine Konten und keine serverseitige Datenbank.
- **PWA und Android.** Die Web-App kann als PWA installiert werden. Ein Android-Build wird über Capacitor unterstützt.

## Unterstützte Sprachen

Die Oberfläche ist auf Englisch, Italienisch, Spanisch und Deutsch verfügbar.

## Technischer Stack

- React 18, TypeScript, Vite
- Dexie (IndexedDB) für lokale Speicherung
- Tailwind CSS und shadcn/ui (Radix-UI-Bausteine)
- React Router
- Vitest und Testing Library
- Capacitor für Android-Pakete

## Lokale Entwicklung

Voraussetzungen: Node.js und npm.

```bash
# Abhängigkeiten installieren
npm install

# Entwicklungsserver starten
npm run dev

# Tests ausführen
npm run test

# Lint
npm run lint

# Abdeckung der Übersetzungsschlüssel prüfen
npm run i18n:check

# Produktions-Build
npm run build
```

Nützliche Projektbefehle:

```bash
# Vollständiger lokaler CI-Check
npm run ci

# Android-Projekt nach einem Web-Build synchronisieren
npm run cap:sync

# Android-Projekt öffnen
npm run cap:open
```

## Hinweise zum Projekt

- Der Produktions-Build ist für den GitHub-Pages-Basispfad der Demo konfiguriert.
- Übungsdaten bleiben auf dem Gerät, sofern du sie nicht exportierst.

## Lizenz

Copyright (C) 2026 Giulio Leuci

Dieses Projekt steht unter der GNU General Public License v3.0. Den vollständigen Text findest du in [LICENSE](LICENSE).
