# Manuale di FM-1 Live (per principianti)

*[English version](../README.md)*

FM-1 Live trasforma il tuo telefono Android nel pannello da palco del synth **M-VAVE FM-1**: vedi lo schermo del synth in grande, tieni la scaletta dei brani e hai pulsanti grandi per Play, mute e sezioni. Funziona senza internet.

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
5. Trovi l'icona **FM-1 Live** tra le tue app.

**Aggiornamenti:** riapri lo stesso link e installa sopra. La tua scaletta resta.

---

## Collegare l'FM-1

![Telefono collegato all'FM-1 con adattatore OTG e cavo USB dati](cavo.png)

1. Accendi l'FM-1.
2. Infila l'adattatore OTG nel telefono e collega il cavo USB dall'adattatore all'FM-1.
3. Android chiede se aprire **FM-1 Live** e se consentire l'accesso USB: tocca **OK**. Spunta **"Usa sempre"** così non te lo chiede più.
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

![La schermata di FM-1 Live con le zone numerate da 1 a 7](schermata.png)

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
| **A, B, C, D** | SAVE + tasti bianchi 1-4 | Mentre suona: la sezione parte alla **prossima battuta**, sempre a tempo. Da fermo: la sezione viene caricata subito. |

Se premi i tasti direttamente sull'FM-1, l'app se ne accorge in meno di mezzo secondo e aggiorna i pulsanti.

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

## Se qualcosa non va

| Cosa vedi | Cosa fare |
| --- | --- |
| "FM-1 non collegato" | Controlla che l'FM-1 sia acceso e che il cavo porti dati. Poi tocca **Collega**. |
| Lo schermo resta nero | Installa il firmware: **⋯ → Installa firmware SLOOP + Big Screen**. |
| "comandi live: serve SLOOP 2.7+" | Installa il firmware dall'app (vedi sopra). |
| "Ferma la musica e riprova" | L'FM-1 salva solo quando è fermo. Premi **STOP** e riprova. |
| "FM-1 occupato da un'altra app" | Chiudi le altre app per l'FM-1 (come Sloop Go o FM-1 Big Screen). Android ne permette una sola alla volta. |
| Il backup completo si blocca | Spegni e riaccendi l'FM-1, poi riprova. |

---

## Ringraziamenti e licenza

FM-1 Live usa solo comandi documentati da questi progetti open source, che ringrazio: [SLOOP](https://github.com/isod89/sloop-fm1) di isod89 (basato su Felucca di Hügelton Instruments), [Sloop Go](https://github.com/jahlib/sloop-fm1-go), [FM-1 Big Screen + Spyglass](https://github.com/pfkellogg/fm1-mirror-spyglass-android) e [SLOOP + FM-1 Big Screen](https://github.com/pfkellogg/sloop-fm1) di pfkellogg (GPL-3.0, incluso nell'app), e [FM-1 Backup & Restore](https://github.com/workeffortwaste/fm1-backup-restore) di workeffortwaste (MIT).

FM-1 Live è software libero, distribuito con licenza GPL-3.0. Non è un prodotto M-VAVE. Usalo a tuo rischio.
