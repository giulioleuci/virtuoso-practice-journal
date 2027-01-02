# Manuale utente di Virtuoso

Questo manuale descrive Virtuoso 0.11.7 per telefoni e tablet Android. [Read it in English](../en/README.md). Se è la prima volta, parti dalla [guida rapida](quick/README.md).

Virtuoso è un diario di studio per musicisti. Gli dici che cosa stai studiando, ti mostra che cosa fare oggi e tiene traccia di com'è andata ogni sessione. Tutto resta sul tuo dispositivo: non servono account e non c'è un server.

## Indice

- [Installazione e primo avvio](#installazione-e-primo-avvio)
- [Orientarsi nell'app](#orientarsi-nellapp)
- [Materie di studio](#materie-di-studio)
- [Libreria](#libreria)
- [Oggi](#oggi)
- [Pianificare attività singole e ricorrenti](#pianificare-attività-singole-e-ricorrenti)
- [Routine](#routine)
- [Modalità pratica](#modalità-pratica)
- [Registrare una sessione](#registrare-una-sessione)
- [Progressione del tempo](#progressione-del-tempo)
- [Lezioni e domande per il maestro](#lezioni-e-domande-per-il-maestro)
- [Esibizioni e repertorio](#esibizioni-e-repertorio)
- [Progressi, storico e riepilogo](#progressi-storico-e-riepilogo)
- [Metronomo](#metronomo)
- [Accordatore ed editor di ritmi](#accordatore-ed-editor-di-ritmi)
- [Widget e notifiche](#widget-e-notifiche)
- [Maestro AI](#maestro-ai)
- [Impostazioni, backup e aggiornamenti](#impostazioni-backup-e-aggiornamenti)
- [Domande frequenti](#domande-frequenti)

## Installazione e primo avvio

Serve Android 8.0 o successivo. Scarica `virtuoso.apk` dal [sito](https://giulioleuci.github.io/virtuoso-practice-journal/?lang=it) o dall'[ultima release](https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest), aprilo e conferma l'installazione.

Al primo avvio l'app ti chiede alcune cose:

1. La lingua e il tema, chiaro o scuro.
2. Il nome. Puoi toccare **Salta il nome**. Se hai già un diario, tocca qui **Importa backup**: arriva tutto insieme e le domande successive vengono saltate.
3. Le parti dell'app che ti servono. Esibizioni e lezioni si possono disattivare, e riattivare in seguito dalle Impostazioni. [Maestro AI](#maestro-ai) all'inizio è disattivato.
4. In quali festività non studi. Ciò che non studi in quei giorni non conta come [saltato](#attività-saltate). All'inizio sono attive tutte e otto.
5. Che cosa studi. Scegli almeno uno strumento o una materia teorica, oppure scrivine una tua, poi tocca **Inizia**.

Se non hai mai usato l'app, conviene procedere così: aggiungi due o tre brani alla [libreria](#libreria), pianifica un'[attività](#pianificare-attività-singole-e-ricorrenti) per oggi, studiala e registrala. Crea una [routine](#routine) quando hai abbastanza materiale da alternare.

## Orientarsi nell'app

La barra in basso ha cinque voci. Su tablet le stesse voci sono in una colonna a sinistra.

| Voce | Che cosa contiene |
|---|---|
| **Piano** | Attività, in elenco o nel calendario, serie e routine |
| **Lezioni** | Insegnanti, orario, compiti |
| **Oggi** | Che cosa studiare oggi. L'app si apre qui |
| **Libreria** | Brani, studi, tecnica, esercizi e teoria |
| **Altro** | Esibizioni, Progressi, Materie di studio, Riepilogo, Impostazioni |

Nel manuale tornano spesso queste parole:

- Una *materia* è ciò che studi, per esempio Pianoforte o Armonia.
- Un *materiale* è un elemento della libreria, come una sonata o una scala. Si può dividere in *sezioni*.
- Un'*attività* è qualcosa da studiare in un certo giorno. Il *compito* è invece ciò che assegna il maestro a lezione.
- Una *sessione* è la registrazione dello studio svolto.
- Una *routine* scrive le attività al posto tuo, giorno dopo giorno, con i materiali che scegli.

## Materie di studio

Apri **Altro**, poi **Materie di studio**. Aggiungi uno strumento o una materia teorica, oppure toccane una per modificarla. Ogni materia ha tre elenchi, da riempire quando ti servono:

- Gli **Aspetti di lavoro** sono ciò su cui ti concentri, come mano destra, analisi o ascolto.
- Le **Tecniche** sono i punti tecnici che vuoi seguire, come il legato o lo studio lento.
- I **Metodi di studio** sono gli aiuti con cui studi, come mani separate o ritmo puntato. Contano quando registri un risultato: vedi [metodi di studio](#metodi-di-studio).

In **Aspetto** scegli il colore che distingue la materia in tutte le schermate.

## Libreria

Tocca **Aggiungi**. Scegli il tipo di materiale e la materia, e dai un titolo. Il resto è facoltativo.

| Tipo | Per che cosa usarlo | Può entrare in repertorio |
|---|---|---|
| **Brani** | Opere da eseguire | Sì |
| **Studi** | Studi da concerto o didattici | Sì |
| **Tecnica** | Scale, arpeggi, cadenze | No |
| **Esercizi** | Raccolte di esercizi, lettura a prima vista, ritmo | No |
| **Teoria** | Armonia, storia e simili, senza un tempo | No |

Quando hai già in mente un **Tempo obiettivo**, indicalo: un numero e la figura a cui si riferisce. L'app lo usa per mostrarti quanto ci sei vicino, per scegliere i materiali nelle routine adattive e per calcolare le progressioni del tempo.

### Sezioni

<img src="../../../landing-page/shots/it/library-editor.webp" alt="L'editor di un brano con una sezione aperta" width="260">

Se dividi un brano in sezioni, puoi pianificare, studiare e valutare ogni passaggio per conto suo. Nell'editor scrivi un nome sotto **Sezioni** e tocca **+**. Apri una sezione per indicare:

- la prima e l'ultima battuta;
- il tempo obiettivo, ereditato dal materiale o specifico della sezione;
- se è da studiare a memoria, quando differisce dal brano;
- note, aspetti di lavoro e tecniche.

Con le frecce metti le sezioni nell'ordine in cui compaiono nello spartito.

L'icona dell'orologio accanto a una sezione ne apre lo storico, con le registrazioni che ne hai fatto, dalla più recente, ciascuna con la data e il tempo raggiunto in quella sessione. Per un materiale senza sezioni lo stesso elenco è in **Sessioni**.

### Scale, arpeggi e cadenze

Per la **Tecnica** e gli **Esercizi** l'editor ha una riga in più, **Scala, arpeggio o cadenza**. Aprila e scegli che cosa stai aggiungendo, poi il tipo e la tonalità sul circolo delle quinte. Il titolo si scrive da solo. Le tonalità che hanno due nomi li mostrano entrambi, per esempio Fa♯ e Sol♭, con le rispettive alterazioni.

Un materiale nuovo può nascere in tutte le tonalità in una volta: accanto a **Tonalità** scegli **Tutte**. Puoi selezionare più di un tipo. Ogni tipo diventa un materiale con dodici sezioni, una per tonalità, in ordine di quinte o cromatico, e il tempo obiettivo vale per tutte. Le sezioni sono normali: puoi toglierle, rinominarle o spostarle.

Per non studiarle sempre tutte, metti il materiale in una [routine](#routine) e lascia che sia lei a sorteggiare o a far ruotare le sezioni.

### Condividere una registrazione

Il pulsante **Condividi** accanto a una registrazione salvata la passa a un'altra app: puoi mandarla al maestro o metterla in un cloud. Lo trovi nella pagina della sessione, in quella del materiale e nello storico di una sezione. Le registrazioni restano solo su questo dispositivo, e se lo cambi vanno perse.

### Usare un materiale

Tocca un titolo nella libreria per aprire la sua pagina, con panoramica, sezioni, sessioni, grafici e domande per il maestro. **Studia ora** [parte subito](#studiare-subito), **Pianifica** crea un'attività per il giorno che scegli. Nell'elenco, **Studia** fa la stessa cosa di **Studia ora**. La stella segna il materiale come preferito, e il menu con i tre puntini contiene **Pianifica**, **Modifica**, **Analisi**, **Aggiungi al repertorio** ed **Elimina**. Se Maestro AI è attivo, **Chiedi** accanto al titolo apre una [domanda](#fare-una-domanda) che comincia già con il nome del materiale.

Ogni riga della libreria mostra anche come va il materiale, come in Oggi: la barra verso il tempo obiettivo, le stelle e i cuori. I dati vengono dalle sessioni delle ultime otto settimane, quindi un materiale che non tocchi da allora non ne ha. Sul telefono le etichette e le tecniche lasciano la riga per fare spazio. La ricerca le trova comunque e la pagina del materiale le elenca.

### Studiare subito

**Studia** nella libreria e **Studia ora** nella pagina di un materiale, di una sezione o di un brano che prepari per un'esibizione aprono la modalità pratica senza pianificare nulla prima. Il triangolo accanto a una sezione fa lo stesso per quella sezione.

Se il materiale ha delle sezioni, l'app chiede **Che cosa studi?** Scegli **Brano intero** o **Alcune sezioni**. Trovi già spuntate le sezioni dell'ultima sessione, oppure tutte se non hai mai studiato quel materiale.

Lo studio diventa un'attività di oggi, quindi compare in Oggi e nello storico come le altre. Se chiudi la modalità pratica senza aver inserito nulla e con meno di un minuto sul cronometro, quell'attività sparisce. Se hai scritto, valutato, contato o registrato qualcosa, o hai fatto una domanda al maestro, resta.

Quando oggi c'è già un'attività su quel materiale, l'app usa quella:

- Con le stesse sezioni apre l'attività, e una sessione già iniziata riprende da dove era.
- Con altre sezioni chiede **Modificare l'attività di oggi?** **Sì, modificala** dà all'attività di oggi le sezioni che hai scelto e non tocca il resto della serie o della routine. Una sezione che oggi hai già registrato o valutato ci rimane. **No, creane un'altra** lascia l'attività com'è e ne crea una seconda.
- Da una singola sezione, apre qualunque attività di oggi che la contiene.

Quando chiudi la modalità pratica torni alla pagina da cui eri partito. Dopo aver registrato la sessione, l'app mostra Oggi con la prossima attività.

### Manuali e raccolte

Un manuale o una raccolta è un elenco ordinato di materiali: un libro di studi, un programma d'esame, le scale del trimestre. Per ogni voce puoi indicare anche il numero stampato e le pagine. Lo stesso materiale può stare in più elenchi e conserva un solo storico. Apri **Manuali e raccolte** in cima alla libreria, crea un elenco e aggiungi i materiali dalla parte bassa della sua pagina.

Se un materiale non è ancora in libreria, scrivi il titolo nella ricerca e tocca **Crea “…” in questa raccolta**. Oltre a titolo, autore e tipo puoi dare il numero e la pagina. **Aggiungi e continua** salva e prepara la voce seguente, con lo stesso autore, lo stesso tipo e il numero successivo: così copi l'indice di un libro senza altri passaggi. Se il titolo c'è già in libreria, l'app te lo dice e puoi usare quello.

**Pianifica la raccolta** pianifica un'attività sull'elenco intero.

## Oggi

<img src="../../../landing-page/shots/it/today.webp" alt="Oggi, con la data, gli strumenti e le prime attività" width="260">

La schermata Oggi mostra le attività del giorno scelto, divise per materia, e ciò che richiede attenzione.

La riga in alto contiene la data e i pulsanti. **+** registra una sessione, e accanto ci sono il metronomo e l'accordatore. Le frecce vanno al giorno prima e al giorno dopo. Tocca la data per aprire la settimana: un punto segna i giorni con attività, e scorrendo col dito passi alla settimana prima o dopo. Quando il giorno non è oggi la data si colora, e torni a oggi con le frecce o dalla settimana. Su un telefono molto stretto i pulsanti stanno su una seconda riga.

Le attività di una routine hanno nel margine una linea colorata, continua tra quelle vicine. Ogni routine ha una sfumatura del colore della sua materia, e sotto l'elenco una legenda dice quale è quale. Quando il maestro ha risposto su quel materiale, accanto ai tre puntini c'è un quadrato azzurro con il numero delle risposte: toccalo per leggerle. Un'attività fatta diventa tutta grigia, compresi il segno di spunta e la linea.

Su ogni attività puoi usare:

- Il triangolo, che avvia la [modalità pratica](#modalità-pratica).
- Il cerchio, che segna l'attività come fatta con un tocco. Per cinque secondi compare una barra con **Disfai**, **Registra i risultati** e **Domanda per il maestro**; con TalkBack resta finché non la chiudi. Se non aggiungi una valutazione, l'app non ne registra nessuna.
- Il titolo, che apre il dettaglio: le sezioni da studiare con l'ultimo tempo raggiunto e l'obiettivo, i metodi, le note e l'ultima sessione sullo stesso materiale. Da lì puoi iniziare a studiare.
- Il menu con i tre puntini, per tutto il resto.

Il menu cambia con l'attività:

| Voce | Che cosa fa |
|---|---|
| **Dettaglio** | Apre il dettaglio, come il titolo |
| **Registra i risultati** | Apre la [pagina di registrazione](#registrare-una-sessione), per lo studio che hai già svolto |
| **Apri sessione** | Mostra l'ultima sessione registrata sull'attività |
| **Registra un'altra sessione** | Aggiunge una sessione a un'attività già fatta |
| **Modifica** | Cambia l'attività. Non c'è su un'attività già fatta |
| **Sposta a domani** | La sposta al giorno dopo oggi, qualunque giorno tu stia guardando. **Disfai** la rimette dov'era |
| **Ripristina** | Riporta un'attività che avevi ignorato. Compare solo per quelle |
| **Finito: non pianificare più** | Ferma un'attività che si ripete, qualunque fine fosse prevista: vedi [finire un'attività per sempre](#finire-unattività-per-sempre) |
| **Apri il brano** | Apre la pagina del materiale |
| **Risposte del maestro** | Mostra ciò che il maestro ha risposto su quel materiale |
| **Elimina sessione** | Elimina l'ultima sessione con le sue registrazioni, dopo averti detto che cosa va perso. Se le sessioni rimaste non coprono l'attività, questa torna da fare |
| **Elimina attività** | Elimina l'attività. Per una serie chiede se eliminare solo questa o tutta la serie |

La barra sotto il titolo indica quanta parte del tempo obiettivo hai raggiunto. Le stelle sono la qualità media, i cuori la rilassatezza media. Un'attività che riunisce più materiali mostra la loro media, e quello che vi registri conta per ciascuno, qui e in libreria.

Se continui a saltare un'attività di una serie o di una routine, un avviso ti dice quante volte di fila è successo. Vedi [attività saltate](#attività-saltate).

Sotto la riga in alto, una barra mostra quante attività del giorno sono fatte. Il menu con i tre puntini, lì accanto, contiene **Seleziona**, che agisce su più attività insieme (le completa, le sposta a domani o le elimina), e l'ordine dell'elenco. Se le attività sono di più materie compare anche un pulsante per filtrarle. L'ordine normale, **Per momento, poi routine**, segue **Quando nella sessione**: preparazione alla sessione, riscaldamento, tecnica, prima degli altri, normale, alla fine. Nello stesso momento, le attività di una routine tengono l'ordine del suo editor: un gruppo dopo l'altro e, in ogni gruppo, un materiale dopo l'altro. Quante volte le hai saltate non conta. Se vuoi prima quelle trascurate, ordina **Per momento, poi più saltate**: un giorno saltato per intero vale 1 e uno saltato in parte vale mezzo; a parità, viene prima l'attività con più giorni saltati per intero. Il conto arriva a 60 giorni indietro, come gli avvisi delle attività saltate.

Sotto le attività, **Non completate** elenca ciò che è rimasto indietro negli ultimi due giorni. Tocca un titolo per leggerne il dettaglio, poi sposta l'attività a oggi o ignorala. Quelle ignorate si ripristinano dall'elenco che segue.

**Continuità**, in fondo alla pagina, conta i giorni di studio di fila e mostra il tuo record. Un solo giorno saltato non interrompe il conteggio, anche se non viene contato; due giorni saltati di fila sì. I [giorni liberi](#giorni-liberi) non sono mai giorni saltati, e nemmeno i giorni di [pausa](#sospendere-una-routine-o-una-serie) senza attività. Se vuoi che ogni giorno saltato lo interrompa, disattiva **Giorno di grazia per la continuità** nelle Impostazioni, in **Avanzate**.

### Attività saltate

L'avviso compare sulle attività di oggi che appartengono a una serie ricorrente o a una routine. Guarda i giorni precedenti in cui era prevista la stessa attività. Le attività singole non lo mostrano mai.

Ogni giorno precedente dell'attività rientra in uno di questi tre casi:

- Fatta: l'hai segnata come fatta, oppure le tue sessioni coprono tutte le sue sezioni. Per un'attività senza sezioni basta una sessione. In una serie che [si ferma quando tutto è stato studiato](#finire-unattività-per-sempre) basta una sezione.
- Saltata in parte: hai studiato alcune sezioni e ne hai lasciate fuori altre.
- Saltata per intero: non ne hai studiato nulla. Ignorarla in **Non completate** non cambia le cose.

Per sezione qui si intende ogni nome che vedi in alto in modalità pratica: una sezione, più sezioni unite, oppure un brano senza sezioni. Quando un **Gruppo** mette un brano senza sezioni accanto alle sezioni di altri brani, l'attività è fatta solo se hai studiato anche quel brano.

In una serie, la stessa attività è quella con lo stesso titolo. In una routine dipende dal gruppo: con **Brano** è lo stesso brano, con **Sezione** la stessa sezione, con **Gruppo** è l'attività di quel gruppo, qualunque cosa sia stata scelta. Un gruppo conserva il conteggio se lo rinomini o se lo unisci ad altri con **Unisci in**. Dopo un'unione, le attività che i gruppi avevano nello stesso giorno contano come una sola: se ne hai fatta una e non l'altra, quel giorno è saltato in parte.

Per il conteggio l'app parte da ieri, va indietro e somma i giorni saltati, per intero o in parte, finché ne trova uno in cui l'attività è stata fatta. I giorni in cui l'attività non era prevista non contano. I salti di oltre 60 giorni fa non vengono contati.

Il simbolo dice come è stata saltata l'attività:

| Simbolo | Significato |
|---|---|
| Cerchio barrato | Saltata sempre per intero |
| Cerchio pieno a metà | Saltata sempre in parte |
| Cerchio pieno per tre quarti | In alcuni giorni per intero, in altri in parte |

I puntini dicono quante volte di fila: uno dal primo salto, due dal terzo, tre dal quinto. Quanta parte dell'attività hai lasciato fuori non cambia nulla.

Il colore dice se la cosa riguarda oggi:

| Colore | Significato | Esempi |
|---|---|---|
| Ambra | Ciò che hai saltato è previsto oggi | **Saltata la volta scorsa**, **Saltata in parte 6 volte di fila**, **Saltata 4 volte di fila, di cui 3 per intero** |
| Blu | Hai saltato qualcosa che oggi non è previsto | **Saltato di recente qualcosa non previsto oggi** |
| Grigio | Hai già recuperato | **Saltata 3 volte di fila, poi ripresa**, **Saltata 2 volte negli ultimi 7 giorni** |

Un'attività mostra un solo avviso, il primo di questi che la riguarda:

1. La volta scorsa non l'hai completata. L'avviso è ambra e conta le volte di fila. Se solo una parte di ciò che hai saltato è prevista oggi, finisce con **e altro non previsto oggi**. Se oggi non ne è previsto nulla, l'avviso è quello blu.
2. La volta scorsa l'hai completata, ma una sezione saltata prima aspetta ancora. Succede quando le sezioni cambiano da un giorno all'altro. L'avviso è ambra, **Saltato di recente qualcosa previsto oggi**, oppure blu se quella sezione oggi non è prevista. I puntini sono quelli della sezione che aspetta da più volte.
3. L'hai completata e non aspetta nulla. L'avviso è grigio. Dice **poi ripresa** quando i salti erano di fila, e ne dà il numero negli ultimi 7 giorni quando tra un salto e l'altro l'avevi completata.

Una sezione smette di aspettare quando la studi, anche in un'altra attività o in una sessione senza attività, oppure 7 giorni dopo l'ultima volta che l'hai saltata. Anche gli avvisi grigi e blu spariscono dopo 7 giorni.

In modalità pratica accanto al nome della sezione che hai davanti ci sono il suo simbolo e i suoi puntini, senza parole. Ambra significa che l'hai saltata l'ultima volta che era prevista, grigio che da allora l'hai studiata. Una sezione senza simbolo non è stata saltata di recente. Per esempio, se lasci sempre fuori la coda e studi il resto, dopo sei giorni in Oggi leggi **Saltata in parte 6 volte di fila**, e in modalità pratica solo la coda ha il cerchio barrato con tre puntini.

Nelle Impostazioni, **Avviso attività saltate** cambia quanti salti accendono ogni puntino, per quanti giorni un salto continua a contare (**Salti contati (giorni)**) e per quanti giorni restano gli avvisi grigi e blu (**Guarda indietro (giorni)**, 0 per disattivarli). Una serie o una routine può avere numeri propri.

### Giorni liberi

Queste festività non contano come saltate:

- 24, 25, 26 e 31 dicembre
- 1 gennaio
- Pasqua e Pasquetta, che l'app calcola per ogni anno (calendario occidentale)
- 15 agosto

Se in uno di questi giorni non fai un'attività, per intero o in parte, il giorno viene ignorato: non aggiunge nulla al conteggio e non lo interrompe. Se invece studi, l'attività risulta fatta e il conteggio finisce come al solito. I giorni liberi non interrompono nemmeno **Continuità**, non consumano il giorno di grazia e restano fuori dall'avviso sui giorni di studio previsti saltati di fila. Il giorno di un'[esibizione](#esibizioni-e-repertorio) è trattato allo stesso modo.

Il primo avvio ti chiede di ognuno degli otto giorni, e all'inizio sono tutti liberi. Per cambiarli in seguito apri **Giorni liberi** nelle Impostazioni e disattiva quelli da contare come tutti gli altri. La modifica vale anche per i giorni già passati. In questi giorni le attività vengono comunque pianificate, a meno che nella serie o nella routine sia attivo **Nessuna attività nei giorni liberi**.

## Pianificare attività singole e ricorrenti

### La pagina Piano

**Piano** ha tre schede: **Attività**, **Serie** e **Routine**.

In **Attività** trovi quello che c'è da fare da oggi in poi. I due pulsanti in fondo alla riga della ricerca scelgono tra elenco e calendario, e il telefono ricorda l'ultimo usato. Nel calendario tocca un giorno per vedere sotto le sue attività. Su un tablet calendario ed elenco stanno affiancati: tocca un giorno per restringere l'elenco a quello, e toccalo di nuovo per tornare a vedere tutto. Ricerca e filtri valgono per entrambi.

Tocca un'attività per leggerne il dettaglio. Il menu con i tre puntini permette di modificarla, spostarla a oggi, aprire il brano, la serie o la routine da cui viene, smettere di pianificarla oppure eliminarla. La piccola freccia circolare segna ciò che si ripete.

### Un'attività singola

Apri **Piano** e tocca **Nuova attività**. Se nel calendario hai scelto un giorno, l'attività parte da quello.

1. In **Che cosa studi?** cerca per titolo, autore o raccolta, in tutte le materie. Prima di scrivere vedi i materiali studiati di recente. Tocca ciò che vuoi studiare: la materia viene di conseguenza.
2. Se il materiale non c'è, tocca **Crea “…” in libreria**. Bastano titolo, autore, tipo e materia. Il resto è in **Altri dettagli**. Se la materia ha già un materiale con lo stesso titolo, l'app te lo mostra e puoi usare quello.
3. Se ti basta un titolo, tocca **Usa “…” come attività libera**.
4. Scegli le sezioni su cui lavorare. Se non ne selezioni nessuna, l'attività riguarda l'elemento intero.
5. Scegli il giorno, poi salva.

Le righe sotto mostrano come sta il resto, e si aprono per cambiarlo:

- **Tempo e metodi**: minuti, tempo obiettivo, aspetti di lavoro, tecniche, metodi di studio e ripetizioni, per ogni sezione. **Copia la prima sezione su tutte** ti evita di riscrivere. L'icona di collegamento unisce una sezione alla precedente, per studiarle come una sola.
- **Quando nella sessione**: il posto dell'attività nell'ordine di Oggi. L'ordine è preparazione alla sessione, riscaldamento, tecnica, prima degli altri, normale, alla fine.
- **Titolo** e **Note di esecuzione**.

Se pianifichi i minuti, la modalità pratica fa il conto alla rovescia e passa alla sezione successiva.

### Più attività insieme

Dopo aver scelto un materiale, tocca **Aggiungi altri** e spunta quelli che vuoi. Una raccolta spunta tutti i suoi materiali. L'app crea un'attività per ogni materiale, con lo stesso giorno, la stessa ripetizione e le stesse note, e il tempo obiettivo di ciascuno. Le sezioni si scelgono materiale per materiale. Il pulsante in basso dice quante attività verranno create.

### Un'attività ricorrente

Nella scheda **Serie** di **Piano**, tocca **Nuova serie**: è la pagina di una nuova attività con la ripetizione già attiva, ogni giorno. Anche quando parti da **Nuova attività**, **Ripeti** la trasforma in una serie ricorrente: ogni giorno, dal lunedì al venerdì, in giorni specifici o ogni tot giorni. La serie può finire il 30 giugno, alla prossima lezione, in una data o dopo un certo numero di volte. Un piccolo calendario mostra i giorni che riceveranno un'attività.

Tocca un giorno del calendario per escluderlo: la serie non vi mette nessuna attività. Toccalo di nuovo per rimetterlo. Tocca invece un giorno che non ne ha, anche festivo o in pausa, per aggiungerne uno: ha un puntino, e lo togli toccandolo di nuovo. Puoi scegliere da oggi, o dall'inizio della serie, fino alla sua fine. **Nessuna attività nei giorni liberi** lascia fuori le festività attive come [giorni liberi](#giorni-liberi) nelle Impostazioni. Se la serie finisce dopo un certo numero di volte, i giorni lasciati fuori in un modo o nell'altro non contano: la serie prosegue finché non ha tutte le sue attività. Un giorno aggiunto invece è una delle volte: la serie ne prevede uno in meno alla fine.

Per modificare una serie, toccala nella scheda **Serie**, oppure scegli **Apri la serie** nel menu di una delle sue attività. Qui cambi titolo, sezioni, tempo e metodi, note e opzioni avanzate. **Applica la modifica** chiede da quando valgono: dal giorno corrente, cioè da oggi, dai giorni successivi, o in un intervallo. I giorni già studiati, completati, modificati a mano o passati restano come sono. Il materiale non si cambia: per passare a un altro brano, termina la serie e creane una nuova.

**Quando** contiene la data di inizio e la ripetizione. Puoi scegliere altri giorni della settimana o un altro schema, spostare la fine ed escludere dei giorni. Una nuova ripetizione parte da domani e vale per tutta la serie, qualunque cosa tu scelga in **Applica la modifica**. L'attività di oggi resta, a meno che tu non escluda oggi nel calendario. La data di inizio si può spostare solo finché la serie non è cominciata.

Se invece modifichi una singola attività di una serie, la modifica vale solo per quella, e da quel momento la serie non la tocca più. **Apri la serie**, in fondo alla pagina, porta alla serie intera. Quando elimini un'attività, scegli tra **Solo questa** e **Intera serie**.

Nella scheda **Serie** trovi tutte le tue serie, con i loro giorni. Con **Sospendi**, nel menu con i tre puntini, ne [fermi una per qualche giorno](#sospendere-una-routine-o-una-serie). Lo stesso menu offre due modi per chiuderla:

- **Termina oggi** toglie le attività da domani in poi e tiene quelle passate. Restano anche le attività successive che hai spostato o modificato a mano, e l'app ti dice quante sono.
- **Elimina la serie** toglie tutte le sue attività, anche quelle passate senza una sessione. Quelle che hai studiato restano nello storico.

Le serie finite stanno in **Terminate**, in fondo alla scheda. Per riprenderne una, aprila, tocca **Quando** e cambia la fine: riparte da oggi.

### Finire un'attività per sempre

A volte un lavoro si esaurisce prima della fine prevista. Per un esercizio di armonia pianificato per tutta la settimana possono bastare due giorni.

Quando vedi che è finito, apri il menu con i tre puntini dell'attività e tocca **Finito: non pianificare più**. Lo stesso pulsante si trova nella pagina di una sessione salvata. L'attività risulta fatta, e poi:

- una serie termina. Restano le attività successive che hai spostato, modificato o studiato;
- una routine toglie dai suoi gruppi il materiale, o le sezioni di cui si occupava l'attività, e sorteggia di nuovo i giorni a venire. Il materiale resta in libreria, e puoi rimetterlo modificando la routine.

Per qualche secondo compare **Disfai**. La voce c'è solo finché l'attività tornerebbe, e non sulle attività dei giorni a venire. Un'attività che unisce più materiali di un gruppo non ce l'ha: in quel caso modifica la routine.

Una serie può anche fermarsi da sola. In **Ripeti**, o in **Quando** per una serie che hai già, attiva **Fermati quando tutto è stato studiato**. Prendi una sonata da leggere a prima vista un movimento alla volta, con i tre movimenti scelti come sezioni. Il primo giorno li elenca tutti e tre. Quando ne hai registrato uno, l'attività di quel giorno è fatta e il giorno dopo elenca gli altri due. Dopo l'ultimo movimento la serie è finita, anche se la data di fine è lontana settimane. Se arriva prima la data di fine, o il numero di volte che hai impostato, la serie termina lì.

- Una sezione conta come studiata dopo una sessione, qualunque sia la valutazione.
- Se tocchi il cerchio senza registrare nulla, tutte le sezioni di quel giorno contano come studiate.
- Se elimini una sessione, le sue sezioni tornano, e con loro la serie se era finita.
- Se non hai scelto sezioni, la serie finisce con la prima sessione.
- Se la attivi in una serie già cominciata, conta da quel giorno.

Usa una serie quando la stessa attività torna in giorni fissi. Usa una routine quando vuoi che sia l'app a scegliere da un insieme di materiali.

## Routine

Una routine pianifica lo studio per settimane. Scegli i materiali, quanti al giorno e in quali giorni, e la routine scrive le attività nel diario. Sono attività normali, che puoi studiare, modificare o spostare come le altre.

### Com'è fatta una routine

- Appartiene a una sola materia.
- Contiene uno o più *gruppi*. Un gruppo è un insieme di materiali con uno scopo, come Riscaldamento, Tecnica o Repertorio.
- Per ogni giorno della settimana indichi quanti materiali prendere da ciascun gruppo.
- In ogni giorno di studio la routine sceglie quel numero di materiali da ogni gruppo e scrive le attività.

Prima di cominciare, controlla che i materiali siano in libreria sotto la materia giusta.

### Crea la tua prima routine

L'esempio è una routine di pianoforte dal lunedì al venerdì, con due scale e un brano al giorno.

1. Apri **Piano**, scegli la scheda **Routine** e tocca **Nuova routine**.
2. Scrivi un nome, oppure lascia il campo vuoto per avere "Routine di Pianoforte". Controlla la **Materia**.
3. Apri **Gruppi**. Ne trovi già uno, "Brano del giorno". Rinominalo "Repertorio" e lascia **Un'attività per ogni** su **Brano** e **Scelta dei materiali** su **A sorteggio**.
4. Tocca **Aggiungi gruppo** e chiamalo "Scale". Imposta **Quando nella sessione** su **Riscaldamento**, **Un'attività per ogni** su **Gruppo** e **Scelta dei materiali** su **A rotazione**. Portalo in cima con la freccia, poi tocca **Fatto**.
5. Apri **Materiali**. Con "Scale" selezionato in alto, spunta le tue scale. Seleziona "Repertorio" e spunta i brani. Tocca **Fatto**.
6. Apri **Quando** e tocca **Lun-Ven**. Ogni gruppo riceve un materiale al giorno. In **Personalizza la settimana**, con il lunedì selezionato, porta "Scale" a 2 e tocca **Copia su Lun-Ven**. Tocca **Fatto**.
7. Apri **Avanzate** e scegli quante settimane generare. Lascia il resto com'è.
8. Tocca **Crea routine**.

Ora in Oggi trovi un'attività "Scale" che ne contiene due, e un'attività su un brano. Domani toccherà alle due scale successive.

<img src="../../../landing-page/shots/it/routine.webp" alt="L'editor della routine, una riga per ogni parte" width="260">

Ogni riga dell'editor apre un pannello. **Fatto** chiude il pannello e tiene le modifiche nella bozza. L'app non scrive nulla finché non tocchi **Crea routine** o **Salva routine**. Se manca qualcosa, la pagina lo elenca sotto "Per salvare manca ancora".

### Gruppi

<img src="../../../landing-page/shots/it/routine-groups.webp" alt="Il pannello Gruppi con le impostazioni di un gruppo" width="260">

L'ordine dei gruppi è quello in cui Oggi mostra le loro attività, a parità di **Quando nella sessione**. Lo cambi con le frecce.

**Un'attività per ogni** stabilisce come ciò che è stato scelto diventa attività:

| Scelta | Risultato | Adatta a |
|---|---|---|
| **Brano** | Un'attività per brano. Le sezioni scelte dallo stesso brano finiscono nella stessa attività | Repertorio |
| **Sezione** | Un'attività per ogni sezione scelta | Passaggi difficili da spuntare uno alla volta |
| **Gruppo** | Una sola attività con tutto ciò che è stato scelto quel giorno, chiamata come il gruppo | Riscaldamento, scale, serie di esercizi brevi |

Con **Gruppo**, se tutto ciò che viene scelto quel giorno è di un solo materiale, l'attività prende il nome del materiale.

**Unisci in** compare quando scegli **Gruppo**. I gruppi che hanno lo stesso nome in questo campo formano un'attività sola. Per esempio "Scale" e "Arpeggi", entrambi impostati su **Gruppo**, si possono unire in "Tecnica": ciascuno sceglie comunque il proprio numero di materiali, e in Oggi trovi una sola attività "Tecnica". Se la loro importanza è diversa, vale la più urgente.

**Scelta dei materiali** stabilisce come viene usato l'insieme:

- **A sorteggio** sceglie a caso. In **Avanzate** puoi fare in modo che il sorteggio favorisca ciò che ha bisogno di lavoro.
- **A rotazione** propone i materiali a turno, partendo da quello che non ricevi da più tempo. I tuoi risultati non la influenzano. Sceglila quando tutto deve tornare con la stessa frequenza.

**Segui un'esibizione** lega il gruppo a un concerto, un esame o un'audizione. Vedi [routine per un'esibizione](#routine-per-unesibizione).

### Materiali

<img src="../../../landing-page/shots/it/routine-materials.webp" alt="Il pannello Materiali, con i gruppi in alto e i brani da spuntare" width="260">

Scegli il gruppo in alto, poi usa le tre schede.

In **Scegli** spunti i materiali. Puoi cercare, filtrare per tipo, repertorio, raccolta o programma di un'esibizione, e selezionare con un pulsante tutto ciò che è mostrato. Per usare solo alcuni passaggi di un brano, tocca **Sezioni** accanto al titolo e spunta quelli al posto del brano intero. Una raccolta si può selezionare intera o aprire. L'app ti avvisa se un materiale è anche in un altro gruppo o in un'altra routine.

In **Ordine** scegli l'ordine delle sezioni dentro un'attività: come nel brano, prima le più lontane dall'obiettivo, alfabetico o personalizzato. Qui puoi anche unire sezioni vicine, che da quel momento vengono sempre scelte insieme.

In **Ripetizioni e metodi** aggiungi a un materiale le ripetizioni e i metodi di studio previsti ogni volta che viene scelto.

### Quando

<img src="../../../landing-page/shots/it/routine-when.webp" alt="Il pannello Quando, con i giorni di studio e le quantità per ogni gruppo" width="260">

Attiva i giorni in cui studi. Con un solo gruppo, imposta gli **Elementi per giorno di studio**. Con più gruppi, vai in **Personalizza la settimana**, tocca un giorno e indica una quantità per ogni gruppo, fino a 10. Un giorno con soli zeri è di riposo. **Copia su Lun-Ven** e **Copia su tutti** ripetono le quantità del giorno selezionato. **Uniforma la settimana** dà a ogni giorno di studio le quantità del primo.

Più in basso, un calendario mostra i giorni che riceveranno attività. Tocca un giorno, da oggi alla fine della routine, per cambiare solo quello:

- **Escludi questo giorno** lo lascia senza attività.
- Le quantità di ogni gruppo possono essere maggiori o minori del solito, anche in un giorno normalmente di riposo. Il limite settimanale in **Avanzate** vale comunque.
- **Come nella settimana** toglie la modifica.

I giorni esclusi sono barrati, quelli modificati hanno un puntino. Quando salvi, questi giorni vengono aggiornati qualunque cosa tu scelga in **Applica la modifica**, oggi compreso. Le attività che hai studiato, completato, spostato o modificato a mano restano.

**Nessuna attività nei giorni liberi** lascia fuori le festività attive come [giorni liberi](#giorni-liberi) nelle Impostazioni. Per studiare in una di queste, toccala nel calendario e dalle delle quantità proprie. Lo stesso vale per un giorno di [pausa](#sospendere-una-routine-o-una-serie).

Se in seguito attivi o disattivi una festività nelle Impostazioni, le attività già scritte per le due settimane successive non cambiano. Per una routine, **Rigenera attività** le aggiorna.

Possono comparire due avvisi:

- Un giorno chiede più elementi di quanti il gruppo ne contenga. Aggiungi materiali o riduci la quantità. Se nel gruppo ci sono brani interi divisi in sezioni, la routine usa le sezioni al loro posto.
- Il limite di ripetizioni non copre la settimana. Aggiungi materiali, oppure alza il limite in **Avanzate**.

### Avanzate

| Opzione | Che cosa fa | Valore iniziale |
|---|---|---|
| **Data di inizio** | Primo giorno della routine | Oggi |
| **Settimane da generare** | Quanto dura, da 1 a 48 settimane | 4 |
| **Max ripetizioni per elemento per settimana** | Quante volte lo stesso materiale può tornare in una settimana | Il numero dei giorni di studio |
| **Adattamento** | Quanto il sorteggio favorisce ciò che ha bisogno di lavoro | **Uniforme** |
| **Evita due giorni di fila** | Non estrae lo stesso elemento in due giorni consecutivi | Attivo |
| **Progressione del tempo** | Propone un nuovo tempo quando sei pronto: vedi [progressione del tempo](#progressione-del-tempo) | Disattivata |
| **Avviso attività saltate** | Soglie proprie al posto di quelle delle Impostazioni: vedi [attività saltate](#attività-saltate) | Come nelle Impostazioni |

L'adattamento ha quattro livelli. **Uniforme** dà a tutti i materiali la stessa probabilità. **Equilibrato** ripropone un po' più spesso quelli di cui sei meno sicuro. **Insistente** lo fa con decisione, e **Ossessivo** sceglie quasi soltanto quelli.

Un materiale diventa più probabile quando la qualità recente è bassa, quando non lo studi da giorni (l'effetto cresce per due settimane) e quando sei lontano dal tempo obiettivo. Anche un materiale mai studiato ha una probabilità alta. Il sorteggio si basa sulle valutazioni, quindi registra la qualità.

### Altri due esempi

Una routine di tecnica con poche impostazioni: un solo gruppo, "Tecnica", con tutte le scale, gli arpeggi e gli esercizi. Scegli **Gruppo** e **A rotazione**, tre elementi per giorno di studio, dal lunedì al sabato. Ricevi un'attività al giorno, e ogni elemento torna solo dopo che sono passati tutti gli altri.

Una routine per i passaggi difficili: un solo gruppo, "Punti critici", in cui spunti singole sezioni di più brani. Scegli **Sezione** e **A sorteggio**, due elementi per giorno di studio, e imposta l'adattamento su **Insistente**. Quando un passaggio diventa sicuro compare meno, e lascia il posto a quelli più deboli.

### Dopo il salvataggio

La routine scrive circa due settimane di attività e ne aggiunge altre ogni volta che apri l'app, fino alla sua ultima settimana.

Se il sorteggio è adattivo, quando registri una sessione i giorni seguenti vengono estratti di nuovo con le nuove valutazioni. Cambiano solo i giorni dopo oggi. Le attività che hai studiato, completato, spostato o modificato a mano restano.

Nella scheda **Routine** puoi:

- toccare la matita per modificare una routine. **Applica la modifica** chiede da quale giorno vale la nuova versione;
- toccare **Rigenera attività** per estrarre di nuovo i prossimi giorni;
- usare il menu per sospendere la routine, duplicarla, esportarla in un file o eliminarla. Se la elimini, le attività future spariscono e quelle passate restano.

### Duplicare una routine

**Duplica**, nel menu di una routine, apre una copia con gli stessi gruppi, materiali, giorni e opzioni. Cambia quello che ti serve e salva: fino ad allora non esiste. La copia comincia domani. I giorni modificati uno per uno e le pause non vengono copiati, e la progressione del tempo riparte dall'inizio.

### Sospendere una routine o una serie

Se per un periodo non studi, o vuoi fermare una sola cosa mentre il resto continua, usa **Sospendi** nel menu della routine o della serie. Scegli il primo e l'ultimo giorno della pausa, entrambi compresi. Con **Sospendi anche le altre routine e serie** fermi tutto insieme.

Prima di confermare, l'app ti dice quante attività toglie. Restano quelle fatte, studiate, iniziate, spostate o modificate a mano.

Durante la pausa la riga è grigia e mostra fino a quando dura. Dopo l'ultimo giorno tutto riprende da solo. I giorni che scegli a mano nel calendario, di una routine o di una serie, restano anche dentro una pausa. Per tornare prima, tocca **Riprendi**: i giorni rimasti si riempiono di nuovo, oggi compreso. Se hai sospeso più cose, puoi riprendere solo quella o tutte. Una routine che sorteggia può proporre materiali diversi da quelli di prima.

Una routine finisce comunque nel suo ultimo giorno, e così una serie con una data di fine. Una serie che finisce dopo dieci volte ne fa dieci, pausa o no.

I giorni di pausa in cui non è prevista nessuna attività non interrompono **Continuità**. Se invece altre routine o serie vanno avanti, o aggiungi un'attività a mano, quel giorno conta come gli altri.

### Partire da un modello o da un file

**Importa**, sotto l'elenco nella scheda **Routine**, offre due routine pronte, **Tecnica quotidiana** e **Lettura e ritmo**, e **Da file…** per una routine che ti ha mandato qualcun altro. I materiali vengono riconosciuti da titolo e compositore, e quelli che mancano si aggiungono alla tua libreria. Il file non contiene la progressione del tempo né le ripetizioni previste.

### Routine per un'esibizione

Un gruppo può seguire un'esibizione, così ne studi il programma fino al giorno prima.

- Dall'esibizione: aprila e tocca **Crea routine**. La nuova routine e il suo gruppo prendono il nome dal tipo di esibizione, per esempio "Esame", e puoi cambiarlo. Il gruppo contiene il programma, e la routine arriva al giorno dell'evento e usa l'adattamento **Equilibrato**.
- Dalla routine: in **Gruppi**, scegli l'esibizione sotto **Segui un'esibizione**. Il campo c'è solo se hai un'esibizione in arrivo. Poi scegli i brani in **Materiali**, dove un filtro mostra il programma, e controlla in **Avanzate** che le settimane arrivino a quel giorno.

Quando un gruppo segue un'esibizione, **Aggiungi gruppo da** con il suo nome crea un altro gruppo con i brani del programma che nessun gruppo e nessun'altra routine contiene ancora. Puoi così dividere un programma, per esempio tra brani sicuri e brani da costruire.

Un programma con brani di materie diverse richiede una routine per materia. Se di un brano sono in programma solo alcune sezioni, il gruppo parte da quelle. Se togli dal programma un brano o una sezione, li perde anche il gruppo. Ciò che aggiungi al programma non entra da solo nel gruppo: quando salvi, un avviso elenca i brani e le sezioni che nessuna routine studia ancora, e li scegli tu in **Materiali**. Se rimandi l'evento, una routine che arrivava alla vecchia data si allunga. Se elimini l'esibizione, l'app chiede se la routine deve continuare come prima o rinunciare ai materiali in programma.

### Se la routine non fa ciò che ti aspetti

| Che cosa vedi | Che cosa controllare |
|---|---|
| Meno attività del previsto | Il gruppo contiene pochi materiali, o il limite settimanale in **Avanzate** è troppo basso |
| Torna sempre lo stesso brano | Riduci l'adattamento, aggiungi materiali o passa il gruppo a **A rotazione** |
| Un'unica attività lunga dove ne volevi diverse | Imposta **Un'attività per ogni** su **Brano** o **Sezione** |
| Diverse attività dove ne volevi una | Impostalo su **Gruppo**, e usa **Unisci in** per unire i gruppi |
| Una modifica non compare oggi | Le modifiche valgono dal giorno successivo, a meno che tu non scelga **Dal giorno corrente** |
| Un giorno non ha attività | Può essere escluso nel calendario in **Quando**, oppure essere una festività con **Nessuna attività nei giorni liberi** attivo. Oppure la routine è in pausa |
| Non arrivano più attività | La routine è arrivata all'ultima settimana. Modificala e aumenta **Settimane da generare** |

## Modalità pratica

<img src="../../../landing-page/shots/it/practice.webp" alt="La modalità pratica con il metronomo e le ripetizioni" width="260">

Tocca il triangolo di un'attività. La ✕ in alto a sinistra chiude, il titolo si apre per mostrare brano e note. Il cronometro in alto parte da solo. Toccalo per metterlo in pausa: da fermo diventa azzurro.

Il metronomo parte dal tempo su cui lavorare. Cambialo con il cursore o con i pulsanti, oppure batti il tempo sul quadrante. Se tocchi uno dei segni dei battiti ne cambi l'accento. **Avvia** sta a destra nella fila di pulsanti sotto il metronomo, e **Termina e registra sessione** in fondo. Il pulsante con i cursori, sotto il metronomo, apre le opzioni click, descritte in [Metronomo](#metronomo). Le tre etichette sotto il metronomo mostrano il tempo obiettivo, l'ultimo tempo e l'ultima qualità; tocca l'ultimo tempo per vedere le ultime tre sessioni su quella sezione.

Se l'attività ha più sezioni, sopra il nome c'è una barra per ciascuna: verde quelle già valutate, colorata quella che stai suonando. Passa dall'una all'altra con le frecce o toccando una barra. Ognuna conserva il proprio tempo e i propri risultati. Se il maestro ha risposto sul materiale, il quadrato azzurro accanto al nome apre le risposte.

Sotto il metronomo c'è una fila di pulsanti: registra, domanda per il maestro, nota e opzioni click, poi **Avvia**. Il microfono registra una clip, che viene salvata con la sessione. Mentre ascolti una clip la musica delle altre app si ferma; una chiamata mette in pausa la clip. Il punto interrogativo salva una domanda per il maestro.

La matita apre una **Nota** sulla sezione che stai suonando, sotto l'ultima che hai scritto. Il cronometro e il metronomo continuano, e il testo si salva mentre scrivi. Un puntino sulla matita indica che una nota c'è già. Se studi il brano intero, scrivi lì com'è andata la sessione. **Tutte le note** apre quelle passate.

Più sotto scegli tra due viste:

- **Ripetizioni** conta quante volte hai suonato un passaggio. Con **Aggiungi un passaggio** ne crei uno, per esempio le battute da 12 a 14 a un tempo più lento.
- In **Esito** valuti la sezione.

Il menu con i tre puntini contiene **Completa più tardi**, che conserva tutto come bozza, poi l'accordatore (si apre sopra la pagina, e mentre registri non c'è), le risposte del maestro, le note precedenti, l'ordine delle sezioni e una voce per le letture di cui non vuoi registrare il tempo. Se hai pianificato i minuti, vi imposti anche giri e pause.

Quando hai finito tocca **Termina e registra sessione**.

### Pedale e tastiera

In modalità pratica e nel metronomo funzionano i pedali Bluetooth per voltare pagina e le tastiere, così le mani restano sullo strumento:

| Tasto | Che cosa fa |
|---|---|
| Pagina giù, freccia destra, freccia giù | Conta una ripetizione in più del passaggio contato per ultimo. Senza passaggi, alza il tempo di un BPM |
| Pagina su, freccia sinistra, freccia su, spazio | Avvia o ferma il metronomo |

Mentre scrivi in un campo i tasti non fanno nulla.

Con una tastiera puoi usare anche il resto dell'app: Tab passa da un comando all'altro, un anello mostra dove sei e Invio lo attiva.

### Metodi di studio

<img src="../../../landing-page/shots/it/methods-practice.webp" alt="La scheda Esito, con un metodo di studio attivo e la qualità valutata" width="260">

I metodi di studio sono aiuti come le mani separate, il rallentamento o le varianti ritmiche. Attiva quelli che usi mentre studi. In **Esito** l'app ti chiede allora se il risultato che stai valutando è stato suonato **Senza metodi** o **Con metodi**.

Solo i risultati senza metodi contano per la preparazione e per la progressione del tempo, perché mostrano come suoni il passaggio così com'è scritto. Quelli con metodi restano nello storico.

Se aggiungi un metodo mentre studi, la successiva attività sullo stesso materiale ti propone di renderlo predefinito.

### Studiare più sezioni insieme

Quando alcune sezioni vicine tengono tutte il tempo obiettivo con una qualità alta, l'app propone di studiarle come una sola. **Insieme da qui in poi** le unisce in questa attività e nelle successive.

## Registrare una sessione

Arrivi alla pagina di registrazione con **Registra i risultati** nel menu di un'attività, oppure con il pulsante **+** in Oggi per qualcosa che non avevi pianificato. In questo caso scegli un materiale o scrivi un titolo, e una data fino a tre giorni prima.

Per ogni sezione:

1. Se non l'hai studiata, lasciala in bianco. Quando salvi, l'app elenca le sezioni lasciate in bianco e ti chiede di confermare che non le hai studiate. Con **Annulla** torni indietro a compilarle. Puoi anche disattivare **Studiato** a mano.
2. **Come suonava?** Dai alla qualità da 1 a 5 stelle. È l'unica valutazione obbligatoria. Usa tutta la scala: routine e progressioni del tempo si basano su questo dato. Vedi [le valutazioni](#le-valutazioni).
3. Scrivi il tempo raggiunto, se ce n'è uno.
4. Se hai usato metodi di studio, indica se il risultato è stato suonato con o senza.
5. Se il materiale è da studiare a memoria, indica se hai suonato **A memoria**. Vedi [suonare a memoria](#suonare-a-memoria).

Rilassatezza, umore, concentrazione, aspetti, tecniche e note sono facoltativi. Umore e concentrazione servono solo a te: non cambiano mai piani o routine.

Puoi anche scrivere com'è andata e su che cosa lavorerai la prossima volta, correggere il tempo di studio, aggiungere registrazioni e fare una domanda al maestro. **Riparti da questi valori** riporta i risultati dell'ultima sessione. Se esci a metà, ritrovi la bozza. Con Maestro AI puoi anche [raccontare la sessione a parole](#raccontare-una-sessione).

Dopo **Salva sessione** un riepilogo confronta il risultato con l'ultimo e con l'obiettivo. Se arrivi dalla modalità pratica, **Prossima:** seguito dal titolo di un'attività apre subito lo studio della prima ancora da fare oggi; **Chiudi** ti riporta a Oggi. Per non vedere più il riepilogo disattiva **Mostra un riepilogo dopo il salvataggio** nelle **Impostazioni**: la prossima attività comparirà in fondo a Oggi.

Dalla pagina di una sessione salvata, **Modifica** corregge data, tempo di studio, risultati, metodi e testi. Di una sessione senza attività e senza materiale puoi cambiare anche il titolo. Dalla stessa pagina puoi eliminarla e usare i suoi risultati per aggiornare la prossima attività o crearne una nuova.

### Le valutazioni

L'app mostra soltanto i simboli: stelle per la qualità, cuori per la rilassatezza, pallini per umore e concentrazione. Il significato di ogni valore lo decidi tu, da solo o con l'insegnante; conta che resti sempre lo stesso. Se non sai da dove partire, puoi usare queste scale:

| | Qualità ★ | Rilassatezza ♥ | Umore ● | Concentrazione ● |
|---|---|---|---|---|
| 1 | Si ferma o si perde | Molto teso | Molto negativo | Molto bassa |
| 2 | Errori evidenti | Teso | Negativo | Bassa |
| 3 | Regge, con imprecisioni | Abbastanza sciolto | Neutro | Media |
| 4 | Buono, piccole sbavature | Rilassato | Positivo | Alta |
| 5 | Pronto per un pubblico | Completamente rilassato | Molto positivo | Molto alta |

La qualità riguarda il tempo a cui hai suonato: un passaggio lento e pulito può meritare 5.

Fino alla versione 0.6 le stelle si chiamavano "sicurezza". Le valutazioni già date restano e valgono come qualità.

### Suonare a memoria

I brani sono da studiare a memoria, gli altri materiali no. Puoi cambiarlo per ogni materiale quando lo modifichi, con **Da studiare a memoria**, e per una singola sezione con **A memoria**: **Come il brano**, **Sì** o **No**.

Per ciò che è da studiare a memoria, sotto le stelle e i cuori trovi **A memoria**. All'inizio riporta la tua ultima risposta, quindi lo tocchi solo quando qualcosa cambia. Per ogni sezione conta la risposta più recente; un risultato sul brano intero vale per tutte le sue sezioni.

L'app usa le risposte per dirti quante sezioni sai a memoria nel repertorio e nella preparazione di un'esibizione, dove elenca anche quelle ancora con lo spartito. La scheda **Analisi** di un brano ha un grafico con le sezioni a memoria nel tempo. Le routine e le progressioni del tempo non ne tengono conto.

Se non ti serve, disattiva **Studio a memoria** in **Parti dell'app**, nelle **Impostazioni**. Le risposte già date restano.

## Progressione del tempo

Una progressione propone quando alzare il tempo e di quanto. È disattivata finché non la attivi, in **Avanzate**, per un'attività ricorrente o una routine.

| Impostazione | Significato | Valore iniziale |
|---|---|---|
| **Successi necessari** | Quante sessioni riuscite servono per un aumento | 3 |
| **Finestra di sessioni** | Conta i successi nelle ultime sessioni. Se è vuota, devono essere consecutivi | Vuota |
| **Qualità minima** | La qualità più bassa che vale come successo | 4 |
| **Rilassatezza minima** | Lo stesso per la rilassatezza. Se la imposti, valuta la rilassatezza ogni volta | Vuota |
| **Aumento** | Un passo fisso, o una percentuale dell'obiettivo, del tempo raggiunto o di quanto manca | 2 BPM |
| **Riduzione facoltativa** | Abbassa il tempo dopo alcuni insuccessi di fila | Disattivata |
| **Svincolo dal metronomo al tempo obiettivo** | Al tempo obiettivo, propone meno click | Disattivato |

Una sessione è un successo quando raggiungi il tempo di lavoro senza metodi di studio e con la qualità richiesta. Il tempo non supera mai l'obiettivo.

L'app non cambia mai un tempo da sola. Quando la regola è soddisfatta, **Rivedi aggiornamento** mostra il nuovo tempo e le attività che cambierebbero, e sei tu a confermare. In modalità pratica la stessa proposta compare come **Prova** seguito dal nuovo tempo.

## Lezioni e domande per il maestro

### Insegnanti e orario

Apri **Lezioni** e tocca **Aggiungi un insegnante**. Scegli la materia, il giorno, l'ora e se le lezioni sono settimanali, bisettimanali (una ogni due settimane) o mensili. Puoi aggiungere più di un giorno.

### Preparare la lezione

<img src="../../../landing-page/shots/it/prepare-lesson.webp" alt="Prepara la lezione: ciò che hai studiato dall'ultima, con sessioni, tempi e stelle" width="260">

La pagina **Lezioni** mostra la prossima lezione di ogni insegnante. Tocca **Prepara la lezione**, che il giorno stesso trovi anche in Oggi. La pagina raccoglie quello che serve per arrivare pronti:

- **Che cosa hai studiato dall'ultima lezione**: per ogni brano e sezione, quante sessioni, da quale tempo a quale tempo e la qualità degli ultimi risultati. Se non c'è stata una lezione prima, vedi gli ultimi 14 giorni.
- **I compiti** dell'ultima lezione, con quelli già fatti, e quelli ancora aperti dalle lezioni precedenti. Da qui puoi pianificarli, modificarli o ignorarli.
- **Prossime esibizioni** con brani di questa materia: quando sono e fino a tre brani, quelli a cui manca di più. Toccane una per aprirla. Se le esibizioni sono disattivate, o non ce ne sono in programma, questa parte non compare.
- **Le domande per il maestro** ancora aperte. Spuntane una per segnarla come risolta. **Aggiungi una domanda** ne scrive una nuova, su un brano oppure in generale.

L'icona della stampante apre il riepilogo da stampare, già impostato sullo stesso periodo.

### Durante la lezione

Tocca **Inizia la lezione**. In alto trovi le domande da fare: tocca **Registra risposta** per scrivere che cosa ha detto il maestro, oppure **Risolvi** se non c'è niente da scrivere.

Sotto, scrivi ogni compito e ogni nota e tocca **+**: ciascuna voce viene salvata subito. Puoi lasciare la pagina e tornarci con **Torna alla lezione**. **Preparazione**, in fondo, riapre quello che hai studiato e i compiti di prima. Alla fine tocca **Termina lezione**.

Per una lezione che non è in calendario, o di un altro giorno, tocca **Registra** nella scheda **Insegnanti** e cambia la data.

### Compiti

Mentre scrivi un compito, l'app riconosce i titoli e le sezioni dei tuoi materiali e li propone accanto a **Riguarda**. Tocca una proposta per collegarla al compito. **altro…** cerca tra tutti i materiali. Se non colleghi niente, il compito resta un testo.

I compiti che non hai ancora pianificato vengono segnalati in Oggi e nella pagina Lezioni. Apri l'avviso, tocca **Crea attività** su un compito e scegli uno o più giorni. Se il compito riguarda dei materiali, nasce un'attività per ogni materiale e per ogni giorno, con il testo del compito nelle note di esecuzione. Altrimenti nasce un'attività libera, che ha il testo come titolo.

Se usi Maestro AI, può [proporre le attività per tutti i compiti](#attività-per-tutti-i-compiti). Puoi anche collegare il compito a un'attività che hai già. **Più opzioni** apre l'editor completo. Con la croce ignori i compiti che non richiedono un'attività. Un compito è fatto quando sono fatte tutte le sue attività.

### Domande

Puoi scrivere una domanda dalla libreria, dalla modalità pratica, durante la registrazione o mentre prepari la lezione, e indicare a quale sezione si riferisce. **Riepilogo**, nella pagina Lezioni, mostra tutte le domande aperte e quelle con una risposta, divise per materia e brano. Da quando c'è una risposta, l'attività in Oggi e la modalità pratica mostrano un quadrato azzurro con il numero delle risposte, così le hai a portata di mano mentre studi.

## Esibizioni e repertorio

<img src="../../../landing-page/shots/it/events.webp" alt="L'elenco delle esibizioni con la loro preparazione" width="260">

Apri **Altro**, poi **Esibizioni**, e tocca **Nuova esibizione**. Inserisci nome, tipo (concerto, esame o audizione), data e luogo, e spunta il programma. Può contenere qualsiasi materiale della libreria.

Quando scegli la **Materia**, l'elenco mostra solo i suoi materiali. Per aggiungerne di un'altra materia, tocca il filtro sopra l'elenco per toglierlo. I materiali già spuntati restano in programma. Puoi filtrare anche per tipo, autore, raccolta, tecnica, preferiti e repertorio.

Se di un materiale suoni solo una parte, spuntalo, apri **Sezioni (opzionale)** sotto il titolo e scegli le sezioni. Senza sezioni scelte il materiale è in programma per intero. **Preparazione del programma** conta solo le sezioni scelte.

Per cambiare l'ordine dei brani apri **Ordine dei brani** e usa le frecce. La prova generale segue questo ordine.

**Preparazione del programma** mostra per ogni brano il tempo raggiunto, la qualità e la rilassatezza, le sezioni ancora da affrontare e le routine che lo studiano. Tocca un brano per vedere da dove vengono questi dati. Da qui puoi anche aggiungere a una routine un brano che non è in nessuna.

Il giorno di un'esibizione non conta mai come [saltato](#attività-saltate) e non interrompe **Continuità**, anche se non registri niente. Vale anche se poi disattivi le esibizioni.

### Prova generale

La prova generale ti fa suonare il programma in ordine, come quel giorno, e cronometra ogni brano. Puoi farne fino al giorno dell'esibizione.

1. Apri l'esibizione e tocca **Prova generale**. Compare l'elenco di ciò che suonerai.
2. Tocca **Avvia** e suona il primo brano. Lo schermo resta acceso e mostra quale brano viene dopo. Se di un brano hai scelto solo alcune sezioni, le suoni una alla volta, ognuna con il suo tempo e la sua valutazione.
3. Quando passi al successivo tocca **Brano successivo**, e dopo l'ultimo **Fine**. **Fermati qui** chiude la prova in anticipo.
4. Valuta i brani, poi tocca **Salva sessione**.

<img src="../../../landing-page/shots/it/rehearsal.webp" alt="Una prova generale al secondo brano, con il suo tempo, il brano che segue e il ritorno al primo" width="260">

Se tocchi per sbaglio **Brano successivo** o **Fermati qui**, tocca **Torna a** con il nome del brano. Il suo tempo riprende da dov'era e comprende ciò che hai suonato nel frattempo. Dopo **Fine** o **Fermati qui** il tempo passato sulle valutazioni non conta, e quando torni all'esito ritrovi quelle che avevi già dato.

Ogni brano con una qualità diventa una sessione a sé, che nello storico porta la scritta "(prova generale)". I brani senza qualità non vengono registrati. Se non tocchi **A memoria**, ciò che l'app sa di quel brano resta com'era. Finché non salvi non viene registrato niente: se esci prima, l'app ti chiede conferma.

### Programmi estratti a sorte

Certi esami chiedono solo una parte di ciò che presenti, per esempio 2 scale tra tutte e 3 studi su 5. Con un'estrazione a sorte la prova generale fa lo stesso.

1. Apri l'esibizione, tocca **Modifica programma**, poi **Aggiungi un’estrazione a sorte**.
2. Dalle un nome, per esempio "Studi", e scrivi quanti estrarne.
3. Tocca **Materiali** e spunta quelli tra cui estrarre. Vanno bene di qualsiasi autore, opera o raccolta. Quelli che spunti entrano nel programma.
4. Se un materiale ha sezioni, apri **Sezioni (opzionale)** e scegli quelle tra cui estrarre. Ognuna si estrae da sola, come le tonalità di una scala o gli studi di un libro. Senza sezioni scelte il materiale si estrae intero.
5. Tocca **Fatto**, poi **Salva**.

<img src="../../../landing-page/shots/it/draw.webp" alt="Un'estrazione a sorte di 2 studi su 5" width="260">

Aggiungi un'estrazione per ogni punto dell'esame. Qualche esempio:

| L'esame chiede | Che cosa impostare |
|---|---|
| Due studi estratti a sorte tra i cinque presentati | Un'estrazione di 2 con i cinque studi |
| Un preludio e fuga su tre | Un'estrazione di 1 con i tre brani |
| Due scale in qualsiasi tonalità | Un'estrazione di 2 con le scale e tutte le loro tonalità in **Sezioni (opzionale)** |
| Una scala maggiore e una minore | Due estrazioni di 1, una con le tonalità maggiori e una con le minori dello stesso materiale |
| Uno studio da un libro | Un'estrazione di 1 con il libro, scegliendo in **Sezioni (opzionale)** gli studi che hai preparato |
| Una sonata che suoni in ogni caso | Nessuna estrazione: spuntala nel programma |

<img src="../../../landing-page/shots/it/rehearsal-start.webp" alt="Il programma di un esame: due brani fissi, due studi su cinque e due scale su ventiquattro" width="260">

Ogni prova estrae di nuovo quando tocchi **Avvia**, e ciò che non fa parte di un'estrazione si suona sempre. **Preparazione del programma** e le routine che seguono l'esibizione contano sempre tutto il programma, perché può uscire qualsiasi cosa. Per cambiare o togliere un'estrazione toccala nell'elenco sopra i materiali.

### Repertorio

Il repertorio è l'elenco dei brani e degli studi che tieni pronti da suonare. Li aggiungi dal menu di un materiale nella libreria e li ritrovi in **Repertorio**, in cima alla libreria.

## Progressi, storico e riepilogo

**Altro**, poi **Progressi**, ha due schede.

**Analisi** mostra sessioni, giorni e minuti di studio, come si divide il tempo tra materie o brani, e l'andamento settimanale di qualità, umore, concentrazione e rilassatezza. Il filtro **Repertorio**, in alto, limita tutta la pagina a ciò che è in repertorio adesso, oppure a tutto il resto: così confronti il mantenimento con i brani nuovi. Una sessione senza materiale conta come fuori repertorio. Scegli un elemento della libreria nei filtri per vederne il tempo settimana per settimana. **PDF** esporta la pagina.

**Storico** elenca tutte le sessioni, per giorno, attività, elemento o sezione. Toccane una per aprirla.

**Riepilogo**, sempre in **Altro**, prepara una pagina per l'insegnante: i brani su cui hai lavorato, i tempi confrontati con il periodo precedente, i compiti, le prossime esibizioni con lo stato di ogni brano e le note. Scegli il periodo, oppure tutto ciò che hai fatto dall'ultima lezione, poi tocca **Stampa**. Dalla finestra di stampa di Android puoi salvarla in PDF.

## Metronomo

<img src="../../../landing-page/shots/it/metronome.webp" alt="La pagina del metronomo: quadrante, segni dei battiti, tempo, Opzioni click" width="260">

Si apre dai pulsanti in cima a Oggi. È il metronomo libero: non è legato a nessuna attività e non registra nulla. La modalità pratica ha lo stesso metronomo con qualche differenza, elencata [più avanti](#il-metronomo-in-modalità-pratica).

Puoi cambiare tutto mentre suona. Le nuove impostazioni si sentono dal battito successivo, e una nuova suddivisione comincia da un primo tempo.

### Tempo

Il metronomo va da 1 a 400 BPM. Puoi impostarlo in tre modi:

- Con il cursore, da 1 a 200.
- Con i pulsanti **-5**, **-1**, **+1** e **+5**, che vanno anche oltre 200.
- Con **Tocca**: toccalo a tempo, almeno due volte. Il tempo è la media degli ultimi tocchi, fino a nove. Dopo una pausa di oltre due secondi la misura ricomincia, quindi sotto i 30 BPM usa il cursore o i pulsanti.

### Il quadrante e i segni dei battiti

La lancetta del quadrante fa un giro per battito e passa dal punto grande a sinistra quando suona il click. I punti più piccoli dividono il giro nelle suddivisioni del battito. Se sul telefono le animazioni sono disattivate il quadrante non compare, e segui i segni dei battiti.

Sotto il quadrante c'è un segno per ogni battito della misura. L'altezza ne indica l'accento. Tocca un segno per passare da un accento al successivo:

| Accento | Segno | Suono |
|---|---|---|
| **Forte** | Alto, colorato | Il click più acuto e più forte |
| **Mezzoforte** | Un po' più basso, grigio | Un click leggermente più grave e più debole |
| **Debole** | Corto | Il click più grave e più debole |
| **Muto** | Contorno tratteggiato | Niente, suddivisioni comprese |

All'inizio il primo tempo è forte e gli altri battiti sono deboli.

### Opzioni click

<img src="../../../landing-page/shots/it/metronome-options.webp" alt="Opzioni click: battiti per misura, suddivisione e click" width="260">

Il pulsante **Opzioni click** riporta le impostazioni attuali e apre le scelte.

**Battiti/misura** può essere 1, 2, 3, 4, 5, 6, 7, 8, 9 o 12. Il metronomo libero parte da 1, dove ogni battito è un primo tempo: scegli il numero giusto prima di lavorare su accenti o battute mute.

**Suddivisione** indica come si divide ogni battito:

| Scelta | Che cosa ottieni |
|---|---|
| **Semplice** | Due parti per battito |
| **Composto** | Tre parti per battito, come in 6/8 o 12/8 contati in semiminime puntate |
| **Sedicesimi** | Quattro parti per battito |
| **Sestine** | Sei parti per battito |
| **3:2** | Terzine di semiminime: un suono più grave fa tre note uguali ogni due battiti |
| **2+3**, **3+2** | Una misura di cinque, in due battiti disuguali |
| **2+2+3**, **3+2+2**, **2+3+2** | Una misura di sette, in tre battiti disuguali |

Nelle misure di cinque e di sette sono i gruppi a stabilire quanti battiti ci sono, quindi **Battiti/misura** è bloccato. I BPM contano il battito da due parti; quello da tre dura una volta e mezza. In 7/8, per esempio, i BPM contano le semiminime.

Se cambi i battiti o la suddivisione, gli accenti tornano al solo primo tempo forte.

**Click** decide quali battiti suonano:

| Scelta | Che cosa senti |
|---|---|
| **Tutti i battiti** | Tutti |
| **Battiti 1 e 3** | Solo quei due. Compare con 4 battiti per misura |
| **Solo primo tempo** | Il primo battito di ogni misura |
| **Primo tempo ogni 2 battute**, **Primo tempo ogni 4 battute** | Un click, poi il tempo lo tieni tu |
| **Senza click** | Nessun battito. Quadrante e segni continuano |
| **Solo i controtempi** | Solo le parti tra un battito e l'altro. Il battito lo metti tu. Con **3:2** non ha effetto |

Due interruttori riguardano le suddivisioni:

- **Clic leggero sulle suddivisioni** aggiunge un click acuto e leggero su ogni parte dei battiti che suonano.
- **Mostra le suddivisioni sul quadrante** fa lampeggiare leggermente il quadrante su ogni parte.

### Schemi di accenti, seconda voce e battute mute

<img src="../../../landing-page/shots/it/metronome-more.webp" alt="Altre opzioni: schemi di accenti, seconda voce e battute mute" width="260">

Sono in fondo a **Opzioni click**, sotto **Altre opzioni (accenti, seconda voce, battute mute)**.

**Schema di accenti** imposta con un tocco i battiti per misura e i loro accenti. Poi puoi cambiare i singoli battiti dai segni. Gli schemi non valgono per le misure di cinque e di sette.

- **Controtempo (2 e 4)**: 4 battiti, forti il 2 e il 4.
- **Valzer**: 3 battiti, forte il primo.
- **6/8**: 6 battiti, forte il primo e mezzoforte il quarto.

**Seconda voce** aggiunge un suono più grave ogni 2, 3, 4, 5 o 7 battiti. Conta dall'inizio senza badare alla stanghetta, quindi in un metro diverso si sposta rispetto al primo tempo. Ogni 2 battiti su una misura di tre, per esempio, ritrova il primo tempo ogni due battute. Una fila di cerchietti sotto i segni mostra a che punto è.

**Battute mute** toglie il suono per battute intere, così verifichi se sei ancora a tempo quando ritorna. Quadrante e segni continuano: per una prova vera, non guardarli.

- **1 sì, 1 no**, **2 sì, 2 no**, **4 sì, 4 no** e **3 sì, 1 no** ripetono un ciclo fisso, che comincia dalle battute che suonano.
- Con le scelte casuali non sai quando arriva il silenzio. La prima battuta suona sempre.

| Casuali | Silenzio più lungo | Battute che suonano tra due silenzi |
|---|---|---|
| **Casuali, leggere** | 1 battuta | Almeno 3 |
| **Casuali, medie** | 2 battute | Almeno 2 |
| **Casuali, intense** | 3 battute | Almeno 1 |

### Conteggio iniziale

Ogni avvio è preceduto da un conteggio con un suono suo, e i numeri prendono sullo schermo il posto del tempo. In **Impostazioni**, sotto **Preferenze di studio**, **Conteggio iniziale** può essere **Nessuno**, **1 battuta** o **2 battute**; all'inizio è di una. Con 1 battito per misura il conteggio è sempre di quattro battiti, a meno che non sia disattivato.

### Preset

Il metronomo libero si apre ogni volta a 80 BPM con un battito per misura. Per conservare un'impostazione tocca il segnalibro in alto, dalle un nome e tocca **Salva attuale**. Tocca un preset per caricarlo.

Un preset contiene tempo, battiti, suddivisione, click, accenti, seconda voce e battute mute. I due interruttori delle suddivisioni non ne fanno parte e a ogni apertura sono disattivati.

Dal menu accanto a ogni preset puoi usare **Rinomina**, **Duplica** ed **Elimina**. **Esporta** mette tutti i tuoi preset in un file da mandare a un allievo o a un collega. **Importa** aggiunge ai tuoi quelli di un file del genere. I preset fanno parte anche del backup del diario.

### Impostazioni da provare

| Per studiare | Imposta |
|---|---|
| Jazz o funk, con il click solo sul 2 e sul 4 | **Controtempo (2 e 4)**, poi tocca una volta i segni 1 e 3 per renderli muti |
| Un tempo molto lento | **Sedicesimi** e **Clic leggero sulle suddivisioni** |
| Un 7/8 diviso in 2+2+3 | **2+2+3** e **Clic leggero sulle suddivisioni** |
| Tre contro due | **3:2** |
| L'emiolia in tre | **Valzer** e seconda voce **Ogni 2 battiti** |
| A non correre | **Primo tempo ogni 2 battute**, poi **Primo tempo ogni 4 battute** |
| Una pulsazione interna che tiene | 4 battiti e **3 sì, 1 no**, poi **Casuali, medie** |

### Il metronomo in modalità pratica

- Per battere il tempo tocca il quadrante. Il pulsante con i cursori, sotto il metronomo, apre **Opzioni click**.
- **Nota** è una scelta in più: la figura a cui si riferiscono i BPM, semplice o puntata. Viene registrata con il tempo e non cambia la velocità del click.
- Ogni sezione conserva le proprie impostazioni. La volta dopo riparte da tempo, battiti, suddivisione, accenti, seconda voce, battute mute e interruttori delle suddivisioni dell'ultimo risultato senza metodi di studio.
- **Click** vale solo per la sessione in corso. La successiva riparte da tutti i battiti, a meno che una [progressione del tempo](#progressione-del-tempo) non abbia portato la sezione a meno click.
- **Senza click** ferma il metronomo e toglie **Avvia** da quella sezione. Per riaverlo, apri **Opzioni click** e scegli un altro click.
- In **Impostazioni**, sotto **Preferenze di studio**, scegli se **Mostra le suddivisioni sul quadrante** e **Clic leggero sulle suddivisioni** sono attivi per le sezioni che non hanno ancora una scelta propria.

### Audio, notifiche e La di riferimento

L'altoparlante in cima al metronomo libero toglie il suono e lascia andare il quadrante. Lo schermo resta acceso finché il metronomo suona.

Il metronomo continua quando passi a un'altra app o spegni lo schermo. Una notifica permette di avviarlo, fermarlo e cambiare il tempo di 1 BPM. Se non vuoi quei pulsanti, disattiva **Comandi del metronomo nelle notifiche** nelle **Impostazioni**.

**Suona il La** produce un suono di riferimento a 440 Hz. Mentre suona il metronomo si ferma.

## Accordatore ed editor di ritmi

L'accordatore si apre dai pulsanti in cima a Oggi o dal menu con i tre puntini della modalità pratica, e inizia subito ad ascoltare. È cromatico e mostra di quanti cent sei calante o crescente. Il pulsante in alto a destra cambia il diapason, con quelli storici da 392 a 466 Hz e spazio per i tuoi. A ogni apertura riparte da La = 440 Hz.

L'editor di ritmi è nelle Impostazioni. Compone notazione ritmica da copiare e incollare in qualsiasi nota.

## Widget e notifiche

<img src="../../../landing-page/shots/it/widget.webp" alt="Il widget durante lo studio di una sezione" width="260">

Nelle Impostazioni tocca **Aggiungi il widget alla schermata Home**. Il widget elenca le attività di oggi e ti permette di studiarle e registrarle senza aprire l'app, una sezione alla volta, con metronomo e cronometro. Il widget chiede le stesse valutazioni della pagina di registrazione: la qualità sempre, la rilassatezza solo quando la [progressione del tempo](#progressione-del-tempo) dell'attività ne fissa un minimo. Un asterisco dopo il nome di una valutazione, come in **Qualità \***, indica che devi ancora darla. Per ciò che è da studiare a memoria c'è anche **A memoria**, acceso o spento.

Per segnare i [metodi di studio](#metodi-di-studio) tocca **Metodi** in alto e scegli quelli che hai usato nella sezione; **Indietro** torna allo studio. Se i metodi non ci stanno tutti, **Altri ›** mostra i successivi. Con almeno un metodo spuntato, sotto le valutazioni compaiono **Senza metodi** e **Con metodi**: indica come hai suonato il risultato che registri.

### Promemoria

Attiva **Promemoria attivi** nelle Impostazioni e tocca **Promemoria** subito sotto. Ricevi al massimo una notifica al giorno, all'ora e nei giorni che scegli. Il testo viene preparato quando suona, quindi non elenca mai qualcosa che hai già fatto.

In **Avvisami quando** decidi che cosa merita una notifica:

- **ci sono attività da fare** nomina fino a cinque attività di oggi ancora aperte. All'inizio è attivo.
- **non c'è nulla in programma** ti dice che oggi è vuoto. All'inizio è attivo. Nei giorni liberi e durante una pausa tace.
- **salto 3 giorni di studio previsti** riporta la data dell'ultimo studio e le due attività che hai saltato più volte di fila. All'inizio è disattivato. Anche questo tace durante una pausa. **Quanti di fila** cambia il numero.

Se nessuna di queste cose è vera, la notifica non arriva. **Avvia** apre la prima attività, **Tra un'ora** ripropone il promemoria con il testo aggiornato.

**Testo del messaggio** sostituisce la prima riga. Con **Aggiungi i giorni di continuità** l'ultima riga dice da quanti giorni di fila studi.

## Maestro AI

Maestro AI chiede a un modello linguistico di leggere una piccola parte del diario e di suggerire che cosa fare. È disattivato finché non lo attivi tu. Richiede una connessione a Internet e una tua chiave API di Google, di OpenRouter o di un server tuo che usa lo stesso formato di OpenAI. Il fornitore può addebitarti l'uso. Devi avere almeno 18 anni.

> **I servizi di intelligenza artificiale non fanno parte di Virtuoso.** Li gestiscono altre aziende. Richiedono internet e non sono in alcun modo garantiti: un modello, un prezzo, una quota gratuita o il servizio stesso possono cambiare o cessare in qualsiasi momento, senza preavviso. In quel caso le funzioni di Maestro AI che li usano smettono di funzionare, anche per sempre. Il resto dell'app non dipende da loro.

Non modifica mai il diario da solo. Ogni suggerimento aspetta un tuo tocco, e dopo il tocco il messaggio in basso offre **Disfai**.

### Collegarlo

1. Nelle Impostazioni, sotto **Parti dell'app**, attiva **Maestro AI: consigli di un modello di AI, con una tua chiave API**. Lo trovi anche al primo avvio. Poi tocca **Maestro AI** lì sotto, o aprilo da **Altro**.
2. Sotto **Chiavi API** tocca il fornitore di cui hai la chiave, **Google (Gemini)** o **OpenRouter**, e incollala. **Come ottenere una chiave** apre la pagina dove ne crei una. Imposta lì un limite di spesa: l'app può solo stimare quanto spendi.
3. Sotto **Testi**, **Fornitore** è già **Suggerito**: il modello lo sceglie l'app, che ne mostra il nome e il costo di una richiesta.
4. L'app elenca che cosa viene inviato e ti chiede di accettare.

Basta questo per cominciare. **Prova** controlla il collegamento con una breve richiesta.

La chiave si inserisce una volta sola e vale per tutto quello che quel fornitore fa. Resta cifrata su questo dispositivo e non entra mai in un backup, quindi su un telefono nuovo va incollata di nuovo. Si cambia o si rimuove toccando di nuovo il fornitore.

In **Che cosa deve sapere di te** puoi scrivere lo strumento, il livello, l'obiettivo a cui lavori e quanto tempo hai. Ogni richiesta ne tiene conto. Resta su questo dispositivo, fuori dai backup. Puoi anche cambiare il nome che Maestro AI ha sulle tue schermate.

Per un tuo server compila **Altro · Indirizzo**, e **Altro · Chiave API** se il server la chiede. L'indirizzo deve cominciare con `https://`. Il semplice `http://` funziona solo con l'indirizzo numerico di un dispositivo della tua rete, per esempio `http://192.168.1.20:11434/v1`. La chiave vale per quell'indirizzo: se cambi il server, la porta o `https`, la inserisci di nuovo.

I modelli di Anthropic e di OpenAI si usano attraverso OpenRouter. Se avevi collegato direttamente uno di questi due, la sua chiave viene cancellata e scegli un altro fornitore.

### I modelli

Per ogni lavoro scegli il **Fornitore**: **Suggerito**, oppure uno dei tuoi con un **Modello**. Solo il primo lavoro è obbligatorio. Gli altri stanno sotto **Altri modelli: spartiti, decisioni rapide, riserve**, che puoi lasciare chiuso.

| Lavoro | A che cosa serve | Se non scegli niente |
|---|---|---|
| **Testi** | consigli, piani, analisi, suggerimenti | **Suggerito** |
| **Spartiti** | legge le pagine di uno spartito | **Suggerito**; **Come per i testi** se non c'è niente da suggerire |
| **Decisioni rapide** | sceglie tra risposte già pronte | **Nessuna** |
| **Riserva dei testi** | subentra se un modello dei testi o degli spartiti dà errore | **Suggerito**, gratuito |
| **Riserva delle decisioni** | subentra se il modello delle decisioni rapide non risponde | **Suggerito**, gratuito |

Con **Suggerito** l'app sceglie da una sua classifica, costruita provando i modelli sulle richieste che invia davvero, dal migliore per qualità e prezzo. Guarda solo i fornitori di cui hai inserito la chiave, e passa a un altro solo dopo che ne hai accettato le condizioni: un collegamento sotto il modello dice quando un altro farebbe meglio.

**OpenRouter: modelli a pagamento**, e lo stesso per Google, è spento all'inizio per ogni lavoro. Finché è spento l'app suggerisce ed elenca solo modelli gratuiti. Accendilo dove accetti di pagare. Puoi sempre scrivere il nome di qualsiasi modello.

La finestra del modello ne elenca alcuni, ognuno con il prezzo e, per Google, le richieste gratuite al giorno. Sotto c'è la data in cui quei dati sono stati verificati. Puoi anche scegliere dall'elenco che la tua chiave mette a disposizione.

Quando scegli un fornitore a cui non hai ancora dato il consenso, **Prova** te lo chiede. Senza consenso quel lavoro resta **Da collegare** e non riceve niente.

Il modello per gli spartiti deve leggere le immagini. Una riserva riceve ciò che avrebbe ricevuto il primo, quando il primo dà un errore o ha esaurito la quota, e la sua richiesta conta tra quelle del giorno. La riserva suggerita è sempre un modello gratuito, anche dove hai acceso quelli a pagamento. Per una riserva a pagamento scegli tu fornitore e modello. **Riserva delle decisioni** compare quando hai scelto un modello per le decisioni rapide. Entrambe le riserve si possono mettere su **Nessuna**.

### Spesa

**Spesa** mostra i dollari del mese rispetto al **Tetto mensile in dollari**, che all'inizio è 2. Virtuoso somma quello che OpenRouter dichiara per ogni richiesta. Per Google lo calcola dal listino, e solo per i lavori in cui hai acceso i modelli a pagamento.

Quando una richiesta porterebbe il mese oltre l'80% del tetto, l'app mostra il costo stimato e chiede prima di inviarla. **Invia comunque** la invia, anche oltre il tetto. Niente che costi va oltre l'80% da solo.

Sono stime e possono essere sbagliate. Controlla quanto hai davvero usato e pagato nelle pagine del tuo fornitore, collegate sotto le cifre.

### Decisioni rapide

Un modello per le decisioni rapide non scrive niente: riceve una domanda con le risposte possibili e dice quanto è probabile ciascuna. Per questo risponde in un attimo e costa pochissimo. Ne offrono Google e OpenRouter.

Con un modello scelto qui:

- mentre scrivi un compito, **Riconosci i materiali** cerca di che cosa parla anche quando le parole non sono quelle del titolo, per esempio "la ballata di Chopin" per una *Ballade*. Ti propone materiali e sezioni: li colleghi con un tocco;
- **Racconta com'è andata** compila i risultati quasi subito. Il testo che hai scritto resta nelle note;
- **Proponi attività** prepara così i compiti più chiari, senza una spiegazione scritta;
- i **Suggerimenti da un testo** partono già dai materiali giusti.

Quando non è sicuro, o non risponde, la richiesta passa al modello dei testi. Lo stesso vale se non ne scegli nessuno: tutto funziona lo stesso. Le decisioni rapide non contano tra le richieste del giorno, e sono al massimo 50.

### Come si comporta

Nelle impostazioni di Maestro AI, **Come si comporta** apre una pagina con tutto quello che puoi scegliere, in una sezione chiusa per ogni cosa che fa. L'app impone quello che può controllare: un tipo di consiglio spento non può essere proposto, e un elenco spento non compare. Il resto è una richiesta al modello, che può non seguirla. Quello che riguarda lezioni ed esibizioni non c'è finché quella parte dell'app è spenta.

- **Ogni risposta**: il **Tono** (all'inizio diretto), la **Lunghezza** e se mostrare il **Commento iniziale** di consigli e analisi.
- **Consigli per oggi**: se guardare esibizioni, compiti e attività saltate, e cosa può proporre. Poi quante proposte al massimo (5), di quanto un tempo può superare il tuo migliore pulito (+10%) e con quale rilassamento non ti chiede di andare più veloce (2). Scegli quanti metodi insieme e quanti materiali in più (2), la priorità e da dove parte la sessione. Con **Dal riscaldamento**, finché oggi è aperta una tecnica o un esercizio, solo da lì può farti cominciare.
- **Giorni di lezione**: ogni ora di lezione in orario può togliere da 15 a 60 minuti alla giornata. In quel giorno non aggiunge nulla, non allunga nessuna attività e può suggerire di rimandarne una. All'inizio è su **Nessuna differenza**.
- **Analisi delle sessioni**: quali elenchi scrivere e quanti punti ciascuno (5), cosa guardare soprattutto, e dopo quante sessioni un tempo è fermo (6). Quel numero vale anche per l'**Avviso «tempo fermo» mentre studi**, che puoi spegnere. **Legge le lezioni svolte**, spento all'inizio, invia le lezioni registrate nei giorni letti: data, durata e, se le note possono essere inviate, le note. Mai il nome del docente.
- **Analisi delle routine**: con **Una routine funziona se fatta almeno al**, l'app calcola la quota di attività in programma che hai fatto (una iniziata vale metà) e la mostra sopra l'analisi. Da quella quota in su non propone modifiche. Scegli anche cosa può proporre di cambiare e cosa viene prima.
- **Compiti, domande, spartiti**: in quanti giorni va un compito che non lo dice, se consigliare brani nuovi senza che tu lo chieda (spento) e quanto sono lunghe le sezioni lette da uno spartito.
- **Su di te**: alcune domande, ognuna con una risposta di al massimo 200 caratteri: il tuo obiettivo, cosa ti riesce difficile, cosa non deve proporre e così via. Vanno con le tue richieste, come **Che cosa deve sapere di te**. Non mettere nomi.

**Ripristina i valori iniziali** rimette ogni scelta com'era e cancella le risposte; il messaggio in basso permette di disfare. Queste scelte restano su questo dispositivo, fuori dai backup. Dopo averne cambiata una, chiedere di nuovo dà una risposta nuova invece di dire che non è cambiato nulla.

### Che cosa viene inviato

Al modello delle decisioni rapide arrivano solo i nomi di materiali, autori, sezioni e metodi, e il testo del compito o quello che hai scritto tu.

Una richiesta al modello dei testi, a quello degli spartiti o alla riserva dei testi contiene sempre i nomi di materie, materiali, sezioni, metodi, tecniche, raccolte, attività, serie e routine, insieme a tempi, valutazioni, minuti, date, data della prossima lezione, tipo e programma delle esibizioni in arrivo con le sezioni ancora indietro. Quando serve a un'analisi, dice quali attività erano previste, fatte o saltate. Dice anche quali materiali hanno una domanda per il maestro ancora aperta, senza la domanda. Parte sempre anche quello che hai scritto in **Che cosa deve sapere di te**. Il testo di un compito viene inviato quando ne chiedi suggerimenti, e così il testo che scrivi tu. Le pagine di uno spartito vengono inviate quando le fai leggere. Se lo scegli in [Come si comporta](#come-si-comporta), partono anche le ore di lezione di un giorno e le lezioni svolte, mai con il nome del docente.

Le note, gli altri compiti, le domande e le risposte del maestro vengono inviati solo se attivi **Anche note, compiti e risposte del maestro**. Il tuo nome, i nomi dei maestri, il nome e il luogo di un'esibizione e le registrazioni non vengono mai inviati. Se scrivi il nome di qualcuno in un titolo o in un compito, parte con quel testo. Fino alla versione 0.11.3 una routine creata da un'esibizione ne prendeva il nome. Finché segue l'esibizione, al posto di quel nome viene inviato solo il tipo. Se hai eliminato l'esibizione, la routine, i suoi gruppi e le loro attività possono avere ancora quel nome, che viene inviato come ogni altro titolo: cambialo nella routine e nei suoi gruppi.

Se accendi [Cerca online](#cercare-online), le parole cercate vanno a IMSLP e a Wikipedia, e alla ricerca web del fornitore dove permetti i modelli a pagamento. Il modello ha l'istruzione di cercare solo brani, autori, interpreti e termini musicali, senza niente che ti riguardi.

Questa versione può inviare più cose delle precedenti, quindi al primo uso ti chiede di nuovo il consenso.

**Revoca il consenso** ferma subito tutto, per ogni fornitore, e conserva le chiavi.

### Consigli per oggi

<img src="../../../landing-page/shots/it/maestro-advice.webp" alt="Consigli per oggi: da che cosa cominciare, quanto tempo dedicargli e una domanda per il maestro, ognuno con i suoi pulsanti" width="260">

In Oggi tocca le tre stelline, a destra del metronomo e dell'accordatore. Il pulsante c'è finché Maestro AI è attivo. Un punto sopra significa che ci sono consigli da leggere. Maestro AI legge le attività ancora aperte e quello che ci hai fatto di recente. Può suggerire da quale cominciare, un metodo di studio, più o meno minuti, un tempo per oggi, qualche minuto su qualcosa che non è in programma, o una domanda per il maestro. I numeri sotto ogni consiglio vengono dal tuo diario.

Quando non resta niente da fare e hai registrato almeno una sessione, lo stesso pulsante apre l'**Analisi di oggi**: confronta la giornata con quello che era previsto e con le volte precedenti. Se oggi non hai né attività aperte né sessioni, porta alla pagina di Maestro AI.

Sotto i consigli, in **Com'è la giornata di oggi?** puoi scrivere una riga come "Ho solo 30 minuti" o "mani rigide". Tocca **Chiedi di nuovo** e i consigli ne tengono conto. In questo caso può anche suggerire **Sposta a domani** per un'attività.

**Aggiungi** applica il consiglio solo all'attività di oggi. **No** lo toglie, e per due settimane non torna. Per chiedere di una sola attività, apri il suo menu e scegli **Chiedi a Maestro AI**.

Quando il tempo di un'attività non sale da cinque sessioni (il numero puoi sceglierlo) ed è ancora sotto l'obiettivo, la modalità pratica te lo dice, con un pulsante per chiedere a Maestro AI. Il calcolo lo fa l'app da sola: non viene inviato niente finché non tocchi.

### Suggerimenti da un testo

<img src="../../../landing-page/shots/it/maestro-text.webp" alt="La pagina con il testo, i tipi di cose che può suggerire e che cosa può fare con ciò che hai già" width="260">

Tocca le tre stelline in cima al Piano di studio o alla Libreria. Scrivi che cosa vuoi studiare o incolla quello che ha chiesto il maestro. Se i compiti ti sono arrivati in un messaggio, condividi il testo dall'altra app e scegli Virtuoso: si apre questa pagina, già con il testo. Virtuoso compare in quell'elenco solo se Maestro AI è attivo.

Tocca **Che cosa può suggerire e modificare** per mettere dei limiti. Sotto **Che cosa può suggerire** spunta quello che vuoi: **Materiali**, **Attività singole**, **Serie ricorrenti**, **Routine** ed **Esibizioni**. All'inizio sono spuntati tutti. Poi scegli **Che cosa può fare con ciò che hai già**:

| Scelta | Che cosa fa |
|---|---|
| **Creare e modificare** | Suggerisce cose nuove o modifiche a ciò che c'è. È la scelta iniziale |
| **Solo creare** | Lascia com'è tutto quello che hai |
| **Solo modificare** | Non crea niente di nuovo |
| **Solo materiali esistenti** | Pianifica solo con i materiali già in libreria, senza toccarli |

<img src="../../../landing-page/shots/it/maestro-changes.webp" alt="Una modifica a un brano con il tempo prima e dopo, e sotto un brano nuovo" width="260">

Tocca **Analizza**. Ogni suggerimento dice se è una novità o una modifica. Una modifica elenca ogni campo che tocca, con **Prima** e **Dopo**, oppure **Aggiunto** e **Tolto**. Non toglie mai una sezione da un materiale.

- **Salva** lo salva così com'è.
- **Modifica** lo apre nel solito editor, già compilato. Non viene salvato niente finché non salvi lì.
- **Scarta** lo lascia fuori, insieme a ciò che senza di esso non può stare.
- **Salva tutto** salva quello che resta.

Un'attività su un brano nuovo aspetta che il brano sia salvato. Se nel diario è cambiato qualcosa dopo l'analisi, il suggerimento lo dice e non si può salvare. **Analizza di nuovo** ricomincia con il testo e le scelte del momento, e sostituisce i suggerimenti.

Quando hai salvato o scartato l'ultimo suggerimento, il testo e la risposta lasciano la pagina, che torna vuota. **Togli da questa pagina** lo fa subito. Ritrovi tutto nello [storico](#lo-storico).

Quello che salvi a partire da un compito conta come pianificato per quel compito.

### Fare una domanda

Nella pagina di **Maestro AI** tocca **Fai una domanda** e scrivi: "Come va la Ballata?", "Che cosa ho in programma domani?", "In che tonalità è questo notturno?". Per rispondere Maestro AI può leggere le sessioni di un materiale o di un'esibizione, guardare che cosa è pianificato in certi giorni e cercare nella tua libreria. Legge soltanto.

Sotto la risposta trovi le **Pagine lette**, se ha cercato online. Se gli chiedi di aggiungere o pianificare qualcosa, trovi anche i suggerimenti, da salvare come quelli [da un testo](#suggerimenti-da-un-testo). Una risposta senza suggerimenti resta lì finché non fai un'altra domanda o tocchi **Togli da questa pagina**. Ogni domanda è a sé: Maestro AI non ricorda la precedente.

### Lo storico

**Storico**, nella pagina di **Maestro AI** e sotto le domande e i testi, raccoglie in un solo elenco tutto quello che hai chiesto: domande, testi, consigli, analisi e attività dai compiti, con le risposte e i suggerimenti. È lo stesso anche se cambi fornitore, modello o chiave. Ogni suggerimento dice se lo hai già usato o scartato.

Da qui puoi usare di nuovo un suggerimento quando vuoi, anche dopo mesi:

- **Salva**, o **Salva di nuovo** se lo avevi già usato, lo applica al diario com'è oggi. Le date passate ripartono da oggi, e una modifica tocca solo i campi che aveva cambiato.
- **Modifica** lo apre prima nel suo editor.
- Un consiglio su un'attività vale per quella di oggi sullo stesso materiale; se non c'è, ne crea una.
- **Proponi di nuovo** rimette accanto al compito le attività che avevi rifiutato.
- **Riusa questo testo** riporta le tue parole nella pagina da cui erano partite.

Se una cosa è già nel diario il suggerimento lo dice: non serve salvarlo, ma **Modifica** apre quello che c'è. Se invece non c'è più, non si può riusare. Un'esibizione con la data passata va aperta con **Modifica** per darle un altro giorno.

Lo storico tiene le ultime 500 risposte degli ultimi due anni, su questo dispositivo e fuori dai backup. Il cestino ne elimina una, **Elimina lo storico** tutte. Si svuota anche quando importi un backup, perché i suggerimenti parlano del diario che c'era prima. Non contiene le pagine degli spartiti né le sessioni raccontate. Di una risposta che viene dalla ricerca di Google resta il testo, senza i link.

### Cercare online

**Cerca online** è spento all'inizio. Lo accendi nella pagina della domanda, in quella dei suggerimenti o nelle impostazioni di Maestro AI. Vale per le domande, i suggerimenti da un testo, le attività dai compiti e la lettura di uno spartito, mai per le richieste automatiche.

- Cerca i brani su IMSLP e su Wikipedia, per trovare titolo, numero di catalogo, tonalità e movimenti. È gratuito.
- Se nella domanda o nel testo scrivi il link di una pagina, per esempio il programma di un esame, il telefono la apre e Maestro AI la legge. Deve cominciare con `https://` ed essere una pagina web: un PDF non va bene, copiane il testo.
- Dove hai acceso i modelli a pagamento cerca anche nel resto del web. Questa ricerca ha un costo in più, che decide il fornitore.

Prima di suggerire un brano nuovo, il modello deve cercarlo. Può comunque non trovarlo o confonderlo con un altro: apri le pagine lette e controlla. I server tuoi e i modelli Gemini più vecchi non cercano niente, e rispondono con quello che sanno.

### Leggere uno spartito

Nella pagina di un materiale nuovo, o di uno che modifichi, **Leggi lo spartito** la compila a partire dalle pagine. **Scatta una foto** aggiunge una pagina alla volta. **Foto o PDF** apre dei file, anche più d'uno insieme. Metti le pagine in ordine, cominciando da quella con il titolo; la croce sotto una pagina la toglie. Su Android 8 scatta tenendo il telefono in verticale. Poi tocca **Compila dallo spartito**. Potrebbero volerci molti minuti.

Maestro AI cerca il titolo, il compositore, il numero di catalogo, il tipo di materiale, l'indicazione di metronomo se è stampata, e quali tecniche della materia servono per il brano. Lo divide anche in sezioni, ognuna con il nome, la prima e l'ultima battuta e un tempo proprio se lo spartito lo indica. Decide dove tagliare da quello che vede sulla pagina: movimenti, lettere di richiamo, doppie stanghette, cambi di tempo o di tonalità, temi che ritornano.

Vengono riempiti solo i campi vuoti. In un materiale che ha già delle sezioni, quelle senza battute le ricevono, e se ne aggiungono di nuove dove mancano delle battute. Non viene salvato niente finché non tocchi il pulsante in basso.

Prima di salvare controlla le battute, soprattutto dove lo spartito non ne stampa i numeri: un modello può contarle male, e ogni sezione mostra le sue accanto al nome. Quello che non è riuscito a leggere bene è scritto sotto **Leggi lo spartito**.

Una lettura prende al massimo 20 pagine, e di un PDF più lungo solo le prime. Per un brano a metà di un volume usa le foto delle sue pagine. Serve un modello che legga le immagini. Le pagine arrivano al fornitore senza il luogo e la data che una foto porta con sé, e l'app non le conserva. Molte edizioni sono protette dal diritto d'autore: verifica di poterle inviare.

### Analisi delle sessioni

**Analisi con Maestro AI** sta in cima alla scheda **Analisi** di un materiale, e nella pagina **Riepilogo** sotto i due numeri. Legge le sessioni registrate su quel materiale, o nei giorni del riepilogo, e risponde con poche righe su come è andato il lavoro, **Che cosa va bene**, **Dove sei fermo** e **Che cosa provare**. Ogni punto dice di quale materiale o sezione parla, con i numeri del tuo diario. L'analisi resta salvata: riaprirla non costa una richiesta finché non tocchi **Chiedi di nuovo**.

Sotto ogni cosa da provare, **Trasforma in attività** la porta nei [suggerimenti da un testo](#suggerimenti-da-un-testo), e **Chiedi al maestro** apre una domanda già scritta con quelle parole. In fondo possono esserci fino a tre domande per il maestro. Se vuoi correggile, poi tocca **Chiedi** per tenerne una per la lezione.

Lo stesso collegamento sta in **Prepara la lezione**, per quello che hai studiato dall'ultima, e in **Progressi**, per i giorni scelti lì o per le ultime dodici settimane. Nella pagina di un'esibizione in arrivo si chiama **Che cosa studiare prima** e guarda i brani del programma.

Nella pagina di **Maestro AI**, **Analisi delle sessioni** legge gli ultimi 30 giorni. Prima di toccare **Chiedi** puoi cambiare i **Giorni da analizzare**, da 1 a 365, e scegliere se guardare **Anche le attività saltate**, che all'inizio è acceso: così l'analisi confronta quello che era previsto con quello che hai fatto. Le tue scelte restano per la volta dopo.

Nel Piano di studio, sotto ogni routine, **Questa routine funziona?** confronta le attività previste nelle ultime dodici settimane con quelle fatte, cominciate e saltate, e cerca che cosa hanno in comune quelle saltate: un giorno, un brano, troppi minuti. Se serve, sotto **Che cosa provare** trovi delle modifiche alla routine. **Prepara la modifica** ne porta una nei [suggerimenti da un testo](#suggerimenti-da-un-testo): tocca **Analizza**, controlla prima e dopo, e salva. Lì **Routine** deve essere spuntato tra le cose che può suggerire, e le modifiche permesse.

I giorni liberi e quelli delle esibizioni non contano come saltati. Un'attività rimandata conta come saltata nel suo giorno e come prevista in quello nuovo.

Se le sessioni sono troppe per una sola richiesta, vengono inviate solo le più recenti. Le note partono con loro solo se lo permetti.

### Raccontare una sessione

Nella pagina in cui registri una sessione, **Racconta com'è andata** accetta poche parole, scritte o dettate con la tastiera: "Primo tema a 76 ma con le mani rigide". **Compila i risultati** riporta quello che hai detto: tempi, valutazioni, metodi, minuti e note. Ciò che non hai detto resta com'era. Controlla la pagina, completala e salvala come al solito.

### La sua pagina

**Maestro AI** si trova anche in **Altro**, o nella barra laterale su un tablet. La pagina raccoglie tutto: i consigli per oggi, le domande, i suggerimenti da un testo, la lettura di uno spartito, l'analisi degli ultimi giorni, le attività dai compiti e lo storico. L'ingranaggio in alto apre le impostazioni. Se il collegamento ha un problema, la pagina lo dice sotto il titolo, e un messaggio sulla chiave, sul modello o sui limiti porta sotto di sé il link alle impostazioni.

### Attività per tutti i compiti

In **Compiti da pianificare**, **Proponi attività** prepara giorni, minuti e tempo per ogni compito senza attività. Se serve cambia i giorni o i materiali, poi crea le attività. Per un brano che non hai in libreria, **Manca in libreria? Suggerimenti dal testo** apre la pagina che può aggiungerlo.

### Limiti e richieste automatiche

Mentre aspetta una risposta, le stelline del pulsante che hai toccato brillano, un riflesso ne percorre il bordo, e i margini dello schermo si illuminano. Se sul telefono hai tolto le animazioni, le luci restano ferme. L'attesa è di 2 minuti: la cambi in **Secondi di attesa per una risposta**, da 30 a 600. Le pagine di uno spartito potrebbero richiedere molti minuti, e lì l'app aspetta di più. Se la risposta non arriva, o la richiesta fallisce, un messaggio in basso dice perché.

**Uso di oggi** mostra quante richieste hai fatto. Il limite è di 10 al giorno, di cui 4 automatiche, e puoi cambiarli entrambi. Se l'app non riesce a usare una risposta, la chiede un'altra volta, e questa conta come una seconda richiesta. Quando cerca qualcosa prima di rispondere, nel diario oppure online, una risposta può richiedere fino a 5 richieste.

Due interruttori fanno lavorare Maestro AI senza un tocco, mentre l'app è aperta: **Prepara da solo i consigli per oggi** e **Proponi da solo le attività dopo una lezione**. All'inizio sono spenti, e preparano soltanto qualcosa da guardare.

Le risposte sono scritte da un modello di AI e possono essere sbagliate. Per dolori o infortuni parla con il maestro o con un medico.

## Impostazioni, backup e aggiornamenti

Apri **Altro**, poi **Impostazioni**. Queste sono le voci che ti serviranno più spesso:

- **Tema**, lingua e nome. **Tema del widget** è a parte: l'app può essere scura e il widget chiaro, o viceversa. All'inizio sono chiari tutti e due.
- **Promemoria attivi**: vedi [promemoria](#promemoria).
- **Giorni liberi**: le festività che non contano come saltate. Vedi [giorni liberi](#giorni-liberi).
- **Primo giorno della settimana**: il giorno da cui parte la settimana nei calendari, nella scelta dei giorni e nei totali settimanali.
- **Conteggio iniziale**, **Mostra le suddivisioni sul quadrante**, **Clic leggero sulle suddivisioni** e **Comandi del metronomo nelle notifiche**: vedi [Metronomo](#metronomo).
- **Parti dell'app**: nasconde esibizioni, lezioni o studio a memoria. I dati restano.

**Avanzate**, in fondo a **Preferenze di studio**, raccoglie le impostazioni che cambiano i conteggi:

- **Avviso attività saltate**: dopo quanti salti si accende ogni puntino. Vedi [attività saltate](#attività-saltate).
- **Giorno di grazia per la continuità**: se **Continuità** resiste a un solo giorno saltato.
- **Riporta non completate (giorni)**: quanti giorni passati copre **Non completate**.
- **Recupero tardivo (giorni)**: fino a quanti giorni prima puoi registrare una sessione non pianificata.

### Fare un backup del diario

Il diario sta su questo dispositivo e non ne esiste un'altra copia, quindi ogni tanto esporta un backup e conserva il file altrove.

Se nel telefono è attivo il backup di Google, Android può conservare una copia del diario nel tuo account e rimetterla quando reinstalli l'app. Non è garantito: esporta comunque un backup ogni tanto.

- **Esporta backup dei dati** crea un file con tutto il diario. Le registrazioni audio non sono incluse, qui come nella copia di Google: quelle che vuoi tenere, [condividile](#condividere-una-registrazione) una per una.
- **Importa backup** sostituisce tutto ciò che è sul dispositivo con il contenuto del file. Se c'è qualcosa da conservare, esporta prima un backup.
- **Esporta file CSV** produce tabelle per un foglio di calcolo.

Per passare a un telefono nuovo, esporta un backup su quello vecchio e importalo al primo avvio su quello nuovo.

### Aggiornare l'app

Quando esce una nuova versione, l'app te lo dice all'avvio. **Scarica** apre il file nel browser. Installalo sopra l'app e il diario resta com'è. Puoi anche ignorare quella versione, disattivare il controllo o usare **Cerca ora** nelle Impostazioni.

### Eliminare tutto

**Elimina tutti i dati** cancella diario e registrazioni dopo che hai digitato DELETE. L'operazione non si può annullare.

### Dati di esempio

Per vedere l'app con un diario pieno tocca **Informazioni su Virtuoso** in fondo alle Impostazioni, poi **Carica dati di esempio…**. L'esempio sostituisce tutto quello che hai, registrazioni comprese, quindi l'app chiede conferma due volte e propone di esportare prima un backup.

## Domande frequenti

**Serve una connessione a Internet?** Per cercare gli aggiornamenti e scaricarli, e per [Maestro AI](#maestro-ai) se lo attivi. Tutto il resto funziona senza rete.

**L'app invia i miei dati da qualche parte?** No, a meno che tu non colleghi [Maestro AI](#maestro-ai). In quel caso la parte del diario indicata lì va al fornitore che hai scelto, e le parole cercate vanno ai siti di [Cerca online](#cercare-online) se lo accendi.

**Ho segnato un'attività come fatta per sbaglio.** Tocca di nuovo il cerchio e scegli **Riapri**. Così si eliminano le sessioni registrate per quell'attività, perciò l'app chiede prima conferma.

**Perché un'attività non mostra il tempo?** Il materiale o la sezione non ha un tempo obiettivo, oppure è un materiale di teoria.

**Posso nascondere lezioni o esibizioni?** Sì, nelle Impostazioni, sotto **Parti dell'app**.

**Ho trovato un problema.** Segnalalo su [GitHub](https://github.com/giulioleuci/virtuoso-practice-journal/issues), con la versione indicata in **Informazioni su Virtuoso** nelle Impostazioni.
