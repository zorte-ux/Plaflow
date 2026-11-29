package com.perso.garderobe

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime

/* ============================================================================
 *  ICÔNES DE L'APPLI
 *  Toutes les icônes sont des vecteurs (res/drawable/pf_*.xml), au même style
 *  « trait arrondi », et se teintent automatiquement (clair / sombre / accent).
 *  Pour changer une icône (ex : en mettre une de Flaticon), remplace simplement
 *  le fichier pf_xxx.xml / pf_xxx.png correspondant dans res/drawable.
 * ==========================================================================*/

/** Affiche une icône de l'appli, teintée comme le texte autour par défaut. */
@Composable
fun PIcon(
    @DrawableRes id: Int,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = LocalContentColor.current
) {
    Icon(painterResource(id), contentDescription = null, modifier = modifier.size(size), tint = tint)
}

/** Une icône suivie d'un texte (pour les boutons et les lignes d'info). */
@Composable
fun IconLabel(
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp,
    tint: Color = LocalContentColor.current,
    textColor: Color = Color.Unspecified,
    fontWeight: FontWeight? = null
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PIcon(icon, size = iconSize, tint = tint)
        Text(text, color = textColor, fontWeight = fontWeight)
    }
}

/** Titre de section avec une petite icône d'accent. */
@Composable
fun SectionHeader(@DrawableRes icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, size = 22.dp, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- correspondances

@DrawableRes
fun categoryIconRes(c: Category): Int = when (c) {
    Category.HAUT -> R.drawable.pf_shirt
    Category.PULL -> R.drawable.pf_sweater
    Category.MANTEAU -> R.drawable.pf_coat
    Category.BAS -> R.drawable.pf_pants
    Category.CHAUSSURES -> R.drawable.pf_shoe
    Category.ACCESSOIRE -> R.drawable.pf_scarf
}

@DrawableRes
fun accessoryIconRes(t: AccessoryType?): Int = when (t) {
    AccessoryType.BONNET -> R.drawable.pf_beanie
    AccessoryType.CASQUETTE -> R.drawable.pf_cap
    AccessoryType.LUNETTES -> R.drawable.pf_glasses
    AccessoryType.ECHARPE, null -> R.drawable.pf_scarf
    AccessoryType.COLLIER -> R.drawable.pf_necklace
    AccessoryType.CRAVATE -> R.drawable.pf_tie
    AccessoryType.GANTS -> R.drawable.pf_glove
    AccessoryType.MONTRE -> R.drawable.pf_watch
    AccessoryType.BRACELET -> R.drawable.pf_bracelet
    AccessoryType.SACOCHE -> R.drawable.pf_bag
    AccessoryType.CEINTURE -> R.drawable.pf_belt
}

/** Icône d'un vêtement : celle de son accessoire si c'en est un, sinon celle de sa catégorie. */
@DrawableRes
fun clothingIconRes(category: Category, accessoryType: AccessoryType?): Int =
    if (category == Category.ACCESSOIRE) accessoryIconRes(accessoryType) else categoryIconRes(category)

@DrawableRes
fun styleIconRes(s: Style?): Int = when (s) {
    null -> R.drawable.pf_grid
    Style.DECONTRACTE -> R.drawable.pf_coffee
    Style.TRAVAIL -> R.drawable.pf_briefcase
    Style.SPORT -> R.drawable.pf_dumbbell
    Style.SOIREE -> R.drawable.pf_wine
}

@DrawableRes
fun weatherIconRes(code: Int, snowing: Boolean): Int = when {
    snowing -> R.drawable.pf_snow
    code == 0 -> R.drawable.pf_sun
    code in 1..2 -> R.drawable.pf_partly
    code == 3 -> R.drawable.pf_cloud
    code == 45 || code == 48 -> R.drawable.pf_fog
    code in 51..67 -> R.drawable.pf_rain
    code in 71..77 -> R.drawable.pf_snow
    code in 80..82 -> R.drawable.pf_rain
    code in 95..99 -> R.drawable.pf_storm
    else -> R.drawable.pf_thermo
}

fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 5 -> "Bonne nuit"
        h < 12 -> "Bonjour"
        h < 18 -> "Bon après-midi"
        else -> "Bonsoir"
    }
}

@DrawableRes
fun greetingIconRes(): Int {
    val h = LocalTime.now().hour
    return if (h < 5 || h >= 18) R.drawable.pf_moon else R.drawable.pf_sun
}

/** Saison du jour (hémisphère nord) : sert à choisir le fond du personnage. */
enum class Season(val key: String, val label: String, @DrawableRes val iconRes: Int) {
    SPRING("spring", "Printemps", R.drawable.pf_flower),
    SUMMER("summer", "Été", R.drawable.pf_sun),
    AUTUMN("autumn", "Automne", R.drawable.pf_leaf),
    WINTER("winter", "Hiver", R.drawable.pf_snow);

    companion object {
        fun of(date: LocalDate = LocalDate.now()): Season = when (date.monthValue) {
            3, 4, 5 -> SPRING
            6, 7, 8 -> SUMMER
            9, 10, 11 -> AUTUMN
            else -> WINTER
        }
    }
}
