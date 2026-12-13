# Loop Pilot — a stage companion for the M-VAVE FM-1 (SLOOP)

## 📖 Manuals

- **English manual** (this page): https://github.com/marconimtek/fm1-live#readme
- **Manuale in italiano**: https://github.com/marconimtek/fm1-live/blob/main/docs/MANUALE.md
- **Download the app (APK)**: https://github.com/marconimtek/fm1-live/releases/latest/download/fm1-live.apk

Loop Pilot (formerly called FM-1 Live) turns an Android phone into a stage panel for the **M-VAVE FM-1** running **SLOOP**:

- the synth's screen shown big, full screen or next to the controls;
- a setlist of songs you can save and load;
- **4 pages of live controls**: Play/Stop, mutes, sections A–D, solo, fill, tap tempo, REC, undo, 27 effects, volumes, and **every sound setting** (filter, LFO, envelope, effects, arpeggiator…);
- a **Sound** page that draws the FM-1's audio (waveform, spectrum, oscilloscope) and a **light show** that follows your music;
- it installs the firmware on the FM-1 for you. It works fully offline.

> **Beta.** Free and unofficial. Try everything at home before you rely on it on stage. The app's buttons and messages are in Italian for now.

**Download the app:** [fm1-live.apk](https://github.com/marconimtek/fm1-live/releases/latest/download/fm1-live.apk)

---

## Words to know

| Word | What it means |
| --- | --- |
| **APK** | The file that installs an app on Android, like an installer. |
| **OTG** | A small adapter (or cable) that lets a phone connect to a USB device such as a memory stick or the FM-1. |
| **Firmware** | The FM-1's built-in software. It can be changed, the way you update a phone. |
| **SLOOP** | A free firmware that turns the FM-1 into a 4-track groovebox (3 synths and 1 drum machine). |
| **SLOOP Big Screen** | A version of SLOOP that also sends its screen image over USB. The app includes it and can install it for you. |
| **Track** | One of the 4 parts that play together: T1, T2, T3 and DRUM. |
| **Mute** | Silencing a track without stopping the music. |
| **Section (A, B, C, D)** | A part of the song stored on the FM-1, for example verse (A), chorus (B), bridge (C), ending (D). |
| **Setlist** | The list of songs for the night, in the order you play them. |

---

## First time: 5 steps

1. **Install the app** (see below).
2. **Connect the FM-1** to the phone with the OTG cable.
3. **Tap OK** when Android asks for USB permission.
4. **Install the firmware, once:** **⋯ → Installa firmware SLOOP + Big Screen** (about 3 minutes, see below).
5. **Press PLAY** in the app. If the FM-1 starts, you are all set.

---

## What you need

| Item | Why |
| --- | --- |
| Android phone or tablet, Android 5.0 or newer | To run the app. Almost any phone from the last 10 years works. |
| OTG adapter or cable | To connect the phone to the FM-1. The cable must carry **data**, not only power. |
| M-VAVE FM-1 | Any FM-1. The app installs the firmware it needs (SLOOP + FM-1 Big Screen), so there is nothing else to download. |

Already on SLOOP 2.7 or newer? The live buttons and the setlist work straight away; you only need Big Screen to see the screen on the phone.

---

## Installing the app

1. On the **phone**, open this link: [fm1-live.apk](https://github.com/marconimtek/fm1-live/releases/latest/download/fm1-live.apk). The file downloads.
2. Tap the downloaded file (in your notifications or the **Downloads** folder).
3. Android warns that the app is not from the Play Store. Tap **Settings**, turn on **Allow from this source**, go back and tap **Install**.
4. If **Play Protect** appears, tap **Install anyway**. This is normal for apps outside the Play Store.
5. The **Loop Pilot** icon appears with your apps. The first time you open it (Android 8 or newer), the app asks whether to put its icon on the home screen: tap **Sì**, then **Add**.

**Updates:** open the same link again and install over the old version. Your setlist is kept.

---

## Connecting the FM-1

![Phone connected to the FM-1 through an OTG adapter and a USB data cable](docs/cavo.png)

1. Switch the FM-1 on.
2. Plug the OTG adapter into the phone and the USB cable from the adapter into the FM-1.
3. Android asks whether to open **Loop Pilot** and allow USB access: tap **OK**. Tick **"Always"** so it does not ask again.
4. If nothing happens, open the app and tap **Collega** (Connect).

**Tip:** connect directly, or use a USB hub **without** its own power supply. With a powered hub many phones start charging and stop seeing the FM-1.

---

## Installing the firmware (once, at home)

The app carries the **SLOOP + FM-1 Big Screen** firmware inside it, so you don't need a computer.

1. Connect the FM-1 and make sure the phone is charged.
2. Recommended: make a full backup first (see "Full backup" below).
3. Tap **⋯ → Installa firmware SLOOP + Big Screen**, then **Sì** twice.
4. Wait about 3 minutes. The FM-1 restarts on its own. If Android asks for USB permission again, tap **OK**.
5. When it says **Fatto** (done), the screen appears in the app.

Your projects, sounds and samples are kept. **Do not unplug the cable** while it writes.

- **It stopped halfway?** Unplug and replug the cable, then choose **Installa firmware** again: it carries on where it stopped.
- **The FM-1 doesn't start SLOOP any more?** Hold **OCT−** while switching it on (SLOOP USB rescue), then install again.
- Have your own `.fwsc` file? Use **⋯ → Installa firmware da file (.fwsc)**. Only SLOOP packages are accepted, and each one is checked before anything is written.

---

## The screen, area by area

![The Loop Pilot screen with areas numbered 1 to 7](docs/schermata.png)

Hold the phone **sideways (landscape)**. The picture shows **Pagina 1** with the FM-1's screen on the left and the controls on the right. The top bar of the newest version has more buttons (see "The top bar" below).

*Illustration: the FM-1 screen content is an example.*

| No. | Area | What it does |
| --- | --- | --- |
| 1 | Live screen | A real-time copy of the FM-1's screen (needs Big Screen). |
| 2 | Colour and Connect | **Colour** (Ambra/Bianco/Verde/Colori) switches the pixels to amber, white, green or the original colours. **Collega** retries the connection. On the left: SLOOP version and tempo (BPM). |
| 3 | Setlist | Your songs, in order. Tap a song to select it: it turns orange. |
| 4 | Setlist buttons | **Salva da FM-1** (save from FM-1), **Carica su FM-1** (load to FM-1), **▲ ▼** to reorder, **⋯** for more options. |
| 5 | Play / Stop | Starts or stops the music. Red while playing. |
| 6 | Mutes | T1, T2, T3, DRUM. Red with MUTE = track silenced. Tap again to bring it back. |
| 7 | Sections A–D | Orange = the section playing now. Orange letter with ⏵ = starts at the next bar. Dark grey = empty section. |

### The top bar

| Button | What it does |
| --- | --- |
| **4 page boxes** (1 BASE, 2 ESIBIZIONE, 3 EFFETTI, 4 SUONI) | Each small box shows what is on that page. Tap a box and that page opens big. The orange box is the page you are on. |
| **Schermo** (Screen) | Shows the FM-1's screen **full size** on the whole phone. To come back, tap **Live ▶** (top right) or touch the screen. |
| **Suono** (Sound) | Opens the Sound and Lights page (see below). |
| **Colore** | Ambra, Bianco, Verde or **Colori** (the same colours as on the FM-1 with SLOOP). |
| **Collega** | Retries the connection. |

The app remembers your choice: next time it opens on the same view.

---

## Using the setlist

**What is a saved song?** A snapshot of the FM-1 at that moment: sections A–D, the song order, sounds and settings. It does not include your own audio samples (USR1–USR4), which would take too long to transfer.

### Saving a song (at home)
1. Set up the song on the FM-1 the way you want to play it.
2. In the app tap **Salva da FM-1** → **Nuovo brano** (new song).
3. Type a name (for example "Opener") and tap **Salva**. It takes a few seconds and the music keeps playing.

### Loading a song (on stage)
1. Tap the song in the setlist.
2. Tap **Carica su FM-1**.
3. The app asks **"Sei sicuro?"** (Are you sure?). Tap **Sì** (Yes): the music stops and the song is written to the FM-1.
4. Press **PLAY**.

### Other useful things
- **Reorder:** tap a song and use **▲** or **▼**.
- **Rename or delete:** tap the song, then **⋯**.
- **Keep a safety copy:** **⋯ → Esporta** (export) saves the song to a file. Do it for important songs: uninstalling the app deletes the setlist.
- **SLOOP web editor:** exported files use the same "sloop-backup" format, so the editor opens them too.

---

## Playing live

| Button | Same as on the FM-1 | What happens |
| --- | --- | --- |
| **PLAY / STOP** | PLAY button | Starts or stops the music. |
| **T1, T2, T3, DRUM** | GLO + white keys 1–4 | Mutes or unmutes the track. The music keeps going. |
| **A, B, C, D** ("PARTI del brano") | SAVE + white keys 1–4 | Jumps to another part of your song. While playing: the part starts on the **next bar**, always in time. Stopped: the part loads at once. |

If you press buttons on the FM-1 itself, the app notices within half a second and updates its buttons.

**What are A, B, C, D?** On the FM-1 with SLOOP, one song can hold up to 4 different parts, for example A = verse, B = chorus, C = bridge, D = ending. Each part has its own patterns. Tapping B while A plays is like telling the band "chorus next!": B starts exactly at the next bar. You save the parts on the FM-1 itself (SAVE + white key). A dark grey letter means that part is empty.

The buttons react the moment your finger touches them and change colour straight away.

The table above is **page 1 (BASE)**. Tap the small boxes at the top for the other pages.

### Pagina 2: performance

| Button | What happens |
| --- | --- |
| **SOLO T1, T2, T3, DRUM** | Plays only that track. Tap again to hear everything. |
| **FILL (hold)** | A drum fill while you keep your finger on it. |
| **FILL next bar** | One fill on the next bar. |
| **TAP TEMPO** | Tap in time a few times to set the tempo. |
| **LOOP / SONG** | LOOP repeats the section; SONG follows the song order. |
| **RIVERBERO / ECO (hold)** | Sends the sound into the reverb or the echo while you hold it ("throw"). |
| **● REC** | Starts recording on the FM-1. |
| **↶ Annulla / ↷ Ripeti** | Undo or redo the last recording. |

### Pagina 3: effects and volumes

- **27 effect buttons** (LOOP, STUTTER, REVERSE, STOP, LOW, HIGH, CRUSH, ECHO, FREEZE, FADE OUT and more): the effect plays **while you hold** the button and stops when you let go.
- **Volumes:** one slider for the whole song (**GENERALE**) and one for each track (T1, T2, T3, DRUM).
- **Manopola** (knob) gives the general volume back to the FM-1's own MASTER knob.

### Pagina 4: Suoni (all sound settings)

Every setting of the FM-1's sounds, live, without menus.

1. At the top choose **T1, T2, T3, DRUM** or **GENERALE** (whole song).
2. The settings come in groups: **Suono** (engine), **Filtro**, **Inviluppo** (envelope), **LFO**, **Effetti**, **Insert**, **Volume**, **Voci e glide**, **Arpeggiatore**, **Accordi**, **Scala**, **Slicer**, **Pattern**. In GENERALE: **Master**, **Tempo**, **Eco**, **Riverbero**, **Chorus**, **Tappeto sonoro** (texture).
3. Move a slider, or use **◀ ▶** for settings with names (such as the filter type). The FM-1 changes at once.

Names, ranges and values are read from the FM-1 itself, so they always match your SLOOP version. If you turn a knob on the FM-1, the page follows within 2 seconds.

---

## Sound and Lights

Tap **Suono** at the top. The page listens to the FM-1's audio through the USB cable.

The first time, Android asks to **allow audio recording**: tap **Allow**. The app only uses it to draw the sound; nothing is saved or sent.

| Mode | What you see |
| --- | --- |
| **Forma d'onda** (waveform) | The shape of the sound over the last seconds. |
| **Spettro** (spectrum) | Bass on the left, treble on the right, as bars. |
| **Oscilloscopio** | A steady, close-up view of the wave. |
| **Luci** (lights) | A full-screen light show: colours change with the music and flash on the kick drum. Nice on a tablet facing the audience. |

Tap **◀ Indietro** to go back. If it says the FM-1 audio was not found, check the cable and play something on the FM-1.

---

## Full backup (at home only)

A full backup copies **all** of the FM-1's memory (1 MB): firmware, projects, sounds and settings. Useful before changing firmware.

1. Tap **⋯ → Manutenzione: backup completo 1 MB** and confirm.
2. Choose where to save the file (it ends in `.bin`).
3. The FM-1 restarts in a special mode. If Android asks for USB permission again, tap **OK**.
4. Wait about a minute: the app reads everything twice to be sure.
5. The FM-1 restarts by itself. Tap **Collega**.

**Full restore:** **⋯ → Manutenzione: ripristino completo 1 MB** writes everything back from a `.bin` file, with two confirmations. Only use a backup of the **same** FM-1, and do not unplug the cable until it finishes. The first 16 KB (the bootloader) are never written.

---

## Compatible firmwares

The app does not only work with SLOOP. Here is what works with each firmware:

| Firmware | Big screen on the phone | Setlist, live pages, Suoni | Sound and Lights |
| --- | --- | --- | --- |
| **SLOOP + FM-1 Big Screen** (built into the app) | ✅ | ✅ | ✅ |
| **SLOOP 2.7 or newer** (normal) | ❌ | ✅ | ✅ |
| **M-VAVE Official Open + Big Screen** | ✅ | ❌ | ✅ |
| **ChoralRoot + Big Screen** | ✅ | ❌ | ✅ |
| **JIANT FM + Big Screen** | ✅ | ❌ | ✅ |
| **Skiff + Big Screen** | ✅ | ❌ | ✅ |
| **Skiff Atlatl 1.2** (screen built in) | ✅ | ❌ | ✅ |
| **Melodee + Big Screen** | ✅ | ❌ | ✅ |
| **Erik37 + Big Screen** (no download yet) | ✅ | ❌ | ✅ |
| **NACHTFAHRT + Big Screen** (no download yet) | ✅ | ❌ | ✅ |
| Any other firmware | ❌ | ❌ | ✅ |

- The Big Screen versions are made by **pfkellogg**: links in "Credits" below and at https://github.com/pfkellogg/fm1-mirror-spyglass-android
- The **firmware installer** in the app only installs SLOOP packages. To put another firmware on the FM-1, use its own installer.
- Firmwares with their own different mirror (Polly, LOOM-8 and others built on fm1-base) don't show on the phone yet.
- Only the setlist and live pages with SLOOP were tried on a real FM-1 by us; the others follow the authors' published protocols.

---

## Troubleshooting

| What you see | What to do |
| --- | --- |
| The icon is not on the home screen | Swipe up from the bottom of the home screen to see all apps, find **Loop Pilot**, hold your finger on it and drag it to the home screen. Or open the app and tap **⋯ → Metti l'icona nella schermata principale**. On Samsung you can also turn on Settings → Home screen → **Add new apps to Home screen**. |
| "FM-1 non collegato" (not connected) | Check that the FM-1 is on and the cable carries data. Then tap **Collega**. |
| The screen stays black | Install the firmware: **⋯ → Installa firmware SLOOP + Big Screen**. |
| "comandi live: serve SLOOP 2.7+" | Install the firmware from the app (see above). |
| "Ferma la musica e riprova" (stop the music and retry) | The FM-1 only saves when stopped. Press **STOP** and try again. |
| "FM-1 occupato da un'altra app" (busy) | Close other FM-1 apps (such as Sloop Go or FM-1 Big Screen). Android allows one at a time. |
| Full backup gets stuck | Switch the FM-1 off and on, then try again. |
| Pagina 4 says it can't read the settings | Tap **Collega**, then open Pagina 4 again. Needs SLOOP 2.7 or newer. |
| Suono stays flat | Allow audio recording (Android settings → Apps → Loop Pilot → Permissions → Microphone) and play something on the FM-1. |

---

## How it works (for the curious)

Everything goes over USB-MIDI with SysEx messages documented by the projects below; no command was invented.

- Live controls: SLOOP editor protocol, command 77 `LIVE` (SLOOP 2.7+); track volumes with `TRACK_MIX` (28).
- Sound settings (Pagina 4): SLOOP editor commands `TRACK` (27), `DESC` (5), `DUMP` (4) and `SET` (3), as in the SLOOP web editor.
- Sound and Lights: the FM-1's USB audio input, read with Android's AudioRecord (as FM-1 Big Screen's scope).
- Setlist: SLOOP backup objects, commands 34–36 (`BK_LIST`, `BK_GET`, `BK_PUT`).
- Screen: the FM-1 Big Screen protocol, version 1.
- Firmware install: SLOOP's own USB-MIDI update (the same as its web installer and `tools/fm1_install.py`). The SLOOP + FM-1 Big Screen package (GPL-3.0, source at [pfkellogg/sloop-fm1](https://github.com/pfkellogg/sloop-fm1)) is downloaded from its latest release when the APK is built; the app checks the package (identity, SLOOP loader, CRC of every part) before writing.
- Full backup: the WL82 bootloader over USB mass storage, as in FM-1 Backup & Restore (its MIT-licensed loader is downloaded at build time and checked by SHA-256).

The APK is built automatically by GitHub Actions from this repository (`.github/workflows/build.yml`). Minimum Android 5.0 (API 21), Kotlin, XML layouts.

## Credits and licence

Thanks to the open-source projects this app is built on:

- [SLOOP](https://github.com/isod89/sloop-fm1) by **isod89**: the firmware, its editor protocol, live commands and installer (GPL-3.0).
- **Felucca** by **Leo Kuroshita / Hügelton Instruments**: the base of SLOOP and of most FM-1 firmwares.
- [FM-1 Big Screen + Spyglass](https://github.com/pfkellogg/fm1-mirror-spyglass-android) and the Big Screen versions of the firmwares by **pfkellogg**: the screen protocol, the audio scope idea and [SLOOP + FM-1 Big Screen](https://github.com/pfkellogg/sloop-fm1) (built into the app, GPL-3.0).
- [FM-1 Backup & Restore](https://github.com/workeffortwaste/fm1-backup-restore) by **workeffortwaste**: the full 1 MB backup and its loader (MIT).
- [Sloop Go](https://github.com/jahlib/sloop-fm1-go) by **jahlib**: SLOOP on a phone, a guide for the USB side.
- The firmware authors: **M-VAVE** ([Official Open](https://github.com/m-vave/fm1_open)), **Quixotic7** (ChoralRoot, [Big Screen](https://github.com/pfkellogg/ChoralRootFM1)), **juanjiant** (JIANT FM, [Big Screen](https://github.com/pfkellogg/JIANT)), **illuminus5** (Skiff, [Big Screen](https://github.com/pfkellogg/skiff)), **LIkst4** ([Skiff Atlatl](https://github.com/LIkst4/skiff-atlatl)), **keremimo** (Melodee, [Big Screen](https://github.com/pfkellogg/melodee)), **genkigenki** (Erik37, [Big Screen](https://github.com/pfkellogg/erik37)) and **Cranky Man** (NACHTFAHRT, [Big Screen](https://github.com/pfkellogg/fm1-nachtfahrt)).

Loop Pilot is free software under the GPL-3.0 licence (see `LICENSE`). It is not an M-VAVE product. Use at your own risk.
