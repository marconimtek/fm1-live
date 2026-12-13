package com.fm1live.app

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.annotation.SuppressLint
import android.view.Gravity
import android.view.MotionEvent
import android.widget.LinearLayout
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {

    private lateinit var um: UsbManager
    private lateinit var screen: ScreenView
    private lateinit var status: TextView
    private lateinit var list: ListView
    private lateinit var btnPlay: Button
    private lateinit var muteButtons: List<Button>
    private lateinit var sectionButtons: List<Button>
    private lateinit var setlist: Setlist
    private lateinit var adapter: ArrayAdapter<Setlist.Song>

    private val main = Handler(Looper.getMainLooper())
    private var client: Fm1Client? = null
    private var state: SloopProtocol.LiveState? = null
    private var selected = -1
    private var permissionLatch: CountDownLatch? = null
    private var flashBusy = false
    private lateinit var livePages: LivePages
    private val pageTabs = ArrayList<TextView>()
    /** Dopo un tocco: per un attimo si mostra subito il risultato e si ignora lo stato vecchio in arrivo. */
    private var holdUntil = 0L
    private var currentView = 0

    private val amber = Color.rgb(255, 176, 0)
    private val red = Color.rgb(255, 59, 48)
    private val buttonGray = Color.rgb(38, 38, 38)
    private val dim = Color.rgb(110, 110, 110)

    // ------------------------------------------------------------------ avvio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_FULLSCREEN)
        um = getSystemService(Context.USB_SERVICE) as UsbManager
        setlist = Setlist(this)

        screen = findViewById(R.id.screen)
        status = findViewById(R.id.status)
        list = findViewById(R.id.setlist)
        btnPlay = findViewById(R.id.btnPlay)
        muteButtons = listOf(R.id.btnMute1, R.id.btnMute2, R.id.btnMute3, R.id.btnMute4).map { findViewById<Button>(it) }
        sectionButtons = listOf(R.id.btnSecA, R.id.btnSecB, R.id.btnSecC, R.id.btnSecD).map { findViewById<Button>(it) }

        val prefs = getSharedPreferences("fm1live", MODE_PRIVATE)
        screen.tint = ScreenView.Tint.values()[prefs.getInt("tint", 0).coerceIn(0, 3)]
        val btnColor = findViewById<Button>(R.id.btnColor)
        btnColor.text = screen.tint.label
        btnColor.setOnClickListener {
            val next = ScreenView.Tint.values()[(screen.tint.ordinal + 1) % 4]
            screen.tint = next
            btnColor.text = next.label
            prefs.edit().putInt("tint", next.ordinal).apply()
        }
        findViewById<Button>(R.id.btnConnect).setOnClickListener { connect(true) }
        findViewById<Button>(R.id.btnSound).setOnClickListener { startActivity(Intent(this, SoundActivity::class.java)) }
        findViewById<Button>(R.id.btnToScreen).setOnClickListener { setView(SCREEN, prefs) }
        findViewById<Button>(R.id.btnToLive).setOnClickListener { setView(LIVE, prefs) }
        screen.setOnClickListener { if (findViewById<View>(R.id.livePanel).visibility == View.GONE) setView(LIVE, prefs) }
        setView(prefs.getInt("view", LIVE), prefs)
        if (!prefs.getBoolean("askedHomeIcon", false)) {
            prefs.edit().putBoolean("askedHomeIcon", true).apply()
            if (canPinHomeIcon()) confirm("Icona nella schermata principale",
                "Vuoi mettere l'icona di Loop Pilot nella schermata principale?") { pinHomeIcon() }
        }
        livePages = LivePages(this, findViewById(R.id.pageMore), { client }, { notConnected() })
        buildPageTabs()

        adapter = object : ArrayAdapter<Setlist.Song>(this, android.R.layout.simple_list_item_1, setlist.songs) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.text = "${position + 1}.  ${setlist.songs[position].name}"
                v.textSize = 19f
                v.setTextColor(if (position == selected) Color.BLACK else Color.WHITE)
                v.setBackgroundColor(if (position == selected) amber else Color.TRANSPARENT)
                v.typeface = if (position == selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                return v
            }
        }
        list.adapter = adapter
        list.setOnItemClickListener { _, _, pos, _ ->
            selected = pos
            adapter.notifyDataSetChanged()
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener { askSave() }
        findViewById<Button>(R.id.btnLoad).setOnClickListener { askLoad() }
        findViewById<Button>(R.id.btnUp).setOnClickListener { moveSelected(-1) }
        findViewById<Button>(R.id.btnDown).setOnClickListener { moveSelected(1) }
        findViewById<Button>(R.id.btnMore).setOnClickListener { showMore() }

        // I comandi live partono appena il dito tocca (non quando lo alzi) e il pulsante cambia subito colore.
        onPress(btnPlay) {
            val c = client ?: return@onPress notConnected()
            val play = !(state?.playing ?: false)
            c.setPlaying(play)
            optimistic { it.copyWith(playing = play) }
        }
        muteButtons.forEachIndexed { t, b ->
            onPress(b) {
                (client ?: return@onPress notConnected()).toggleMute(t)
                optimistic { it.copyWith(mutes = it.mutes xor (1 shl t)) }
            }
        }
        sectionButtons.forEachIndexed { i, b ->
            onPress(b) {
                (client ?: return@onPress notConnected()).playSection(i)
                optimistic {
                    when {
                        (it.stored shr i) and 1 == 0 -> it
                        it.playing -> it.copyWith(asked = i)
                        else -> it.copyWith(section = i, asked = -1)
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(ACTION_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(usbReceiver, filter)

        updateLive()
        connect(false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED && client == null && !flashBusy) connect(false)
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(usbReceiver)
        } catch (_: Exception) {
        }
        client?.stop()
        client = null
        super.onDestroy()
    }

    /** Due pagine: lo schermo dell'FM-1 grande, oppure la pagina live (scaletta e comandi) a tutta larghezza. */
    private fun setView(which: Int, prefs: android.content.SharedPreferences) {
        val live = findViewById<View>(R.id.livePanel)
        val toLive = findViewById<View>(R.id.btnToLive)
        if (which == SCREEN) {
            screen.visibility = View.VISIBLE
            live.visibility = View.GONE
            toLive.visibility = View.VISIBLE
        } else {
            screen.visibility = View.GONE
            live.visibility = View.VISIBLE
            toLive.visibility = View.GONE
        }
        currentView = which
        client?.quiet = which == SCREEN
        prefs.edit().putInt("view", which).apply()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun onPress(v: View, action: () -> Unit) {
        v.setOnTouchListener { view, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN) { haptic(view); action() }
            true
        }
    }

    private fun optimistic(change: (SloopProtocol.LiveState) -> SloopProtocol.LiveState) {
        val s = state ?: return
        state = change(s)
        holdUntil = SystemClock.uptimeMillis() + 600
        updateLive()
    }

    private fun SloopProtocol.LiveState.copyWith(
        playing: Boolean = this.playing, section: Int = this.section, asked: Int = this.asked, mutes: Int = this.mutes,
    ) = SloopProtocol.LiveState(
        playing, songMode, bpm, section, asked, mutes, stored, solos, fillNow, fillNext,
        recArmed, canUndo, canRedo, fx, master, throws,
    )

    // ------------------------------------------------------------------ riquadri delle pagine

    private fun buildPageTabs() {
        val box = findViewById<LinearLayout>(R.id.pageTabs)
        val names = listOf(
            "1 · BASE" to "Play · Mute · A-D",
            "2 · ESIBIZIONE" to "Solo · Fill · Tap · REC",
            "3 · EFFETTI" to "27 effetti · Volumi",
            "4 · SUONI" to "Filtro · LFO · Eco…",
        )
        val m = (2 * resources.displayMetrics.density).toInt()
        names.forEachIndexed { i, (title, sub) ->
            val v = TextView(this)
            val text = android.text.SpannableString(title + "\n" + sub)
            text.setSpan(android.text.style.StyleSpan(Typeface.BOLD), 0, title.length, 0)
            text.setSpan(android.text.style.RelativeSizeSpan(0.85f), title.length, text.length, 0)
            v.text = text
            v.textSize = 11f
            v.gravity = Gravity.CENTER
            v.maxLines = 2
            v.setPadding(2, 0, 2, 0)
            v.setOnClickListener { haptic(it); goToPage(i + 1) }
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            lp.setMargins(m, m, m, m)
            box.addView(v, lp)
            pageTabs.add(v)
        }
        paintTabs()
    }

    private fun goToPage(p: Int) {
        findViewById<View>(R.id.page1).visibility = if (p == 1) View.VISIBLE else View.GONE
        findViewById<View>(R.id.pageMore).visibility = if (p == 1) View.GONE else View.VISIBLE
        livePages.show(p)
        paintTabs()
    }

    private fun paintTabs() {
        pageTabs.forEachIndexed { i, v ->
            val on = livePages.page == i + 1
            v.setBackgroundColor(if (on) amber else buttonGray)
            v.setTextColor(if (on) Color.BLACK else Color.WHITE)
        }
    }

    private fun haptic(v: View) {
        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    // ------------------------------------------------------------------ USB

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_PERMISSION -> {
                    permissionLatch?.countDown()
                    if (!flashBusy) connect(false)
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    if (flashBusy) return
                    val c = client
                    if (c != null) {
                        val d = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
                        if (d == null || d.deviceId == c.linkDeviceId) disconnect("FM-1 scollegato")
                    }
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> if (client == null && !flashBusy) connect(false)
            }
        }
    }

    private fun permissionIntent(): PendingIntent {
        val i = Intent(ACTION_PERMISSION).setPackage(packageName)
        val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(this, 0, i, flags)
    }

    private fun connect(userAsked: Boolean) {
        if (client != null || flashBusy) return
        val devices = UsbMidiLink.findDevices(um)
        if (devices.isEmpty()) {
            screen.message = "Collega l'FM-1\ncon il cavo USB-OTG"
            status.text = "FM-1 non collegato"
            if (userAsked) alert("FM-1 non trovato", usbReport())
            return
        }
        val d = devices[0]
        if (!um.hasPermission(d)) {
            status.text = "Consenti l'accesso USB…"
            um.requestPermission(d, permissionIntent())
            return
        }
        val link = UsbMidiLink.open(um, d)
        if (link == null) {
            status.text = "FM-1 occupato da un'altra app"
            return
        }
        screen.clear()
        screen.message = "Collegato.\nSe lo schermo non compare:\nmenu ⋯ → Installa firmware"
        val c = Fm1Client(link, screen) { s -> main.post { if (client != null && SystemClock.uptimeMillis() >= holdUntil) { state = s; updateLive() } } }
        c.quiet = currentView == SCREEN
        client = c
        c.start()
        status.text = "Collegato"
    }

    /** Cosa vede il telefono sulla presa USB, in parole semplici (per capire perche' non trova l'FM-1). */
    private fun usbReport(): String {
        val all = um.deviceList.values.toList()
        if (all.isEmpty()) return "Il telefono non vede nessun apparecchio USB.\n\n" +
            "Controlla:\n" +
            "1. L'FM-1 è acceso.\n" +
            "2. Il cavo porta dati (prova un altro cavo).\n" +
            "3. L'adattatore OTG è infilato bene nel telefono.\n" +
            "4. Su alcuni telefoni (Xiaomi, Oppo, Realme, OnePlus) bisogna attivare \"OTG\" nelle Impostazioni: cerca \"OTG\".\n" +
            "5. Niente hub con alimentatore."
        val sb = StringBuilder("Il telefono vede questi apparecchi USB, ma nessuno come MIDI:\n\n")
        for (d in all) {
            val name = listOfNotNull(d.manufacturerName, d.productName).joinToString(" ").ifBlank { "senza nome" }
            sb.append("• ").append(name)
                .append(String.format(Locale.US, " (%04X:%04X, interfacce:", d.vendorId, d.productId))
            for (i in 0 until d.interfaceCount) {
                val f = d.getInterface(i)
                sb.append(" ").append(f.interfaceClass).append("/").append(f.interfaceSubclass)
            }
            sb.append(")\n")
        }
        sb.append("\nFai una foto di questo messaggio e mandala: serve per capire il problema.")
        return sb.toString()
    }

    private fun disconnect(why: String) {
        client?.stop()
        client = null
        state = null
        screen.clear()
        screen.message = why
        status.text = why
        updateLive()
    }

    private fun notConnected() {
        toast("FM-1 non collegato")
    }

    // ------------------------------------------------------------------ controlli live

    private fun updateLive() {
        val s = state
        if (::livePages.isInitialized) livePages.update(s)
        val c = client
        val fw = c?.firmware?.removePrefix("FELUCCA ")?.ifEmpty { null }
        status.text = when {
            c == null -> status.text
            s == null -> (fw ?: "Collegato") + " · comandi live: serve SLOOP 2.7+"
            else -> (fw ?: "SLOOP") + " · ${s.bpm} BPM" + (if (s.songMode) " · SONG" else "")
        }
        val playing = s?.playing == true
        btnPlay.text = if (playing) "■  STOP" else "▶  PLAY"
        btnPlay.setBackgroundColor(if (playing) red else buttonGray)
        val names = listOf("T1", "T2", "T3", "DRUM")
        muteButtons.forEachIndexed { t, b ->
            val muted = s != null && (s.mutes shr t) and 1 == 1
            b.text = if (muted) names[t] + "\nMUTE" else names[t]
            b.setBackgroundColor(if (muted) red else buttonGray)
            b.setTextColor(if (s == null) dim else Color.WHITE)
        }
        sectionButtons.forEachIndexed { i, b ->
            val playingHere = s != null && s.section == i
            val asked = s != null && s.asked == i && !playingHere
            val stored = s != null && (s.stored shr i) and 1 == 1
            b.setBackgroundColor(if (playingHere) amber else buttonGray)
            b.setTextColor(
                when {
                    playingHere -> Color.BLACK
                    asked -> amber
                    stored -> Color.WHITE
                    else -> dim
                }
            )
            b.text = ('A' + i).toString() + (if (asked) " ⏵" else "")
        }
    }

    // ------------------------------------------------------------------ scaletta

    private fun moveSelected(delta: Int) {
        if (selected < 0) return toast("Tocca prima un brano della lista")
        selected = setlist.move(selected, delta)
        adapter.notifyDataSetChanged()
        list.smoothScrollToPosition(selected)
    }

    private fun askSave() {
        if (client == null) return notConnected()
        val sel = setlist.songs.getOrNull(selected)
        if (sel == null) return askNewName()
        dialog()
            .setTitle("Salva dal synth")
            .setItems(arrayOf("Nuovo brano", "Sovrascrivi \"${sel.name}\"")) { _, which ->
                if (which == 0) askNewName()
                else confirm("Sei sicuro?", "Sovrascrivere \"${sel.name}\" con quello che c'è ora sull'FM-1?") {
                    captureInto(sel)
                }
            }
            .show()
    }

    private fun askNewName() {
        val input = EditText(this)
        input.setText("Brano ${setlist.songs.size + 1}")
        input.selectAll()
        dialog()
            .setTitle("Nome del brano")
            .setView(input)
            .setPositiveButton("Salva") { _, _ ->
                val name = input.text.toString().trim().ifEmpty { "Brano ${setlist.songs.size + 1}" }
                captureInto(null, name)
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    private fun captureInto(target: Setlist.Song?, name: String = "") {
        val c = client ?: return notConnected()
        val p = progressDialog("Lettura dall'FM-1…")
        c.run {
            try {
                val backup = c.captureSong { pc -> main.post { p.second.text = "Lettura dall'FM-1… $pc%" } }
                main.post {
                    p.first.dismiss()
                    if (target != null) setlist.write(target, backup)
                    else {
                        setlist.add(name, backup)
                        selected = setlist.songs.size - 1
                    }
                    adapter.notifyDataSetChanged()
                    toast("Salvato")
                }
            } catch (e: Exception) {
                main.post {
                    p.first.dismiss()
                    alert("Salvataggio non riuscito", e.message ?: "Errore")
                }
            }
        }
    }

    private fun askLoad() {
        val c = client ?: return notConnected()
        val s = setlist.songs.getOrNull(selected) ?: return toast("Tocca prima un brano della lista")
        confirm(
            "Sei sicuro?",
            "Caricare \"${s.name}\" sull'FM-1?\n\nLa musica si ferma e il progetto e le sezioni A-D che ci sono ora sull'FM-1 vengono sostituiti."
        ) {
            val p = progressDialog("Scrittura sull'FM-1…")
            c.run {
                try {
                    c.restoreSong(setlist.read(s)) { pc -> main.post { p.second.text = "Scrittura sull'FM-1… $pc%" } }
                    main.post {
                        p.first.dismiss()
                        toast("\"${s.name}\" caricato")
                    }
                } catch (e: Exception) {
                    main.post {
                        p.first.dismiss()
                        alert("Caricamento non riuscito", e.message ?: "Errore")
                    }
                }
            }
        }
    }

    private fun showMore() {
        val s = setlist.songs.getOrNull(selected)
        val items = ArrayList<Pair<String, () -> Unit>>()
        if (s != null) {
            items.add("Rinomina \"${s.name}\"" to { rename(s) })
            items.add("Elimina \"${s.name}\"" to {
                confirm("Sei sicuro?", "Eliminare \"${s.name}\" dalla scaletta?") {
                    setlist.remove(selected)
                    selected = -1
                    adapter.notifyDataSetChanged()
                }
            })
            items.add("Esporta \"${s.name}\" in un file" to { pick(Intent.ACTION_CREATE_DOCUMENT, REQ_EXPORT, s.name + ".json") })
        }
        items.add("Importa un brano da file" to { pick(Intent.ACTION_OPEN_DOCUMENT, REQ_IMPORT, null) })
        if (bundledFirmware() != null) items.add("Installa firmware SLOOP + Big Screen" to { askBundledFirmware() })
        items.add("Installa firmware da file (.fwsc)" to { pick(Intent.ACTION_OPEN_DOCUMENT, REQ_FIRMWARE, null) })
        if (canPinHomeIcon()) items.add("Metti l'icona nella schermata principale" to { pinHomeIcon() })
        items.add("Manutenzione: backup completo 1 MB" to { askFlashBackup() })
        items.add("Manutenzione: ripristino completo 1 MB" to { askFlashRestore() })
        dialog()
            .setTitle("Altro")
            .setItems(items.map { it.first }.toTypedArray()) { _, w -> items[w].second() }
            .show()
    }

    private fun rename(s: Setlist.Song) {
        val input = EditText(this)
        input.setText(s.name)
        dialog()
            .setTitle("Nuovo nome")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                s.name = input.text.toString().trim().ifEmpty { s.name }
                setlist.save()
                adapter.notifyDataSetChanged()
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    private fun pick(action: String, req: Int, name: String?) {
        val i = Intent(action).addCategory(Intent.CATEGORY_OPENABLE)
        if (req == REQ_FLASH_BACKUP || req == REQ_FLASH_RESTORE) i.type = "application/octet-stream"
        else i.type = if (action == Intent.ACTION_CREATE_DOCUMENT) "application/json" else "*/*"
        if (name != null) i.putExtra(Intent.EXTRA_TITLE, name)
        try {
            startActivityForResult(i, req)
        } catch (e: Exception) {
            toast("Nessuna app per scegliere i file")
        }
    }

    @Deprecated("startActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        try {
            when (requestCode) {
                REQ_EXPORT -> {
                    val s = setlist.songs.getOrNull(selected) ?: return
                    contentResolver.openOutputStream(uri)?.use { it.write(setlist.fileOf(s).readBytes()) }
                    toast("Esportato")
                }
                REQ_IMPORT -> {
                    val text = contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: throw IOException("File illeggibile")
                    val o = JSONObject(text)
                    if (o.optString("format") != "sloop-backup") throw IOException("Non è un backup SLOOP")
                    setlist.add("Importato ${setlist.songs.size + 1}", o)
                    selected = setlist.songs.size - 1
                    adapter.notifyDataSetChanged()
                    toast("Importato")
                }
                REQ_FIRMWARE -> {
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IOException("File illeggibile")
                    askFirmware(FirmwareInstaller.loadPackage(bytes))
                }
                REQ_FLASH_BACKUP -> runFlash(uri, restore = false)
                REQ_FLASH_RESTORE -> {
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IOException("File illeggibile")
                    if (bytes.size != FlashTool.FLASH_SIZE) throw IOException("Il file deve essere di esattamente 1 MB (1.048.576 byte)")
                    confirm(
                        "Ultima conferma",
                        "Il ripristino riscrive TUTTO l'FM-1 (firmware, progetti, suoni) tranne il bootloader. Non scollegare il cavo fino alla fine. Procedo?"
                    ) { runFlash(uri, restore = true, image = bytes) }
                }
            }
        } catch (e: Exception) {
            alert("Operazione non riuscita", e.message ?: "Errore")
        }
    }

    // ------------------------------------------------------------------ manutenzione: flash da 1 MB

    private fun askFlashBackup() {
        if (client == null) return notConnected()
        confirm(
            "Backup completo 1 MB",
            "L'FM-1 si riavvia in modalità bootloader (la musica si ferma), l'app legge tutta la memoria due volte e poi lo riavvia. Serve circa un minuto e Android può chiedere di nuovo il permesso USB.\n\nNon usarlo sul palco. Continuo?"
        ) {
            val name = "fm1-flash-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date()) + ".bin"
            pick(Intent.ACTION_CREATE_DOCUMENT, REQ_FLASH_BACKUP, name)
        }
    }

    private fun askFlashRestore() {
        if (client == null) return notConnected()
        confirm(
            "Sei sicuro?",
            "Il ripristino completo sostituisce firmware, progetti e suoni dell'FM-1 con quelli di un backup da 1 MB. Usalo solo con un backup fatto da questo FM-1. Scegli il file?"
        ) { pick(Intent.ACTION_OPEN_DOCUMENT, REQ_FLASH_RESTORE, null) }
    }

    private fun runFlash(uri: Uri, restore: Boolean, image: ByteArray? = null) {
        val c = client ?: return notConnected()
        flashBusy = true
        val p = progressDialog("Riavvio dell'FM-1 in bootloader…")
        fun say(t: String) = main.post { p.second.text = t }
        Thread {
            var tool: FlashTool? = null
            var error: String? = null
            try {
                c.enterBootloader()
                Thread.sleep(400)
                main.post { client?.stop(); client = null; state = null; updateLive(); screen.clear() }
                say("Attendo il bootloader…")
                var dev = waitBootloader(null)
                tool = openTool(dev)
                val product = tool.identify()
                if (product.startsWith("UBOOT")) {
                    say("Avvio del loader…")
                    val loader = assets.open(FlashTool.LOADER_ASSET).use { it.readBytes() }
                    tool.uploadLoader(loader)
                    tool.startLoader()
                    tool.close()
                    tool = null
                    Thread.sleep(500)
                    dev = waitBootloader(dev)
                    tool = openTool(dev)
                    tool.identify()
                }
                tool.checkFlash()
                if (restore) {
                    tool.restore(image!!) { pc -> say("Scrittura e verifica… $pc%") }
                } else {
                    val data = tool.backup { pc -> say("Lettura (due passaggi)… $pc%") }
                    contentResolver.openOutputStream(uri)?.use { it.write(data) } ?: throw IOException("Impossibile scrivere il file")
                }
                say("Riavvio dell'FM-1…")
                tool.runApp()
            } catch (e: Exception) {
                error = e.message ?: "Errore"
                try {
                    tool?.runApp()
                } catch (_: Exception) {
                }
            } finally {
                tool?.close()
            }
            val err = error
            main.post {
                p.first.dismiss()
                flashBusy = false
                if (err == null) alert("Fatto", if (restore) "Ripristino completato e verificato. L'FM-1 si riavvia: poi tocca Collega." else "Backup salvato e verificato. L'FM-1 si riavvia: poi tocca Collega.")
                else alert("Operazione non riuscita", "$err\n\nSe l'FM-1 resta bloccato, spegnilo e riaccendilo.")
                main.postDelayed({ connect(false) }, 4000)
            }
        }.start()
    }

    /** Aspetta (fino a 15 s) che l'FM-1 compaia come bootloader; con [old] aspetta che si ricolleghi. */
    private fun waitBootloader(old: UsbDevice?): UsbDevice {
        val deadline = System.currentTimeMillis() + 15000
        var sawGone = old == null
        while (System.currentTimeMillis() < deadline) {
            val d = FlashTool.findBootloader(um)
            if (d == null) sawGone = true
            else if (sawGone || d.deviceName != old?.deviceName) return d
            Thread.sleep(250)
        }
        if (old != null) {
            FlashTool.findBootloader(um)?.let { return it }
        }
        throw IOException("L'FM-1 non è comparso in modalità bootloader")
    }

    /** Apre il bootloader chiedendo il permesso USB se serve (dal thread di lavoro). */
    private fun openTool(d: UsbDevice): FlashTool {
        if (!permit(d)) throw IOException("Permesso USB non concesso")
        return FlashTool(um, d)
    }

    /** Chiede il permesso USB se serve e aspetta la risposta (dal thread di lavoro). */
    private fun permit(d: UsbDevice): Boolean {
        if (um.hasPermission(d)) return true
        val latch = CountDownLatch(1)
        permissionLatch = latch
        main.post { um.requestPermission(d, permissionIntent()) }
        latch.await(60, TimeUnit.SECONDS)
        permissionLatch = null
        return um.hasPermission(d)
    }

    // ------------------------------------------------------------------ installare il firmware

    /** Il firmware incluso nell'app (lo scarica la build su GitHub), oppure null. */
    private fun bundledFirmware(): String? = try {
        assets.list("firmware")?.firstOrNull { it.endsWith(".fwsc", ignoreCase = true) }?.let { "firmware/$it" }
    } catch (_: IOException) {
        null
    }

    private fun askBundledFirmware() {
        val name = bundledFirmware() ?: return
        try {
            askFirmware(FirmwareInstaller.loadPackage(assets.open(name).use { it.readBytes() }))
        } catch (e: Exception) {
            alert("Firmware non valido", e.message ?: "Errore")
        }
    }

    private fun askFirmware(pkg: FirmwareInstaller.Package) {
        confirm(
            "Installa firmware",
            "Sull'FM-1 verrà installato ${pkg.product} (SLOOP + Big Screen).\n\n" +
                "La musica si ferma. Ci vogliono 2-3 minuti. I tuoi progetti, suoni e campioni restano, " +
                "ma per sicurezza fai prima un backup completo (Altro → Manutenzione).\n\nNon usarlo sul palco. Continuo?"
        ) {
            confirm(
                "Ultima conferma",
                "Durante l'installazione NON staccare il cavo e NON spegnere l'FM-1. Tieni il telefono carico. Installo adesso?"
            ) { runFirmware(pkg) }
        }
    }

    private fun runFirmware(pkg: FirmwareInstaller.Package) {
        flashBusy = true
        client?.stop()
        client = null
        state = null
        updateLive()
        screen.clear()
        screen.message = "Installazione firmware…"
        val p = progressDialog("Preparazione…")
        fun say(t: String) = main.post { p.second.text = t }
        Thread {
            var result: String? = null
            var error: String? = null
            try {
                Thread.sleep(500)
                result = FirmwareInstaller(um, ::permit) { say(it) }.install(pkg)
            } catch (e: Exception) {
                error = e.message ?: "Errore"
            }
            val ok = result
            val err = error
            main.post {
                p.first.dismiss()
                flashBusy = false
                if (err == null) alert("Fatto", "Firmware installato: l'FM-1 ora riporta $ok.\n\nSe il computer o il telefono non sentono l'audio USB, stacca e riattacca il cavo una volta.")
                else alert(
                    "Installazione non finita",
                    "$err\n\nSe lo schermo dell'FM-1 resta fermo: stacca e riattacca il cavo e scegli di nuovo Installa firmware, " +
                        "l'app riprende da dove si era fermata. Se non si accende più: tieni premuto OCT− mentre lo accendi (recupero USB di SLOOP)."
                )
                main.postDelayed({ connect(false) }, 2000)
            }
        }.start()
    }

    // ------------------------------------------------------------------ finestre

    private fun dialog() = AlertDialog.Builder(this)

    /** Android 8+: chiede al launcher di aggiungere l'icona alla schermata principale (l'utente conferma). */
    private fun canPinHomeIcon(): Boolean {
        if (Build.VERSION.SDK_INT < 26) return false
        val sm = getSystemService(android.content.pm.ShortcutManager::class.java) ?: return false
        return sm.isRequestPinShortcutSupported
    }

    private fun pinHomeIcon() {
        if (Build.VERSION.SDK_INT < 26) return
        try {
            val sm = getSystemService(android.content.pm.ShortcutManager::class.java) ?: return
            val launch = Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
            val info = android.content.pm.ShortcutInfo.Builder(this, "home")
                .setShortLabel(getString(R.string.app_name))
                .setIcon(android.graphics.drawable.Icon.createWithResource(this, R.mipmap.ic_launcher))
                .setIntent(launch)
                .build()
            sm.requestPinShortcut(info, null)
        } catch (e: Exception) {
            toast("Non riesco: tieni il dito sull'icona nell'elenco delle app e trascinala")
        }
    }

    private fun confirm(title: String, msg: String, yes: () -> Unit) {
        dialog().setTitle(title).setMessage(msg)
            .setPositiveButton("Sì") { _, _ -> yes() }
            .setNegativeButton("No", null)
            .show()
    }

    private fun alert(title: String, msg: String) {
        dialog().setTitle(title).setMessage(msg).setPositiveButton("OK", null).show()
    }

    private fun progressDialog(text: String): Pair<AlertDialog, TextView> {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 20f
        tv.setPadding(48, 48, 48, 48)
        val d = dialog().setView(tv).setCancelable(false).create()
        d.show()
        return Pair(d, tv)
    }

    private fun toast(t: String) {
        android.widget.Toast.makeText(this, t, android.widget.Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val ACTION_PERMISSION = "com.fm1live.app.USB_PERMISSION"
        private const val LIVE = 0
        private const val SCREEN = 1
        private const val REQ_EXPORT = 1
        private const val REQ_IMPORT = 2
        private const val REQ_FLASH_BACKUP = 3
        private const val REQ_FLASH_RESTORE = 4
        private const val REQ_FIRMWARE = 5
    }
}
