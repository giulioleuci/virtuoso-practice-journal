# Virtuoso Practice Journal

> **Deprecato:** questo branch contiene la versione React Native di Virtuoso. È stata sostituita dall'app nativa in Kotlin nel branch [`main`](https://github.com/giulioleuci/virtuoso-practice-journal/tree/main), l'unica ancora sviluppata. Per trasferire il diario, esporta qui un backup (Impostazioni → Esporta backup dei dati) e importalo nell'app Kotlin. Questo codice è conservato come riferimento.

Virtuoso è un diario di studio locale per musicisti. Aiuta a pianificare il lavoro quotidiano, registrare ciò che è successo in ogni sessione e tenere gli appunti delle lezioni vicino al materiale che stai studiando.

## Leggi in altre lingue

- [English](README.md)
- [Español](README.es.md)
- [Deutsch](README.de.md)

## Schermate

Layout telefono con dati di esempio in inglese.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/today.png" alt="Diario di oggi" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/library.png" alt="Libreria" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/routine.png" alt="Editor routine" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/practice.png" alt="Modalità pratica" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/metronome.png" alt="Metronomo" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Diario di oggi</sub></td>
    <td align="center"><sub>Libreria</sub></td>
    <td align="center"><sub>Editor routine</sub></td>
    <td align="center"><sub>Modalità pratica</sub></td>
    <td align="center"><sub>Metronomo</sub></td>
  </tr>
</table>

Metodi di studio e unione dei sottotask.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/methods-hint.png" alt="Diario di oggi che propone come predefiniti i metodi dell'ultima volta" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/methods-practice.png" alt="Modalità pratica con metodi di studio e scelta con/senza" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/recent-sessions.png" alt="Ultime tre sessioni di una sezione" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-hint.png" alt="Proposta di studiare insieme le sezioni arrivate al target" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-done.png" alt="Sezioni studiate come un unico sottotask" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Metodi dell'ultima volta</sub></td>
    <td align="center"><sub>Metodi in pratica</sub></td>
    <td align="center"><sub>Ultime sessioni di una sezione</sub></td>
    <td align="center"><sub>Proposta di unione</sub></td>
    <td align="center"><sub>Sezioni unite</sub></td>
  </tr>
</table>

Libreria, domande al maestro, repertorio ed eventi.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/library-editor.png" alt="Editor di un elemento della libreria con le sue sezioni" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-questions.png" alt="Scheda delle domande al maestro per un brano" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-answers.png" alt="Risposte del maestro registrate per un brano" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/repertoire.png" alt="Elenco del repertorio" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/events.png" alt="Elenco degli eventi" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Editor libreria</sub></td>
    <td align="center"><sub>Domande al maestro</sub></td>
    <td align="center"><sub>Risposte del maestro</sub></td>
    <td align="center"><sub>Repertorio</sub></td>
    <td align="center"><sub>Eventi</sub></td>
  </tr>
</table>

## Cosa fa l'app

- **Diario e compiti quotidiani.** Pianifica compiti di studio per un giorno specifico, raggruppali per materia, riordinali, rimanda il lavoro non completato e segnalo come fatto. I compiti possono essere testo libero oppure collegati a materiale della libreria e a sezioni specifiche.
- **Modalità pratica.** Esegui una sessione con metronomo integrato, registra BPM, valore di nota, valutazioni, note e risultati per sezione. Le sessioni si possono registrare anche senza un compito.
- **Metodi di studio.** Seleziona gli aiuti che usi (mani separate, variazioni ritmiche, accentazioni…) mentre studi, pianificali in task, routine e ricorrenze e registra se ogni risultato è stato suonato con o senza. La prontezza conta solo i risultati senza metodi. I metodi aggiunti in corsa vengono proposti come predefiniti la volta dopo, e il chip dell'ultimo tempo apre le ultime tre sessioni di quella sezione.
- **Libreria.** Conserva in un unico posto brani, studi, lavoro tecnico, esercizi e materiale teorico. Ogni elemento può avere sezioni, tempo obiettivo, tag, tecniche, preferiti e stato di repertorio.
- **Collezioni e repertorio.** Organizza il materiale in collezioni e segna gli elementi eseguibili come parte del tuo repertorio.
- **Lezioni.** Programma lezioni ricorrenti, registra appunti, usa la vista lezione dal vivo, prepara il riepilogo per l'insegnante e trasforma gli assegnamenti in compiti di studio.
- **Strumenti.** Include accordatore, una pagina metronomo dedicata, cronologia delle sessioni, analisi e un riepilogo settimanale stampabile.
- **Backup e portabilità.** Esporta e importa backup JSON. L'app supporta anche esportazione CSV e i flussi di file locali usati dal progetto.
- **Locale per impostazione predefinita.** I dati sono salvati sul dispositivo (Dexie, conservati in SQLite). In questo repository non ci sono account né database lato server.
- **Android.** Un'app React Native creata con Expo, per telefoni e tablet.

## Lingue supportate

L'interfaccia è disponibile in inglese, italiano, spagnolo e tedesco.

## Stack tecnico

- React Native (Expo) e TypeScript, con i componenti nativi di React Native e `StyleSheet`
- Dexie per i dati e le query dal vivo, salvati in SQLite (`expo-sqlite`)
- React Router
- Vitest e Testing Library
- Material Symbols di Google per le icone

## Sviluppo locale

Requisiti: Node.js, npm, JDK 21 e Android SDK, con un emulatore o un telefono collegato.

```bash
# Installa le dipendenze
npm install

# Compila, installa e avvia l'app con ricarica automatica
npm run android

# Esegui i test
npm run test

# Lint
npm run lint

# Controlla la copertura delle chiavi di traduzione
npm run i18n:check

# APK di release (android/app/build/outputs/apk/release)
npm run apk
```

Comandi utili del progetto:

```bash
# Controllo CI locale completo
npm run ci
```

## Release e aggiornamenti Android

- La versione è in `package.json`. Per rilasciare: `npm version minor`, poi `git push --follow-tags`. Il tag `v*` fa compilare a GitHub Actions l'APK Android e lo pubblica come GitHub Release (`virtuoso.apk`).
- L'app Android controlla l'ultima release all'avvio e mostra un avviso "aggiornamento disponibile" con il link per scaricarla. L'installazione è manuale.
- **Limitazione sulla firma:** gli APK di release sono firmati con la chiave debug, così si installano sopra una build debug già presente senza disinstallare (disinstallare cancella i dati locali). Il repo richiede il secret `DEBUG_KEYSTORE_B64` con lo stesso `~/.android/debug.keystore`. La chiave debug ha una password nota a tutti ed è condivisa da tutte le build debug della macchina: va bene per uso personale, non per una distribuzione più ampia o per il Play Store. Esporta un backup prima di passare a una chiave dedicata, che richiede una reinstallazione.

**Pubblicare una nuova versione** (il resto è automatico):

1. Fai commit e push del lavoro su `react-native`.
2. `npm version patch` (o `minor` / `major`): aggiorna `package.json`, crea il commit e il tag.
3. `git push --follow-tags`: GitHub Actions compila l'APK e pubblica la release.
4. I telefoni con l'app installata mostrano «aggiornamento disponibile» al prossimo avvio; tocca l'avviso e installa l'APK sopra l'app esistente.

## Note sul progetto

- I dati di studio restano sul dispositivo, a meno che non li esporti.

## Licenza

Copyright (C) 2026 Giulio Leuci

Questo progetto è distribuito con licenza GNU General Public License v3.0. Vedi [LICENSE](LICENSE) per il testo completo.
