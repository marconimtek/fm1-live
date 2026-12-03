# FM-1 Live — a stage companion for the M-VAVE FM-1 (SLOOP)

*[Versione italiana](docs/MANUALE.md)*

FM-1 Live turns an Android phone into a stage panel for the **M-VAVE FM-1** running **SLOOP**: the synth's screen shown big, a setlist of songs you can save and load, and big buttons for Play/Stop, track mutes and sections A–D. It works fully offline.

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
| **SLOOP Big Screen** | A version of SLOOP that also sends its screen image over USB. Only needed to see the screen on your phone. |
| **Track** | One of the 4 parts that play together: T1, T2, T3 and DRUM. |
| **Mute** | Silencing a track without stopping the music. |
| **Section (A, B, C, D)** | A part of the song stored on the FM-1, for example verse (A), chorus (B), bridge (C), ending (D). |
| **Setlist** | The list of songs for the night, in the order you play them. |

---

## First time: 5 steps

1. **Check the firmware.** The FM-1 needs SLOOP 2.7 or newer. To see the screen as well, use "SLOOP + FM-1 Big Screen".
2. **Install the app** (see below).
3. **Connect the FM-1** to the phone with the OTG cable.
4. **Tap OK** when Android asks for USB permission.
5. **Press PLAY** in the app. If the FM-1 starts, you are all set.

---

## What you need

| Item | Why |
| --- | --- |
| Android phone or tablet, Android 5.0 or newer | To run the app. Almost any phone from the last 10 years works. |
| OTG adapter or cable | To connect the phone to the FM-1. The cable must carry **data**, not only power. |
| M-VAVE FM-1 with **SLOOP 2.7 or newer** | For Play/Stop, mutes, sections and the setlist. |
| **"SLOOP + FM-1 Big Screen"** firmware (optional) | Only to see the FM-1's screen on the phone. Without it everything else works and the screen area stays black. |

Get the Big Screen firmware here: [SLOOP + FM-1 Big Screen](https://github.com/pfkellogg/sloop-fm1/releases).

---

## Installing the app

1. On the **phone**, open this link: [fm1-live.apk](https://github.com/marconimtek/fm1-live/releases/latest/download/fm1-live.apk). The file downloads.
2. Tap the downloaded file (in your notifications or the **Downloads** folder).
3. Android warns that the app is not from the Play Store. Tap **Settings**, turn on **Allow from this source**, go back and tap **Install**.
4. If **Play Protect** appears, tap **Install anyway**. This is normal for apps outside the Play Store.
5. The **FM-1 Live** icon appears with your apps.

**Updates:** open the same link again and install over the old version. Your setlist is kept.

---

## Connecting the FM-1

![Phone connected to the FM-1 through an OTG adapter and a USB data cable](docs/cavo.png)

1. Switch the FM-1 on.
2. Plug the OTG adapter into the phone and the USB cable from the adapter into the FM-1.
3. Android asks whether to open **FM-1 Live** and allow USB access: tap **OK**. Tick **"Always"** so it does not ask again.
4. If nothing happens, open the app and tap **Collega** (Connect).

**Tip:** connect directly, or use a USB hub **without** its own power supply. With a powered hub many phones start charging and stop seeing the FM-1.

---

## The screen, area by area

![The FM-1 Live screen with areas numbered 1 to 7](docs/schermata.png)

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
| **A, B, C, D** | SAVE + white keys 1–4 | While playing: the section starts on the **next bar**, always in time. Stopped: the section loads at once. |

If you press buttons on the FM-1 itself, the app notices within half a second and updates its buttons.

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

## Troubleshooting

| What you see | What to do |
| --- | --- |
| "FM-1 non collegato" (not connected) | Check that the FM-1 is on and the cable carries data. Then tap **Collega**. |
| The screen stays black | The FM-1 needs the **SLOOP + FM-1 Big Screen** firmware. |
| "comandi live: serve SLOOP 2.7+" | Update SLOOP to 2.7 or newer. |
| "Ferma la musica e riprova" (stop the music and retry) | The FM-1 only saves when stopped. Press **STOP** and try again. |
| "FM-1 occupato da un'altra app" (busy) | Close other FM-1 apps (such as Sloop Go or FM-1 Big Screen). Android allows one at a time. |
| Full backup gets stuck | Switch the FM-1 off and on, then try again. |

---

## How it works (for the curious)

Everything goes over USB-MIDI with SysEx messages documented by the projects below; no command was invented.

- Live controls: SLOOP editor protocol, command 77 `LIVE` (SLOOP 2.7+).
- Setlist: SLOOP backup objects, commands 34–36 (`BK_LIST`, `BK_GET`, `BK_PUT`).
- Screen: the FM-1 Big Screen protocol, version 1.
- Full backup: the WL82 bootloader over USB mass storage, as in FM-1 Backup & Restore (its MIT-licensed loader is downloaded at build time and checked by SHA-256).

The APK is built automatically by GitHub Actions from this repository (`.github/workflows/build.yml`). Minimum Android 5.0 (API 21), Kotlin, XML layouts.

## Credits and licence

Thanks to the open-source projects this app is built on: [SLOOP](https://github.com/isod89/sloop-fm1) by isod89 (based on Felucca by Hügelton Instruments), [Sloop Go](https://github.com/jahlib/sloop-fm1-go), [FM-1 Big Screen + Spyglass](https://github.com/pfkellogg/fm1-mirror-spyglass-android) by pfkellogg and [FM-1 Backup & Restore](https://github.com/workeffortwaste/fm1-backup-restore) by workeffortwaste.

FM-1 Live is free software under the GPL-3.0 licence (see `LICENSE`). It is not an M-VAVE product. Use at your own risk.
