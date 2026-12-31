# Giornate personalizzate di serie e routine

## Intento

Decidere giorno per giorno se una serie o una routine dà qualcosa, anche nei festivi, durante una sospensione o fuori dal suo schema.

## Obiettivi

- Nel calendarietto dell'editor di una serie si può aggiungere un giorno, oltre che escluderlo.
- Nel calendarietto di una routine un giorno scelto a mano vale anche durante una sospensione.

## Non obiettivi

- Nessuna gestione dei giorni dal calendario del Piano.
- Niente contenuto diverso per il singolo giorno (brani, sezioni, tempo, metodi): per quello si modifica l'attività.
- Niente giorni fuori dalla durata: per andare oltre si allunga la routine o si sposta la fine della serie.

## Approcci considerati

- A) Un foglio nel calendario del Piano con tutte le routine e serie del giorno. Un posto solo, più lavoro.
- B) **Scelto:** dentro i singoli editor. Molto più piccolo; si apre un editor alla volta.

## Comportamento

### Serie

| Tocco su | Risultato |
|---|---|
| giorno previsto | escluso |
| giorno escluso | rimesso |
| giorno non previsto (anche festivo o sospeso) | aggiunto, con un puntino |
| giorno aggiunto | tolto |

- Si toccano i giorni da oggi e dall'inizio in poi, fino alla data di fine se c'è (altrimenti un anno).
- Un giorno aggiunto è una delle volte di "Dopo N volte" (se ne accorcia la coda) e non sposta il passo di "ogni N giorni".
- L'attività del giorno aggiunto è come le altre della serie.
- Vale anche mentre si crea una serie (stesso calendarietto).
- Una serie conclusa non dà giorni oltre la conclusione.

### Routine

- Invariato: il tocco su un giorno apre le quantità per gruppo, a zero se il giorno non è previsto.
- Cambia: in un giorno sospeso oggi i pulsanti più e meno non fanno nulla. Il giorno scelto a mano deve vincere sulla sospensione, come già vince sui festivi.
- Una sospensione creata dopo non cancella i giorni scelti a mano: restano finché non li si toglie.

### Festivi e conteggi

Come oggi: un'attività in un festivo non fatta non è contata come saltata; un giorno sospeso senza attività non interrompe la serie di giorni di studio, uno con un'attività aggiunta conta come gli altri.

## Vincoli

- Campo nuovo e facoltativo `TaskRecurrence.included`: nessuna migrazione; `Backup.kt` lo controlla come `excluded`.
- `expandTaskRecurrence` aggiunge i giorni dopo i filtri. `changedTo` non deve contarli tra le volte trascorse.
- `countsOn`: l'eccezione prima della sospensione.
- Testi in tutte le lingue, manuale utente inglese e italiano, screenshot toccati.
- Test: serie (aggiunta, rimozione, festivo, "Dopo N volte") e routine (giorno in sospensione).

## Lasciato a chi costruisce

Testo del suggerimento sotto il calendarietto e nome del giorno aggiunto per TalkBack.
