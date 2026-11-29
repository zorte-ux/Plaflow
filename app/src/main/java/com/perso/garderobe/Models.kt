package com.perso.garderobe

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Catégories de vêtements (dans l'ordre tête → pieds). */
enum class Category(val label: String) {
    HAUT("Haut"),
    PULL("Pull / veste"),
    MANTEAU("Manteau"),
    BAS("Bas"),
    CHAUSSURES("Chaussures"),
    ACCESSOIRE("Accessoire")
}

/** Styles / occasions. */
enum class Style(val label: String) {
    DECONTRACTE("Décontracté"),
    TRAVAIL("Travail"),
    SPORT("Sport"),
    SOIREE("Soirée")
}

/** Type d'accessoire (catégorie « Accessoire »), dans l'ordre d'affichage du formulaire. */
enum class AccessoryType(val label: String) {
    BONNET("Bonnet"),
    CASQUETTE("Casquette"),
    LUNETTES("Lunettes"),
    ECHARPE("Écharpe"),
    COLLIER("Collier"),
    CRAVATE("Cravate"),
    GANTS("Gants"),
    MONTRE("Montre"),
    BRACELET("Bracelet"),
    SACOCHE("Sacoche"),
    CEINTURE("Ceinture")
}

/** Rang "tête → pieds" d'un accessoire (plus petit = plus haut sur le corps). */
fun accessoryOrder(t: AccessoryType?): Int = when (t) {
    AccessoryType.BONNET -> 0
    AccessoryType.CASQUETTE -> 1
    AccessoryType.LUNETTES -> 2
    AccessoryType.ECHARPE, null -> 10
    AccessoryType.COLLIER -> 11
    AccessoryType.CRAVATE -> 12
    AccessoryType.MONTRE -> 30
    AccessoryType.BRACELET -> 31
    AccessoryType.GANTS -> 32
    AccessoryType.SACOCHE -> 33
    AccessoryType.CEINTURE -> 40
}

/** Rang "tête → pieds" d'une catégorie (accessoire : selon son type). */
fun roleOrder(c: Category, t: AccessoryType?): Int = when (c) {
    Category.HAUT -> 20
    Category.PULL -> 21
    Category.MANTEAU -> 22
    Category.BAS -> 50
    Category.CHAUSSURES -> 60
    Category.ACCESSOIRE -> accessoryOrder(t)
}

/** Une couleur nommée. */
data class ColorSpot(val name: String, val argb: Int)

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
    val accessoryType: AccessoryType? = null,
    /** Autres catégories possibles (ex : un sweat = Haut + Pull / veste). */
    val extraCategories: List<Category> = emptyList(),
    /** Autres couleurs (la 1re couleur est colorName / colorArgb). */
    val extraColors: List<ColorSpot> = emptyList(),
    /** Autres styles possibles (ex : un blazer = Travail + Soirée). Le 1er style est [style]. */
    val extraStyles: List<Style> = emptyList()
) {
    /** Tous les styles, le principal en premier. */
    val styles: List<Style>
        get() = (listOf(style) + extraStyles).distinct()

    fun hasStyle(s: Style): Boolean = s in styles

    /** "Travail · Soirée" */
    val styleLabel: String
        get() = styles.joinToString(" · ") { it.label }

    /** Toutes les catégories, la principale en premier. */
    val categories: List<Category>
        get() = (listOf(category) + extraCategories).distinct()

    /** Toutes les couleurs, la principale en premier. */
    val colors: List<ColorSpot>
        get() = listOf(ColorSpot(colorName, colorArgb)) + extraColors

    fun hasCategory(c: Category): Boolean = c in categories

    /** "Haut + Pull / veste", ou "Bonnet" pour un accessoire typé. */
    val categoryLabel: String
        get() = categories.joinToString(" + ") {
            if (it == Category.ACCESSOIRE) (accessoryType?.label ?: it.label) else it.label
        }

    /** "Blanc / Marine" */
    val colorLabel: String
        get() = colors.joinToString(" / ") { it.name.ifBlank { "?" } }

    /** Position tête → pieds (pour l'ordre d'affichage de la garde-robe). */
    fun bodyOrder(): Int = categories.minOf { roleOrder(it, accessoryType) }

    /** Seuls les vêtements chauds ont une chaleur : pas les chaussures ni la plupart des accessoires. */
    val hasWarmth: Boolean
        get() = categories.any {
            it == Category.HAUT || it == Category.PULL || it == Category.BAS || it == Category.MANTEAU
        } || (Category.ACCESSOIRE in categories &&
            (accessoryType == null || accessoryType == AccessoryType.BONNET ||
                accessoryType == AccessoryType.ECHARPE || accessoryType == AccessoryType.GANTS))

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
        if (extraCategories.isNotEmpty()) {
            put("extraCategories", JSONArray().apply { extraCategories.forEach { put(it.name) } })
        }
        if (extraStyles.isNotEmpty()) {
            put("extraStyles", JSONArray().apply { extraStyles.forEach { put(it.name) } })
        }
        if (extraColors.isNotEmpty()) {
            put("extraColors", JSONArray().apply {
                extraColors.forEach { put(JSONObject().put("name", it.name).put("argb", it.argb)) }
            })
        }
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
            accessoryType = runCatching { AccessoryType.valueOf(o.getString("accessoryType")) }.getOrNull(),
            extraCategories = o.optJSONArray("extraCategories")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    runCatching { Category.valueOf(arr.getString(i)) }.getOrNull()
                }
            } ?: emptyList(),
            extraStyles = o.optJSONArray("extraStyles")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    runCatching { Style.valueOf(arr.getString(i)) }.getOrNull()
                }
            } ?: emptyList(),
            extraColors = o.optJSONArray("extraColors")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { c -> ColorSpot(c.optString("name", ""), c.optInt("argb", 0xFF808080.toInt())) }
                }
            } ?: emptyList()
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
