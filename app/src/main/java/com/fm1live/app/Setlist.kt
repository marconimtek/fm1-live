package com.fm1live.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * La scaletta: l'ordine dei brani e il backup SLOOP di ciascuno, nella memoria interna dell'app
 * (funziona senza internet). Ogni brano e' un file "sloop-backup" apribile anche dall'editor web di SLOOP.
 */
class Setlist(context: Context) {

    class Song(val id: String, var name: String)

    private val dir = File(context.filesDir, "songs").apply { mkdirs() }
    private val index = File(context.filesDir, "setlist.json")
    val songs = ArrayList<Song>()

    init {
        load()
    }

    private fun load() {
        songs.clear()
        if (!index.exists()) return
        try {
            val a = JSONArray(index.readText())
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val s = Song(o.getString("id"), o.getString("name"))
                if (fileOf(s).exists()) songs.add(s)
            }
        } catch (_: Exception) {
        }
    }

    fun save() {
        val a = JSONArray()
        for (s in songs) a.put(JSONObject().put("id", s.id).put("name", s.name))
        val tmp = File(index.path + ".tmp")
        tmp.writeText(a.toString())
        tmp.renameTo(index)
    }

    fun fileOf(s: Song) = File(dir, s.id + ".json")

    fun add(name: String, backup: JSONObject): Song {
        val s = Song("s" + System.currentTimeMillis(), name)
        write(s, backup)
        songs.add(s)
        save()
        return s
    }

    fun write(s: Song, backup: JSONObject) {
        val tmp = File(dir, s.id + ".tmp")
        tmp.writeText(backup.toString())
        tmp.renameTo(fileOf(s))
    }

    fun read(s: Song): JSONObject = JSONObject(fileOf(s).readText())

    fun remove(i: Int) {
        val s = songs.removeAt(i)
        fileOf(s).delete()
        save()
    }

    fun move(i: Int, delta: Int): Int {
        val j = i + delta
        if (i !in songs.indices || j !in songs.indices) return i
        val s = songs.removeAt(i)
        songs.add(j, s)
        save()
        return j
    }
}
