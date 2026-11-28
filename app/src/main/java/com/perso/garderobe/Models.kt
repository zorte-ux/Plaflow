package com.perso.garderobe

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Catégories de vêtements. */
enum class Category(val label: String) {
    HAUT("Haut"),
    PULL("Pull / veste"),
    BAS("Bas"),
    CHAUSSURES("Chaussures"),
    MANTEAU("Manteau"),
    ACCESSOIRE("Accessoire")
}

/** Styles / occasions. */
enum class Style(val label: String) {
    DECONTRACTE("Décontracté"),
    TRAVAIL("Travail"),
    SPORT("Sport"),
    SOIREE("Soirée")
}

/** Type d'accessoire (catégorie « Accessoire »). */
enum class AccessoryType(val label: String, val emoji: String) {
    BONNET("Bonnet", "🧶"),
    ECHARPE("Écharpe", "🧣"),
    CASQUETTE("Casquette", "🧢"),
    SACOCHE("Sacoche", "👜")
}

/**
 * Un vêtement de la garde-robe. warmth : 1 (très léger) à 5 (très chaud).
 * favorite = coup de cœur, dirty = au sale (exclu des suggestions),
 * wornCount / lastWorn (jour depuis 1970) = historique, photoRev > 0 = une photo existe.
 */
data class Clothing(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: Category,
    val colorName: String,
    val colorArgb: Int,
    val size: String,
    val warmth: Int,
    val waterproof: Boolean,
    val style: Style,
    val favorite: Boolean = false,
    val dirty: Boolean = false,
    val wornCount: Int = 0,
    val lastWorn: Long = 0L,
    val photoRev: Int = 0,
    val accessoryType: AccessoryType? = null
) {
    /** Les chaussures, casquettes et sacoches n'ont pas de notion de chaleur. */
    val hasWarmth: Boolean
        get() = !(category == Category.CHAUSSURES ||
            (category == Category.ACCESSOIRE &&
                (accessoryType == AccessoryType.CASQUETTE || accessoryType == AccessoryType.SACOCHE)))

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("category", category.name)
        put("colorName", colorName)
        put("colorArgb", colorArgb)
        put("size", size)
        put("warmth", warmth)
        put("waterproof", waterproof)
        put("style", style.name)
        put("favorite", favorite)
        put("dirty", dirty)
        put("wornCount", wornCount)
        put("lastWorn", lastWorn)
        put("photoRev", photoRev)
        accessoryType?.let { put("accessoryType", it.name) }
    }

    companion object {
        fun fromJson(o: JSONObject): Clothing = Clothing(
            id = o.optString("id", UUID.randomUUID().toString()),
            name = o.optString("name", "Sans nom"),
            category = runCatching { Category.valueOf(o.getString("category")) }
                .getOrDefault(Category.HAUT),
            colorName = o.optString("colorName", ""),
            colorArgb = o.optInt("colorArgb", 0xFF808080.toInt()),
            size = o.optString("size", ""),
            warmth = o.optInt("warmth", 2).coerceIn(1, 5),
            waterproof = o.optBoolean("waterproof", false),
            style = runCatching { Style.valueOf(o.getString("style")) }
                .getOrDefault(Style.DECONTRACTE),
            favorite = o.optBoolean("favorite", false),
            dirty = o.optBoolean("dirty", false),
            wornCount = o.optInt("wornCount", 0),
            lastWorn = o.optLong("lastWorn", 0L),
            photoRev = o.optInt("photoRev", 0),
            accessoryType = runCatching { AccessoryType.valueOf(o.getString("accessoryType")) }.getOrNull()
        )
    }
}

fun List<Clothing>.toJsonArray(): JSONArray {
    val arr = JSONArray()
    forEach { arr.put(it.toJson()) }
    return arr
}

fun parseWardrobe(text: String): List<Clothing> {
    val arr = JSONArray(text)
    return (0 until arr.length()).map { Clothing.fromJson(arr.getJSONObject(it)) }
}

/** Un lieu (ville saisie ou position GPS). */
data class Place(val name: String, val lat: Double, val lon: Double)

/** Météo du moment + résumé de la journée. */
data class Weather(
    val city: String,
    val temperature: Double,   // °C réels
    val feelsLike: Double,     // °C ressentis
    val precipitation: Double, // mm en ce moment
    val snowfall: Double,      // cm en ce moment
    val windKmh: Double,
    val code: Int,             // code météo WMO
    val tempMin: Double,
    val tempMax: Double,
    val rainSumToday: Double,  // mm prévus sur la journée
    val rainChance: Double = 0.0 // probabilité max de pluie aujourd'hui (%)
) {
    val isSnowing: Boolean
        get() = snowfall > 0.0 || code in 71..77 || code in 85..86

    val isRaining: Boolean
        get() = precipitation > 0.1 || rainSumToday >= Rules.RAIN_DAY_MM ||
            rainChance >= Rules.RAIN_CHANCE_PCT ||
            code in 51..67 || code in 80..82 || code in 95..99
}
