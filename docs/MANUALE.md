# Manuale di Loop Pilot (per principianti)

## 📖 Manuali

- **Manuale in italiano** (questa pagina): https://github.com/marconimtek/fm1-live/blob/main/docs/MANUALE.md
- **English manual**: https://github.com/marconimtek/fm1-live#readme
- **Scarica l'app (APK)**: https://github.com/marconimtek/fm1-live/releases/latest/download/fm1-live.apk

Loop Pilot (prima si chiamava FM-1 Live) trasforma il tuo telefono Android nel pannello da palco del synth **M-VAVE FM-1**:

- vedi lo schermo del synth in grande, a tutto schermo oppure accanto ai comandi;
- tieni la scaletta dei brani, da salvare e caricare;
- hai **4 pagine di comandi per il live**: Play, mute, sezioni A-D, solo, fill, tap tempo, REC, annulla, 27 effetti, volumi e **tutte le regolazioni dei suoni** (filtro, LFO, inviluppo, effetti, arpeggiatore…);
- una pagina **Suono** che disegna l'audio dell'FM-1 (forma d'onda, spettro, oscilloscopio) e uno **spettacolo di luci** che segue la musica;
- installa da sola il firmware sull'FM-1. Funziona senza internet.

> **Versione beta.** L'app è gratuita e non ufficiale. Prova tutto a casa prima di usarla dal vivo.

**Scarica l'app:** [fm1-live.apk](https://github.com/marconimtek/fm1-live/releases/latest/download/fm1-live.apk)

---

## Parole da conoscere

| Parola | Cosa vuol dire |
| --- | --- |
| **APK** | Il file che installa un'app su Android, come un "installatore". |
| **OTG** | Un piccolo adattatore (o cavo) che permette al telefono di collegarsi a un apparecchio USB, come una chiavetta o l'FM-1. |
| **Firmware** | Il "programma interno" dell'FM-1. Si può cambiare, come si aggiorna un telefono. |
| **SLOOP** | Un firmware gratuito per l'FM-1 che lo trasforma in una groovebox a 4 tracce (3 synth e 1 batteria). |
| **SLOOP Big Screen** | Una versione di SLOOP che invia anche l'immagine dello schermo via USB. È già dentro l'app, che la installa per te. |
| **Traccia** | Una delle 4 "parti" che suonano insieme: T1, T2, T3 e DRUM (la batteria). |
| **Mute** | Silenziare una traccia senza fermare la musica. |
| **Sezione (A, B, C, D)** | Un pezzo del brano salvato sull'FM-1, per esempio strofa (A), ritornello (B), ponte (C), finale (D). |
| **Scaletta** | L'elenco dei brani della serata, nell'ordine in cui li suoni. |

---

## Prima volta: 5 passi

1. **Installa l'app** (vedi sotto).
2. **Collega l'FM-1** al telefono con il cavo OTG.
3. **Tocca OK** quando Android chiede il permesso USB.
4. **Installa il firmware, una volta sola:** **⋯ → Installa firmware SLOOP + Big Screen** (circa 3 minuti, vedi sotto).
5. **Premi PLAY** nell'app: se l'FM-1 parte, è tutto a posto.

---

## Cosa serve

| Cosa | Perché |
| --- | --- |
| Telefono o tablet Android 5.0 o più recente | Per far girare l'app. Quasi tutti i telefoni degli ultimi 10 anni vanno bene. |
| Adattatore o cavo OTG | Per collegare il telefono all'FM-1. Il cavo deve portare **dati**, non solo ricarica. |
| M-VAVE FM-1 | Qualsiasi FM-1. L'app installa da sola il firmware che serve (SLOOP + FM-1 Big Screen): non devi scaricare altro. |

Hai già SLOOP 2.7 o più recente? Pulsanti live e scaletta funzionano subito; Big Screen serve solo per vedere lo schermo sul telefono.

---

## Installare l'app

1. Dal **telefono**, apri questo link: [fm1-live.apk](https://github.com/marconimtek/fm1-live/releases/latest/download/fm1-live.apk). Il file si scarica.
2. Tocca il file scaricato (lo trovi nelle notifiche o nella cartella **Download**).
3. Android ti avvisa che l'app non viene dal Play Store. Tocca **Impostazioni**, attiva **Consenti da questa fonte**, torna indietro e tocca **Installa**.
4. Se compare **Play Protect**, tocca **Installa comunque**. È normale per le app che non stanno sul Play Store.
5. Trovi l'icona **Loop Pilot** tra le tue app. La prima volta che la apri (Android 8 o più recente), l'app chiede se mettere l'icona nella schermata principale: tocca **Sì** e poi **Aggiungi**.

**Aggiornamenti:** riapri lo stesso link e installa sopra. La tua scaletta resta.

---

## Collegare l'FM-1

![Telefono collegato all'FM-1 con adattatore OTG e cavo USB dati](cavo.png)

1. Accendi l'FM-1.
2. Infila l'adattatore OTG nel telefono e collega il cavo USB dall'adattatore all'FM-1.
3. Android chiede se aprire **Loop Pilot** e se consentire l'accesso USB: tocca **OK**. Spunta **"Usa sempre"** così non te lo chiede più.
4. Se non succede niente, apri l'app e tocca **Collega**.

**Consiglio:** collega direttamente, oppure usa un hub USB **senza** alimentatore. Con un hub alimentato molti telefoni si mettono in carica e non vedono più l'FM-1.

---

## Installare il firmware (una volta sola, a casa)

L'app contiene già il firmware **SLOOP + FM-1 Big Screen**: non serve il computer.

1. Collega l'FM-1 e controlla che il telefono sia carico.
2. Consigliato: fai prima un backup completo (vedi "Backup completo" più sotto).
3. Tocca **⋯ → Installa firmware SLOOP + Big Screen**, poi **Sì** due volte.
4. Aspetta circa 3 minuti. L'FM-1 si riavvia da solo. Se Android chiede di nuovo il permesso USB, tocca **OK**.
5. Quando compare **Fatto**, lo schermo appare nell'app.

Progetti, suoni e campioni restano. **Non staccare il cavo** durante la scrittura.

- **Si è fermato a metà?** Stacca e riattacca il cavo e scegli di nuovo **Installa firmware**: riprende da dove si era fermato.
- **L'FM-1 non avvia più SLOOP?** Tieni premuto **OCT−** mentre lo accendi (recupero USB di SLOOP), poi installa di nuovo.
- Hai un tuo file `.fwsc`? Usa **⋯ → Installa firmware da file (.fwsc)**. L'app accetta solo pacchetti SLOOP e li controlla prima di scrivere.

---

## La schermata, zona per zona

![La schermata di Loop Pilot con le zone numerate da 1 a 7](schermata.png)

L'app si usa con il telefono **in orizzontale**. La figura mostra la **Pagina 1**: a sinistra lo schermo dell'FM-1, a destra i comandi. Nella versione nuova la barra in alto ha più pulsanti (vedi "La barra in alto" qui sotto).

*Illustrazione: il contenuto dello schermo dell'FM-1 è di esempio.*

| N. | Zona | A cosa serve |
| --- | --- | --- |
| 1 | Schermo live | La copia dello schermo dell'FM-1, in tempo reale (serve Big Screen). |
| 2 | Colore e Collega | **Colore** cambia i pixel: Ambra, Bianco, Verde o Colori originali. **Collega** riprova il collegamento. A sinistra vedi la versione di SLOOP e il tempo (BPM). |
| 3 | Scaletta | I tuoi brani, in ordine. Tocca un brano per sceglierlo: diventa arancione. |
| 4 | Pulsanti della scaletta | **Salva da FM-1**, **Carica su FM-1**, **▲ ▼** per spostare, **⋯** per altre opzioni. |
| 5 | Play / Stop | Fa partire o ferma la musica. Diventa rosso mentre suona. |
| 6 | Mute | T1, T2, T3, DRUM. Rosso con scritta MUTE = traccia silenziata. Tocca di nuovo per riattivarla. |
| 7 | Sezioni A-D | Arancione = la sezione che suona ora. Lettera arancione con ⏵ = partirà alla prossima battuta. Grigio scuro = sezione vuota. |

### La barra in alto

| Pulsante | A cosa serve |
| --- | --- |
| **4 riquadri delle pagine** (1 BASE, 2 ESIBIZIONE, 3 EFFETTI, 4 SUONI) | Ogni riquadro piccolo mostra cosa c'è in quella pagina. Tocca un riquadro e quella pagina si apre in grande. Il riquadro arancione è la pagina dove sei. |
| **Schermo** | Mostra lo schermo dell'FM-1 **grande, su tutto il telefono**. Per tornare indietro tocca **Live ▶** (in alto a destra) oppure tocca lo schermo. |
| **Suono** | Apre la pagina Suono e Luci (vedi più sotto). |
| **Colore** | Ambra, Bianco, Verde oppure **Colori** (gli stessi colori dell'FM-1 con SLOOP). |
| **Collega** | Riprova il collegamento. |

L'app si ricorda la tua scelta: la volta dopo si apre nello stesso modo.

---

## Usare la scaletta

**Cos'è un brano salvato?** È una "fotografia" dell'FM-1 in quel momento: le sezioni A-D, l'ordine della song, i suoni e le impostazioni. Non contiene i campioni audio caricati da te (USR1-USR4), perché richiederebbero troppo tempo.

### Salvare un brano (a casa)
1. Prepara il brano sull'FM-1 come vuoi suonarlo.
2. Nell'app tocca **Salva da FM-1** → **Nuovo brano**.
3. Scrivi un nome (per esempio "Apertura") e tocca **Salva**. Ci vogliono pochi secondi e la musica non si ferma.

### Caricare un brano (sul palco)
1. Tocca il brano nella scaletta.
2. Tocca **Carica su FM-1**.
3. L'app chiede **"Sei sicuro?"**. Tocca **Sì**: la musica si ferma e il brano viene scritto sull'FM-1.
4. Premi **PLAY**.

### Altre cose utili
- **Cambiare l'ordine:** tocca un brano e usa **▲** o **▼**.
- **Rinominare o eliminare:** tocca il brano, poi **⋯**.
- **Fare una copia di sicurezza:** **⋯ → Esporta** salva il brano in un file. Fallo per i brani importanti: se disinstalli l'app, la scaletta si cancella.
- **Usare i file con l'editor web di SLOOP:** i file esportati sono nello stesso formato.

---

## Suonare dal vivo

| Pulsante | Sull'FM-1 equivale a | Cosa succede |
| --- | --- | --- |
| **PLAY / STOP** | Tasto PLAY | Parte o si ferma la musica. |
| **T1, T2, T3, DRUM** | GLO + tasti bianchi 1-4 | Silenzia o riattiva la traccia. La musica continua. |
| **A, B, C, D** ("PARTI del brano") | SAVE + tasti bianchi 1-4 | Salta a un'altra parte del brano. Mentre suona: la parte parte alla **prossima battuta**, sempre a tempo. Da fermo: la parte viene caricata subito. |

Se premi i tasti direttamente sull'FM-1, l'app se ne accorge in meno di mezzo secondo e aggiorna i pulsanti.

**A cosa servono A, B, C, D?** Sull'FM-1 con SLOOP un brano può avere fino a 4 parti diverse, per esempio A = strofa, B = ritornello, C = ponte, D = finale. Ogni parte ha i suoi ritmi e le sue melodie. Toccare B mentre suona A è come dire alla band "adesso il ritornello!": B parte esattamente alla battuta dopo. Le parti si salvano sull'FM-1 (SAVE + tasto bianco). Una lettera grigio scuro vuol dire che quella parte è vuota.

I pulsanti reagiscono appena il dito tocca e cambiano colore subito.

La tabella qui sopra è la **pagina 1 (BASE)**. Tocca i riquadri piccoli in alto per le altre pagine.

### Pagina 2: esibizione

| Pulsante | Cosa succede |
| --- | --- |
| **SOLO T1, T2, T3, DRUM** | Suona solo quella traccia. Tocca di nuovo per sentire tutto. |
| **FILL (tieni)** | Un "rullo" di batteria finché tieni il dito sopra. |
| **FILL prossima battuta** | Un rullo alla prossima battuta. |
| **TAP TEMPO** | Tocca a tempo qualche volta per impostare la velocità. |
| **LOOP / SONG** | LOOP ripete la sezione; SONG segue l'ordine del brano. |
| **RIVERBERO / ECO (tieni)** | Manda il suono nel riverbero o nell'eco finché lo tieni premuto. |
| **● REC** | Fa partire la registrazione sull'FM-1. |
| **↶ Annulla / ↷ Ripeti** | Annulla o rifà l'ultima registrazione. |

### Pagina 3: effetti e volumi

- **27 pulsanti effetto** (LOOP, STUTTER, REVERSE, STOP, LOW, HIGH, CRUSH, ECHO, FREEZE, FADE OUT e altri): l'effetto suona **finché tieni premuto** e si ferma quando lasci.
- **Volumi:** una barra per tutto il brano (**GENERALE**) e una per ogni traccia (T1, T2, T3, DRUM).
- **Manopola** ridà il volume generale alla manopola MASTER dell'FM-1.

### Pagina 4: Suoni (tutte le regolazioni)

Tutte le regolazioni dei suoni dell'FM-1, dal vivo, senza menu.

1. In alto scegli **T1, T2, T3, DRUM** oppure **GENERALE** (tutto il brano).
2. Le regolazioni sono divise in gruppi: **Suono** (motore), **Filtro**, **Inviluppo**, **LFO** (movimento), **Effetti**, **Insert**, **Volume**, **Voci e glide**, **Arpeggiatore**, **Accordi**, **Scala**, **Slicer**, **Pattern**. In GENERALE: **Master**, **Tempo**, **Eco**, **Riverbero**, **Chorus**, **Tappeto sonoro**.
3. Muovi la barra, oppure usa **◀ ▶** per le regolazioni con un nome (per esempio il tipo di filtro). L'FM-1 cambia subito.

Nomi e valori vengono letti dall'FM-1, quindi sono sempre giusti per la tua versione di SLOOP. Se giri una manopola sull'FM-1, la pagina si aggiorna entro 2 secondi.

---

## Suono e Luci

Tocca **Suono** in alto. La pagina ascolta l'audio dell'FM-1 attraverso il cavo USB.

La prima volta Android chiede di **consentire la registrazione audio**: tocca **Consenti**. Serve solo a disegnare il suono: niente viene salvato o inviato.

| Modo | Cosa vedi |
| --- | --- |
| **Forma d'onda** | La forma del suono negli ultimi secondi. |
| **Spettro** | Bassi a sinistra, acuti a destra, a barre. |
| **Oscilloscopio** | L'onda vista da vicino, ferma. |
| **Luci** | Uno spettacolo di luci a tutto schermo: i colori cambiano con la musica e lampeggiano sulla cassa. Bello su un tablet rivolto al pubblico. |

Tocca **◀ Indietro** per tornare. Se dice che l'audio dell'FM-1 non è stato trovato, controlla il cavo e suona qualcosa sull'FM-1.

---

## Backup completo (solo a casa)

Il backup completo copia **tutta** la memoria dell'FM-1 (1 MB): firmware, progetti, suoni e impostazioni. È utile prima di cambiare firmware.

1. Tocca **⋯ → Manutenzione: backup completo 1 MB** e conferma.
2. Scegli dove salvare il file (finisce in `.bin`).
3. L'FM-1 si riavvia in una modalità speciale. Se Android chiede di nuovo il permesso USB, tocca **OK**.
4. Aspetta circa un minuto: l'app legge tutto due volte per essere sicura.
5. L'FM-1 si riavvia da solo. Tocca **Collega**.

**Ripristino completo:** **⋯ → Manutenzione: ripristino completo 1 MB** riscrive tutto dal file `.bin`. Chiede due conferme. Usalo solo con un backup dello **stesso** FM-1 e non staccare il cavo finché non ha finito.

---

## Firmware compatibili

L'app non funziona solo con SLOOP. Ecco cosa funziona con ogni firmware:

| Firmware | Schermo grande sul telefono | Scaletta, pagine live, Suoni | Suono e Luci |
| --- | --- | --- | --- |
| **SLOOP + FM-1 Big Screen** (già dentro l'app) | ✅ | ✅ | ✅ |
| **SLOOP 2.7 o più recente** (normale) | ❌ | ✅ | ✅ |
| **M-VAVE Official Open + Big Screen** | ✅ | ❌ | ✅ |
| **ChoralRoot + Big Screen** | ✅ | ❌ | ✅ |
| **JIANT FM + Big Screen** | ✅ | ❌ | ✅ |
| **Skiff + Big Screen** | ✅ | ❌ | ✅ |
| **Skiff Atlatl 1.2** (schermo già incluso) | ✅ | ❌ | ✅ |
| **Melodee + Big Screen** | ✅ | ❌ | ✅ |
| **Erik37 + Big Screen** (ancora non scaricabile) | ✅ | ❌ | ✅ |
| **NACHTFAHRT + Big Screen** (ancora non scaricabile) | ✅ | ❌ | ✅ |
| Qualsiasi altro firmware | ❌ | ❌ | ✅ |

- Le versioni Big Screen sono fatte da **pfkellogg**: i link sono in "Ringraziamenti" qui sotto e su https://github.com/pfkellogg/fm1-mirror-spyglass-android
- Il pulsante **Installa firmware** dell'app installa solo SLOOP. Per gli altri firmware usa il loro programma di installazione.
- I firmware con uno schermo "a modo loro" (Polly, LOOM-8 e altri fatti con fm1-base) per ora non si vedono sul telefono.
- Noi abbiamo provato su un FM-1 vero solo scaletta e comandi live con SLOOP; gli altri seguono le istruzioni pubblicate dai loro autori.

---

## Se qualcosa non va

| Cosa vedi | Cosa fare |
| --- | --- |
| L'icona non c'è nella schermata principale | Nella schermata principale scorri il dito dal basso verso l'alto per vedere tutte le app, cerca **Loop Pilot**, tieni il dito sopra l'icona e trascinala nella schermata principale. Oppure apri l'app e tocca **⋯ → Metti l'icona nella schermata principale**. Sui Samsung puoi anche attivare Impostazioni → Schermata Home → **Aggiungi nuove app alla schermata Home**. |
| "FM-1 non collegato" | Controlla che l'FM-1 sia acceso e che il cavo porti dati. Poi tocca **Collega**. |
| Lo schermo resta nero | Installa il firmware: **⋯ → Installa firmware SLOOP + Big Screen**. |
| "comandi live: serve SLOOP 2.7+" | Installa il firmware dall'app (vedi sopra). |
| "Ferma la musica e riprova" | L'FM-1 salva solo quando è fermo. Premi **STOP** e riprova. |
| "FM-1 occupato da un'altra app" | Chiudi le altre app per l'FM-1 (come Sloop Go o FM-1 Big Screen). Android ne permette una sola alla volta. |
| Il backup completo si blocca | Spegni e riaccendi l'FM-1, poi riprova. |
| La Pagina 4 dice che non riesce a leggere i comandi | Tocca **Collega**, poi riapri la Pagina 4. Serve SLOOP 2.7 o più recente. |
| Suono resta piatto | Consenti la registrazione audio (Impostazioni di Android → App → Loop Pilot → Autorizzazioni → Microfono) e suona qualcosa sull'FM-1. |

---

## Ringraziamenti e licenza

Loop Pilot usa solo comandi documentati da questi progetti open source, che ringrazio:

- [SLOOP](https://github.com/isod89/sloop-fm1) di **isod89**: il firmware, i suoi comandi per l'editor e per il live, e il suo installatore (GPL-3.0).
- **Felucca** di **Leo Kuroshita / Hügelton Instruments**: la base di SLOOP e di quasi tutti i firmware dell'FM-1.
- [FM-1 Big Screen + Spyglass](https://github.com/pfkellogg/fm1-mirror-spyglass-android) e le versioni Big Screen dei firmware di **pfkellogg**: lo schermo sul telefono, l'idea dell'oscilloscopio e [SLOOP + FM-1 Big Screen](https://github.com/pfkellogg/sloop-fm1) (incluso nell'app, GPL-3.0).
- [FM-1 Backup & Restore](https://github.com/workeffortwaste/fm1-backup-restore) di **workeffortwaste**: il backup completo da 1 MB e il suo programma di caricamento (MIT).
- [Sloop Go](https://github.com/jahlib/sloop-fm1-go) di **jahlib**: SLOOP sul telefono, una guida per la parte USB.
- Gli autori dei firmware: **M-VAVE** ([Official Open](https://github.com/m-vave/fm1_open)), **Quixotic7** (ChoralRoot, [Big Screen](https://github.com/pfkellogg/ChoralRootFM1)), **juanjiant** (JIANT FM, [Big Screen](https://github.com/pfkellogg/JIANT)), **illuminus5** (Skiff, [Big Screen](https://github.com/pfkellogg/skiff)), **LIkst4** ([Skiff Atlatl](https://github.com/LIkst4/skiff-atlatl)), **keremimo** (Melodee, [Big Screen](https://github.com/pfkellogg/melodee)), **genkigenki** (Erik37, [Big Screen](https://github.com/pfkellogg/erik37)) e **Cranky Man** (NACHTFAHRT, [Big Screen](https://github.com/pfkellogg/fm1-nachtfahrt)).

Loop Pilot è software libero, distribuito con licenza GPL-3.0. Non è un prodotto M-VAVE. Usalo a tuo rischio.
