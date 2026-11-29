package com.perso.garderobe

import android.graphics.Color as AColor
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/* ============================================================================
 *  ★ FICHIER DES RÈGLES DE TENUE ★
 *  Tout ce que tu peux vouloir régler se trouve dans l'objet "Rules" juste
 *  en dessous. Chaque ligne est commentée. Après modification : recompile.
 *
 *  Principe : le moteur essaie toutes les combinaisons
 *      haut + (pull/veste ou rien) + (manteau ou rien) + bas + chaussures
 *  leur donne un SCORE (plus c'est haut, mieux c'est) et garde la meilleure.
 *  Un peu de hasard (RANDOMNESS) permet de varier les propositions.
 *  Les vêtements "au sale" ne sont jamais proposés.
 * ==========================================================================*/
object Rules {

    // ---------- 1. TEMPÉRATURE DE RÉFÉRENCE ----------
    /** Part du ressenti actuel dans la température utilisée (0.6 = 60 %). */
    const val WEIGHT_NOW = 0.6
    /** Part de la moyenne (min+max)/2 de la journée (le reste). */
    const val WEIGHT_DAY_MEAN = 0.4

    fun effectiveTemperature(w: Weather): Double {
        val dayMean = (w.tempMin + w.tempMax) / 2.0
        return WEIGHT_NOW * w.feelsLike + WEIGHT_DAY_MEAN * dayMean
    }

    // ---------- 2. CHALEUR VISÉE ----------
    /**
     * Chaleur totale visée pour le haut du corps = haut + pull + manteau
     * (chaque vêtement vaut 1 à 5). Modifie les seuils (°C) et les valeurs à ta guise.
     */
    fun targetUpperWarmth(t: Double): Int = when {
        t >= 26 -> 1   // très chaud : un seul haut léger
        t >= 21 -> 2
        t >= 16 -> 3
        t >= 11 -> 5
        t >= 6 -> 7
        t >= 1 -> 9
        else -> 11     // grand froid : plusieurs couches
    }

    /** Chaleur visée pour le bas (pantalon/short). Les chaussures n'ont pas de chaleur. */
    fun targetLowerWarmth(t: Double): Int = when {
        t >= 24 -> 1
        t >= 14 -> 2
        t >= 5 -> 3
        else -> 4
    }

    /** Points perdus par point d'écart avec la chaleur visée (haut / bas). */
    const val W_UPPER_WARMTH = 10.0
    const val W_LOWER_WARMTH = 4.0

    /** Au-dessus de cette température, un manteau est pénalisé. */
    const val COAT_UNNECESSARY_ABOVE = 18.0
    const val PENALTY_COAT_WHEN_WARM = 12.0

    // ---------- 3. PLUIE / NEIGE ----------
    /** Pluie cumulée prévue (mm) à partir de laquelle on considère "il va pleuvoir". */
    const val RAIN_DAY_MM = 1.0
    /** Probabilité de pluie (%) à partir de laquelle on prévoit de l'imperméable. */
    const val RAIN_CHANCE_PCT = 50.0
    /** Bonus si le manteau OU le pull/veste est imperméable quand il pleut. */
    const val BONUS_WATERPROOF_OUTER = 20.0
    /** Malus s'il pleut et qu'aucune couche extérieure n'est imperméable. */
    const val PENALTY_RAIN_NO_COVER = 25.0
    const val BONUS_WATERPROOF_SHOES = 12.0
    const val PENALTY_SNOW_SHOES = 15.0

    // ---------- 4. COULEURS ----------
    /** Nombre maximum de teintes vives différentes dans la tenue. */
    const val MAX_VIVID_COLORS = 2
    const val BONUS_NEUTRAL = 3.0          // par vêtement neutre
    const val BONUS_MONOCHROME = 4.0       // plusieurs pièces de la même teinte vive
    const val PENALTY_TOO_MANY_VIVID = 30.0 // par teinte vive en trop
    const val PENALTY_CLASH = 25.0         // deux teintes vives qui jurent
    const val PENALTY_COMPLEMENTARY = 5.0  // deux teintes opposées : acceptable, léger malus
    /** Écart de teinte (degrés, 0-180) considéré comme "même teinte". */
    const val ANALOGOUS_MAX = 40f
    /** Écart de teinte à partir duquel deux couleurs sont "complémentaires". */
    const val COMPLEMENTARY_MIN = 150f

    // ---------- 5. FAVORIS ET ROTATION ----------
    /** Bonus par vêtement favori (❤) dans la tenue. */
    const val BONUS_FAVORITE = 3.0
    /** Un vêtement porté il y a moins de RECENT_DAYS jours (2 = aujourd'hui ou hier) est pénalisé. */
    const val RECENT_DAYS = 2
    const val PENALTY_RECENT = 10.0

    // ---------- 6. DIVERS ----------
    /** Hasard ajouté au score (en points) pour varier les propositions. 0 = toujours la même. */
    const val RANDOMNESS = 8.0
    /** Sous cette température (°C), on propose un bonnet. */
    const val BONNET_BELOW = 6.0
    /** Sous cette température (°C), on propose une écharpe. */
    const val ECHARPE_BELOW = 8.0
    /** À partir de cette température (°C) et avec du soleil, on propose une casquette. */
    const val CASQUETTE_FROM = 22.0
    /** Sous cette température (°C), on propose des gants. */
    const val GANTS_BELOW = 5.0
    /** À partir de cette température (°C) et avec du soleil, on propose des lunettes. */
    const val LUNETTES_FROM = 10.0
    /** Sacoche, ceinture, montre, bracelet, collier : toujours proposés si tu en as (false = jamais). */
    const val ACCESSORIES_ALWAYS = true
    /** Vent (km/h) à partir duquel on le mentionne. */
    const val WIND_MENTION = 30.0

    // ---------- Fonctions de score (modifiables aussi) ----------

    /** Bonus/malus propres à un vêtement : favori, porté récemment. today = jour depuis 1970. */
    fun itemScore(c: Clothing, today: Long): Double {
        var s = 0.0
        if (c.favorite) s += BONUS_FAVORITE
        if (c.lastWorn > 0L && today - c.lastWorn < RECENT_DAYS) s -= PENALTY_RECENT
        return s
    }

    fun upperScore(
        temp: Double, wet: Boolean,
        top: Clothing, layer: Clothing?, coat: Clothing?
    ): Double {
        var s = 0.0
        val total = top.warmth + (layer?.warmth ?: 0) + (coat?.warmth ?: 0)
        s -= abs(total - targetUpperWarmth(temp)) * W_UPPER_WARMTH
        if (coat != null && temp >= COAT_UNNECESSARY_ABOVE) s -= PENALTY_COAT_WHEN_WARM
        if (wet) {
            val covered = coat?.waterproof == true || layer?.waterproof == true
            s += if (covered) BONUS_WATERPROOF_OUTER else -PENALTY_RAIN_NO_COVER
        }
        return s
    }

    fun lowerScore(
        temp: Double, raining: Boolean, snowing: Boolean,
        bottom: Clothing, shoes: Clothing
    ): Double {
        var s = 0.0
        val target = targetLowerWarmth(temp)
        s -= abs(bottom.warmth - target) * W_LOWER_WARMTH
        if ((raining || snowing) && shoes.waterproof) s += BONUS_WATERPROOF_SHOES
        if (snowing && !shoes.waterproof) s -= PENALTY_SNOW_SHOES
        return s
    }

    /** Une couleur est "neutre" (noir, blanc, gris, beige, marine, denim, kaki...) ou "vive". */
    fun colorInfo(argb: Int): ColorInfo {
        val hsv = FloatArray(3)
        AColor.colorToHSV(argb, hsv)
        val h = hsv[0]
        val s = hsv[1]
        val v = hsv[2]
        val neutral = when {
            v < 0.22f -> true                              // noir
            s < 0.15f -> true                              // blanc, gris
            h in 15f..50f && s < 0.55f -> true             // beige, camel, marron
            h in 200f..250f && v < 0.65f -> true           // marine, denim
            h in 60f..90f && s < 0.55f && v < 0.6f -> true // kaki
            else -> false
        }
        return ColorInfo(neutral, h)
    }

    fun hueDistance(a: Float, b: Float): Float {
        val d = abs(a - b)
        return if (d > 180f) 360f - d else d
    }

    /** Teintes vives distinctes (les teintes proches comptent pour une seule). */
    fun vividHues(infos: List<ColorInfo>): List<Float> {
        val hues = ArrayList<Float>()
        for (c in infos) {
            if (!c.neutral && hues.none { hueDistance(it, c.hue) <= ANALOGOUS_MAX }) hues.add(c.hue)
        }
        return hues
    }

    fun colorScore(infos: List<ColorInfo>): Double {
        var s = infos.count { it.neutral } * BONUS_NEUTRAL
        val vividCount = infos.count { !it.neutral }
        val hues = vividHues(infos)
        if (vividCount >= 2 && hues.size == 1) s += BONUS_MONOCHROME
        if (hues.size > MAX_VIVID_COLORS) s -= (hues.size - MAX_VIVID_COLORS) * PENALTY_TOO_MANY_VIVID
        for (i in hues.indices) {
            for (j in i + 1 until hues.size) {
                val d = hueDistance(hues[i], hues[j])
                s -= if (d >= COMPLEMENTARY_MIN) PENALTY_COMPLEMENTARY else PENALTY_CLASH
            }
        }
        return s
    }
}

data class ColorInfo(val neutral: Boolean, val hue: Float)

data class Outfit(
    val top: Clothing,
    val layer: Clothing?,
    val coat: Clothing?,
    val bottom: Clothing,
    val shoes: Clothing,
    val accessories: List<Clothing>,
    val explanation: String
) {
    val signature: String
        get() = listOf(top.id, layer?.id ?: "-", coat?.id ?: "-", bottom.id, shoes.id).joinToString("|")

    /** Les pièces de la tenue, rangées de la tête aux pieds. [role] = rôle joué dans la tenue. */
    fun slots(): List<Slot> {
        val list = mutableListOf<Pair<Int, Slot>>()
        list.add(roleOrder(Category.HAUT, null) to Slot("Haut", top, Category.HAUT))
        layer?.let { list.add(roleOrder(Category.PULL, null) to Slot("Pull / veste", it, Category.PULL)) }
        coat?.let { list.add(roleOrder(Category.MANTEAU, null) to Slot("Manteau", it, Category.MANTEAU)) }
        list.add(roleOrder(Category.BAS, null) to Slot("Bas", bottom, Category.BAS))
        list.add(roleOrder(Category.CHAUSSURES, null) to Slot("Chaussures", shoes, Category.CHAUSSURES))
        accessories.forEach {
            list.add(accessoryOrder(it.accessoryType) to Slot(it.accessoryType?.label ?: "Accessoire", it, Category.ACCESSOIRE))
        }
        return list.sortedBy { it.first }.map { it.second }
    }
}

/** Une pièce de la tenue : son libellé, le vêtement et le rôle qu'il joue. */
data class Slot(val label: String, val item: Clothing, val role: Category)

sealed class OutfitResult {
    data class Ok(val outfit: Outfit) : OutfitResult()
    data class Missing(val message: String) : OutfitResult()
}

/** Un conseil météo : icône + texte. */
data class Tip(val icon: Int, val text: String)

object OutfitEngine {

    private class Candidate(
        val top: Clothing,
        val layer: Clothing?,
        val coat: Clothing?,
        val bottom: Clothing,
        val shoes: Clothing
    ) {
        val signature: String
            get() = listOf(top.id, layer?.id ?: "-", coat?.id ?: "-", bottom.id, shoes.id).joinToString("|")
    }

    /**
     * Compose une tenue. [exclude] = signatures déjà proposées (pour "Autre proposition").
     * [today] = jour actuel (jours depuis 1970) pour la rotation des vêtements portés.
     * Peut être lent avec une énorme garde-robe : appeler hors du thread principal.
     */
    fun suggest(
        wardrobe: List<Clothing>,
        weather: Weather,
        style: Style?,
        exclude: Set<String>,
        today: Long
    ): OutfitResult {
        val pool = wardrobe.filter { !it.dirty && (style == null || it.hasStyle(style)) }
        val context = buildString {
            if (style != null) append(" pour le style « ${style.label} »")
            if (wardrobe.any { it.dirty }) append(" (vêtements au sale exclus)")
        }

        val tops = pool.filter { it.hasCategory(Category.HAUT) }
        val bottoms = pool.filter { it.hasCategory(Category.BAS) }
        val shoes = pool.filter { it.hasCategory(Category.CHAUSSURES) }
        if (tops.isEmpty()) return OutfitResult.Missing("Aucun haut disponible$context. Ajoute-en dans ta garde-robe.")
        if (bottoms.isEmpty()) return OutfitResult.Missing("Aucun bas disponible$context. Ajoute-en dans ta garde-robe.")
        if (shoes.isEmpty()) return OutfitResult.Missing("Aucune paire de chaussures disponible$context.")

        val layers: List<Clothing?> = listOf<Clothing?>(null) + pool.filter { it.hasCategory(Category.PULL) }
        val coats: List<Clothing?> = listOf<Clothing?>(null) + pool.filter { it.hasCategory(Category.MANTEAU) }

        val temp = Rules.effectiveTemperature(weather)
        val raining = weather.isRaining
        val snowing = weather.isSnowing
        val wet = raining || snowing
        // toutes les couleurs de chaque vêtement comptent (ex : un t-shirt rayé blanc + marine)
        val infos = pool.associate { p -> p.id to p.colors.map { Rules.colorInfo(it.argb) } }
        val itemScores = pool.associate { it.id to Rules.itemScore(it, today) }

        fun search(ignoreExclude: Boolean): Candidate? {
            var best: Candidate? = null
            var bestScore = Double.NEGATIVE_INFINITY
            for (top in tops) for (layer in layers) for (coat in coats) {
                if (layer != null && layer.id == top.id) continue
                if (coat != null && (coat.id == top.id || coat.id == layer?.id)) continue
                val upper = Rules.upperScore(temp, wet, top, layer, coat) +
                    itemScores.getValue(top.id) +
                    (layer?.let { itemScores.getValue(it.id) } ?: 0.0) +
                    (coat?.let { itemScores.getValue(it.id) } ?: 0.0)
                for (bottom in bottoms) for (shoe in shoes) {
                    if (bottom.id == layer?.id || bottom.id == coat?.id) continue
                    if (shoe.id == top.id || shoe.id == bottom.id || shoe.id == layer?.id || shoe.id == coat?.id) continue
                    val colors = Rules.colorScore(
                        listOfNotNull(top, layer, coat, bottom, shoe).flatMap { infos.getValue(it.id) }
                    )
                    val score = upper +
                        Rules.lowerScore(temp, raining, snowing, bottom, shoe) +
                        itemScores.getValue(bottom.id) +
                        itemScores.getValue(shoe.id) +
                        colors +
                        Random.nextDouble() * Rules.RANDOMNESS
                    if (score > bestScore) {
                        val cand = Candidate(top, layer, coat, bottom, shoe)
                        if (ignoreExclude || cand.signature !in exclude) {
                            best = cand
                            bestScore = score
                        }
                    }
                }
            }
            return best
        }

        val best = search(false) ?: search(true)
            ?: return OutfitResult.Missing("Impossible de composer une tenue.")

        val base = listOfNotNull(best.top, best.layer, best.coat, best.bottom, best.shoes)

        // Accessoires : pris dans toute la garde-robe (hors "au sale"), sans filtre de style.
        val baseIds = base.map { it.id }.toSet()
        val accPool = wardrobe.filter { !it.dirty && it.hasCategory(Category.ACCESSOIRE) && it.id !in baseIds }
        val sunny = weather.code <= 2 && !wet
        val accessories = mutableListOf<Clothing>()
        fun colorsOf(list: List<Clothing>) = list.flatMap { c -> c.colors.map { Rules.colorInfo(it.argb) } }
        fun add(type: AccessoryType, legacyScarf: Boolean = false) {
            val options = accPool.filter {
                it.accessoryType == type || (legacyScarf && it.accessoryType == null && it.warmth >= 2)
            }
            val choice = options.maxByOrNull { acc ->
                Rules.colorScore(colorsOf(base + accessories + acc)) +
                    (if (acc.favorite) Rules.BONUS_FAVORITE else 0.0) + Random.nextDouble()
            }
            if (choice != null) accessories.add(choice)
        }
        if (temp < Rules.BONNET_BELOW) add(AccessoryType.BONNET)
        // les anciens accessoires sans type comptent comme des écharpes
        if (temp < Rules.ECHARPE_BELOW) add(AccessoryType.ECHARPE, legacyScarf = true)
        if (temp < Rules.GANTS_BELOW) add(AccessoryType.GANTS)
        if (temp >= Rules.CASQUETTE_FROM && sunny) add(AccessoryType.CASQUETTE)
        if (temp >= Rules.LUNETTES_FROM && sunny) add(AccessoryType.LUNETTES)
        if (style == Style.TRAVAIL || style == Style.SOIREE) add(AccessoryType.CRAVATE)
        if (Rules.ACCESSORIES_ALWAYS) {
            listOf(
                AccessoryType.SACOCHE, AccessoryType.CEINTURE, AccessoryType.MONTRE,
                AccessoryType.BRACELET, AccessoryType.COLLIER
            ).forEach { add(it) }
        }

        val explanation = explain(weather, temp, best, colorsOf(base + accessories))
        return OutfitResult.Ok(
            Outfit(best.top, best.layer, best.coat, best.bottom, best.shoes, accessories, explanation)
        )
    }

    /** Petits conseils pratiques selon la météo (affichés sur l'écran Tenue). */
    fun tips(w: Weather, temp: Double): List<Tip> {
        val t = mutableListOf<Tip>()
        if (w.isSnowing) {
            t.add(Tip(R.drawable.pf_snow, "Neige : privilégie des chaussures imperméables."))
        } else if (w.isRaining) {
            val pct = if (w.rainChance > 0.0) " (${w.rainChance.roundToInt()} %)" else ""
            t.add(Tip(R.drawable.pf_umbrella, "Pluie probable$pct : prends un parapluie."))
        }
        if (temp < 5) t.add(Tip(R.drawable.pf_scarf, "Il fait très froid : bonnet, écharpe et gants si tu en as."))
        if (temp >= 26 && w.code <= 1) t.add(Tip(R.drawable.pf_glasses, "Grand soleil : lunettes de soleil et crème solaire."))
        if (w.windKmh >= Rules.WIND_MENTION) {
            t.add(Tip(R.drawable.pf_wind, "Vent soutenu (${w.windKmh.roundToInt()} km/h) : une couche coupe-vent aide."))
        }
        val spread = w.tempMax - w.tempMin
        if (spread >= 10) {
            t.add(Tip(R.drawable.pf_thermo, "${spread.roundToInt()}° d'écart dans la journée : prévois une couche facile à enlever."))
        }
        return t
    }

    private fun explain(w: Weather, temp: Double, c: Candidate, infos: List<ColorInfo>): String {
        val weatherBits = mutableListOf<String>()
        if (w.isSnowing) weatherBits.add("de la neige") else if (w.isRaining) weatherBits.add("de la pluie")
        if (w.windKmh >= Rules.WIND_MENTION) weatherBits.add("du vent")

        val sb = StringBuilder("Ressenti ${w.feelsLike.roundToInt()}°C")
        if (weatherBits.isNotEmpty()) sb.append(" avec ").append(weatherBits.joinToString(" et "))
        sb.append(" : ")

        val details = mutableListOf<String>()
        val extra = (if (c.layer != null) 1 else 0) + (if (c.coat != null) 1 else 0)
        details.add(
            when (extra) {
                0 -> "un seul haut"
                1 -> "un haut + 1 couche"
                else -> "un haut + 2 couches"
            }
        )
        val total = c.top.warmth + (c.layer?.warmth ?: 0) + (c.coat?.warmth ?: 0)
        details.add("chaleur $total pour ${Rules.targetUpperWarmth(temp)} visés")

        if (w.isRaining || w.isSnowing) {
            val covered = c.coat?.waterproof == true || c.layer?.waterproof == true
            details.add(if (covered) "protection imperméable" else "pense au parapluie")
            if (c.shoes.waterproof) details.add("chaussures imperméables")
        }

        val hues = Rules.vividHues(infos)
        details.add(
            when {
                hues.isEmpty() -> "palette sobre (couleurs neutres)"
                hues.size == 1 -> "une touche de couleur sur une base harmonieuse"
                else -> "deux teintes qui s'accordent"
            }
        )
        sb.append(details.joinToString(", ")).append(".")
        return sb.toString()
    }
}
