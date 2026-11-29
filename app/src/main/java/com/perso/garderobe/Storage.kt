package com.perso.garderobe

import android.content.Context
import android.net.Uri
import java.io.File

/** Stockage local : garde-robe en JSON dans un fichier interne + ville dans les préférences. */
class Storage(private val context: Context) {

    private val file: File get() = File(context.filesDir, "wardrobe.json")
    private val prefs get() = context.getSharedPreferences("garderobe", Context.MODE_PRIVATE)

    fun loadWardrobe(): List<Clothing> = try {
        if (file.exists()) parseWardrobe(file.readText()) else emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    fun saveWardrobe(list: List<Clothing>) {
        file.writeText(list.toJsonArray().toString(2))
    }

    /** Écrit la sauvegarde JSON à l'endroit choisi par l'utilisateur. */
    fun exportTo(uri: Uri, list: List<Clothing>) {
        val out = context.contentResolver.openOutputStream(uri) ?: error("Impossible d'écrire le fichier")
        out.use { it.write(list.toJsonArray().toString(2).toByteArray()) }
    }

    /** Lit une sauvegarde JSON. */
    fun importFrom(uri: Uri): List<Clothing> {
        val input = context.contentResolver.openInputStream(uri) ?: error("Fichier illisible")
        val text = input.bufferedReader().use { it.readText() }
        return parseWardrobe(text)
    }

    /** Thème : 0 = automatique, 1 = clair, 2 = sombre. */
    fun loadTheme(): Int = prefs.getInt("theme", 0)

    fun saveTheme(mode: Int) {
        prefs.edit().putInt("theme", mode).apply()
    }

    /** Couleur principale de l'appli (ARGB). Par défaut : indigo. */
    fun loadAccent(): Int = prefs.getInt("accent", 0xFF4F46E5.toInt())

    fun saveAccent(argb: Int) {
        prefs.edit().putInt("accent", argb).apply()
    }

    /** Fond noir pur en mode sombre (écrans OLED). */
    fun loadAmoled(): Boolean = prefs.getBoolean("amoled", false)

    fun saveAmoled(on: Boolean) {
        prefs.edit().putBoolean("amoled", on).apply()
    }

    fun loadPlace(): Place? {
        val name = prefs.getString("place_name", null) ?: return null
        val lat = prefs.getString("place_lat", null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString("place_lon", null)?.toDoubleOrNull() ?: return null
        return Place(name, lat, lon)
    }

    fun savePlace(p: Place?) {
        val e = prefs.edit()
        if (p == null) {
            e.remove("place_name").remove("place_lat").remove("place_lon")
        } else {
            e.putString("place_name", p.name)
            e.putString("place_lat", p.lat.toString())
            e.putString("place_lon", p.lon.toString())
        }
        e.apply()
    }
}
