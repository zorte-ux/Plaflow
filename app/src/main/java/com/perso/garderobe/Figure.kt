package com.perso.garderobe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ============================================================================
 *  VUE SCHÉMA : un petit personnage habillé avec la tenue proposée.
 *  Le dessin se fait dans un repère "virtuel" de 200 x 460 (centre x = 100),
 *  mis à l'échelle automatiquement. Chaque vêtement est dessiné avec sa couleur
 *  et repéré par un numéro (le même que dans la liste en dessous).
 * ==========================================================================*/

private const val FIG_W = 200f
private const val FIG_H = 460f
private const val FIG_HEIGHT_DP = 400f

/** Emplacement (repère virtuel) de la pastille numérotée de chaque pièce. */
private fun badgeSpot(role: Category, type: AccessoryType?): Offset = when (role) {
    Category.HAUT -> Offset(100f, 132f)
    Category.PULL -> Offset(76f, 170f)
    Category.MANTEAU -> Offset(76f, 225f)
    Category.BAS -> Offset(81f, 320f)
    Category.CHAUSSURES -> Offset(150f, 426f)
    Category.ACCESSOIRE -> when (type) {
        AccessoryType.BONNET -> Offset(142f, 20f)
        AccessoryType.CASQUETTE -> Offset(152f, 36f)
        AccessoryType.LUNETTES -> Offset(56f, 44f)
        AccessoryType.COLLIER -> Offset(124f, 100f)
        AccessoryType.CRAVATE -> Offset(128f, 160f)
        AccessoryType.MONTRE -> Offset(24f, 226f)
        AccessoryType.BRACELET -> Offset(178f, 222f)
        AccessoryType.GANTS -> Offset(178f, 256f)
        AccessoryType.SACOCHE -> Offset(172f, 214f)
        AccessoryType.CEINTURE -> Offset(100f, 208f)
        else -> Offset(62f, 78f) // écharpe (ou ancien accessoire sans type)
    }
}

/** Manches courtes si le nom ressemble à un t-shirt, un polo, un débardeur... */
private fun isShortSleeve(c: Clothing): Boolean {
    val n = c.name.lowercase()
    return listOf("t-shirt", "tshirt", "tee-shirt", "débardeur", "debardeur", "polo").any { n.contains(it) }
}

/** Jambes courtes si le nom contient "short" ou "bermuda". */
private fun isShorts(c: Clothing): Boolean {
    val n = c.name.lowercase()
    return n.contains("short") || n.contains("bermuda")
}

@Composable
fun OutfitFigure(o: Outfit, modifier: Modifier = Modifier) {
    // contour fixe (foncé) : le personnage reste lisible quel que soit le décor
    val outline = Color(0xFF2B2B3A).copy(alpha = 0.6f)
    val s = FIG_HEIGHT_DP / FIG_H
    val season = remember { Season.of() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        SeasonBackdrop(season, Modifier.matchParentSize())
        Row(
            Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .background(Color.Black.copy(alpha = 0.28f), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PIcon(season.iconRes, size = 14.dp, tint = Color.White)
            Spacer(Modifier.width(6.dp))
            Text(season.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier
                .padding(vertical = 12.dp)
                .size(width = (FIG_W * s).dp, height = FIG_HEIGHT_DP.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val k = size.width / FIG_W
                scale(k, pivot = Offset.Zero) { drawFigure(o, outline) }
            }
            o.slots().forEachIndexed { index, (_, item, role) ->
                val p = badgeSpot(role, item.accessoryType)
                Box(
                    Modifier
                        .offset(x = (p.x * s).dp - 10.dp, y = (p.y * s).dp - 10.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${index + 1}",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFigure(o: Outfit, outline: Color) {
    val skin = Color(0xFFF2CDA9)
    val dark = Color(0xFF222222)

    fun cols(c: Clothing): List<Color> = c.colors.map { Color(it.argb) }
    fun col(c: Clothing): Color = Color(c.colors.first().argb)

    /** Rectangle arrondi ; si plusieurs couleurs : rayures horizontales (1re couleur + les autres). */
    fun fill(colors: List<Color>, x: Float, y: Float, w: Float, h: Float, r: Float, band: Float = 9f) {
        drawRoundRect(colors[0], Offset(x, y), Size(w, h), CornerRadius(r, r))
        if (colors.size > 1) {
            val extras = colors.drop(1)
            val path = Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(r, r))) }
            clipPath(path) {
                var k = 1
                while (y + k * band < y + h) {
                    if (k % 2 == 1) drawRect(extras[(k / 2) % extras.size], Offset(x, y + k * band), Size(w, band))
                    k++
                }
            }
        }
        drawRoundRect(outline, Offset(x, y), Size(w, h), CornerRadius(r, r), style = Stroke(1.6f))
    }

    fun rr(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) = fill(listOf(c), x, y, w, h, r)

    /** Un bras qui pend légèrement écarté du corps (side : -1 gauche, +1 droite). */
    fun arm(colors: List<Color>, side: Int, width: Float, len: Float) {
        val px = 100f + side * 34f
        rotate(-side * 7f, Offset(px, 94f)) {
            fill(colors, px - width / 2f, 90f, width, len, 10f)
        }
    }

    fun accessories(type: AccessoryType): List<Clothing> = o.accessories.filter { it.accessoryType == type }

    // ---- ombre au sol ----
    drawOval(Color.Black.copy(alpha = 0.12f), Offset(36f, 432f), Size(128f, 16f))

    // ---- corps (peau) : bras, jambes, cou, tête ----
    arm(listOf(skin), -1, 20f, 150f)
    arm(listOf(skin), 1, 20f, 150f)
    rr(skin, 69f, 232f, 24f, 190f, 10f)
    rr(skin, 107f, 232f, 24f, 190f, 10f)
    rr(skin, 91f, 58f, 18f, 34f, 6f)
    drawCircle(skin, 24f, Offset(100f, 40f))
    drawCircle(outline, 24f, Offset(100f, 40f), style = Stroke(1.6f))
    // yeux : blanc + pupille au CENTRE = le regard est fixé droit devant
    for (ex in listOf(91f, 109f)) {
        drawOval(Color.White, Offset(ex - 4.6f, 37f), Size(9.2f, 10f))
        drawOval(outline, Offset(ex - 4.6f, 37f), Size(9.2f, 10f), style = Stroke(1f))
        drawCircle(dark, 2.7f, Offset(ex, 42f))
        drawCircle(Color.White, 0.9f, Offset(ex - 0.9f, 41f))
    }
    // petit sourire
    drawArc(dark, 25f, 130f, false, Offset(92f, 49f), Size(16f, 9f), style = Stroke(1.6f))

    // ---- bas (pantalon ou short) ----
    val basCols = cols(o.bottom)
    val legEnd = if (isShorts(o.bottom)) 312f else 418f
    fill(basCols, 64f, 232f, 34f, legEnd - 232f, 8f)
    fill(basCols, 102f, 232f, 34f, legEnd - 232f, 8f)
    fill(basCols, 64f, 198f, 72f, 56f, 10f)

    // ---- chaussures ----
    val shoeCols = cols(o.shoes)
    val sole = lerp(shoeCols[0], Color.Black, 0.55f)
    fill(shoeCols, 60f, 410f, 40f, 28f, 12f, band = 7f)
    fill(shoeCols, 100f, 410f, 40f, 28f, 12f, band = 7f)
    rr(sole, 60f, 430f, 40f, 8f, 4f)
    rr(sole, 100f, 430f, 40f, 8f, 4f)

    // ---- haut ----
    val topSleeve = if (isShortSleeve(o.top)) 52f else 138f
    arm(cols(o.top), -1, 26f, topSleeve)
    arm(cols(o.top), 1, 26f, topSleeve)
    fill(cols(o.top), 64f, 84f, 72f, 134f, 16f)

    // ---- ceinture (cachée si on porte un pull ou un manteau par-dessus) ----
    accessories(AccessoryType.CEINTURE).firstOrNull()?.let { b ->
        rr(col(b), 64f, 204f, 72f, 8f, 2f)
        rr(Color(0xFFD4AF37), 94f, 202f, 12f, 12f, 2f)
    }

    // ---- pull / veste ----
    o.layer?.let { l ->
        arm(cols(l), -1, 30f, 146f)
        arm(cols(l), 1, 30f, 146f)
        fill(cols(l), 60f, 84f, 80f, 148f, 18f)
    }

    // ---- manteau (ouvert au milieu, on voit ce qu'il y a dessous) ----
    o.coat?.let { m ->
        arm(cols(m), -1, 34f, 150f)
        arm(cols(m), 1, 34f, 150f)
        fill(cols(m), 55f, 82f, 90f, 186f, 20f)
        val inner = o.layer ?: o.top
        val innerHem = if (o.layer != null) 232f else 218f
        drawRect(col(inner), Offset(94f, 90f), Size(12f, innerHem - 90f))
        if (innerHem < 268f) {
            drawRect(basCols[0], Offset(94f, innerHem), Size(12f, 268f - innerHem))
        }
        drawLine(outline, Offset(94f, 90f), Offset(94f, 268f), 1.4f)
        drawLine(outline, Offset(106f, 90f), Offset(106f, 268f), 1.4f)
    }

    // ---- encolure (petit ovale de peau sur le vêtement du dessus) ----
    drawOval(skin, Offset(90f, 76f), Size(20f, 16f))

    // ---- accessoires ----
    for (a in o.accessories) {
        val c = col(a)
        when (a.accessoryType) {
            AccessoryType.SACOCHE -> {
                val strap = lerp(c, Color.Black, 0.3f)
                drawLine(strap, Offset(76f, 88f), Offset(132f, 206f), 4f)
                rr(c, 120f, 198f, 42f, 34f, 7f)
                rr(lerp(c, Color.Black, 0.2f), 120f, 198f, 42f, 15f, 7f)
                drawCircle(Color(0xFFD4AF37), 2.5f, Offset(141f, 213f))
            }
            AccessoryType.BONNET -> {
                drawArc(c, 180f, 180f, true, Offset(73f, 8f), Size(54f, 54f))
                drawArc(outline, 180f, 180f, true, Offset(73f, 8f), Size(54f, 54f), style = Stroke(1.6f))
                rr(lerp(c, Color.Black, 0.15f), 72f, 25f, 56f, 12f, 6f)
                val pom = lerp(c, Color.White, 0.25f)
                drawCircle(pom, 7f, Offset(100f, 9f))
                drawCircle(outline, 7f, Offset(100f, 9f), style = Stroke(1.6f))
            }
            AccessoryType.CASQUETTE -> {
                drawArc(c, 180f, 180f, true, Offset(74f, 10f), Size(52f, 52f))
                drawArc(outline, 180f, 180f, true, Offset(74f, 10f), Size(52f, 52f), style = Stroke(1.6f))
                val visor = lerp(c, Color.Black, 0.25f)
                drawOval(visor, Offset(76f, 26f), Size(48f, 11f))
                drawOval(outline, Offset(76f, 26f), Size(48f, 11f), style = Stroke(1.6f))
                drawCircle(visor, 3f, Offset(100f, 10f))
            }
            AccessoryType.LUNETTES -> {
                drawCircle(c.copy(alpha = 0.3f), 7f, Offset(91f, 42f))
                drawCircle(c.copy(alpha = 0.3f), 7f, Offset(109f, 42f))
                drawCircle(c, 7f, Offset(91f, 42f), style = Stroke(2.2f))
                drawCircle(c, 7f, Offset(109f, 42f), style = Stroke(2.2f))
                drawLine(c, Offset(98f, 42f), Offset(102f, 42f), 2.2f)
            }
            AccessoryType.MONTRE -> rotate(7f, Offset(66f, 94f)) {
                rr(c, 55f, 226f, 22f, 10f, 3f)
                drawCircle(Color.White, 4.4f, Offset(66f, 231f))
                drawCircle(outline, 4.4f, Offset(66f, 231f), style = Stroke(1.2f))
            }
            AccessoryType.BRACELET -> rotate(-7f, Offset(134f, 94f)) {
                rr(c, 123f, 226f, 22f, 7f, 3f)
            }
            AccessoryType.GANTS -> {
                rotate(7f, Offset(66f, 94f)) { rr(c, 55f, 224f, 22f, 24f, 9f) }
                rotate(-7f, Offset(134f, 94f)) { rr(c, 123f, 224f, 22f, 24f, 9f) }
            }
            AccessoryType.COLLIER -> {
                drawArc(c, 15f, 150f, false, Offset(87f, 80f), Size(26f, 28f), style = Stroke(2.4f))
                drawCircle(c, 3.5f, Offset(100f, 108f))
                drawCircle(outline, 3.5f, Offset(100f, 108f), style = Stroke(1.2f))
            }
            AccessoryType.CRAVATE -> {
                rr(c, 95f, 86f, 10f, 9f, 3f)
                val tie = Path().apply {
                    moveTo(96f, 95f)
                    lineTo(104f, 95f)
                    lineTo(108f, 150f)
                    lineTo(100f, 162f)
                    lineTo(92f, 150f)
                    close()
                }
                drawPath(tie, c)
                drawPath(tie, outline, style = Stroke(1.4f))
            }
            AccessoryType.CEINTURE -> {} // déjà dessinée sous le pull / le manteau
            else -> { // écharpe (ou ancien accessoire sans type)
                rr(c, 78f, 72f, 44f, 20f, 9f)
                rr(c, 104f, 84f, 16f, 64f, 6f)
            }
        }
    }
}
