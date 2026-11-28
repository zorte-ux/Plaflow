package com.perso.garderobe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** Emplacement (repère virtuel) de la pastille numérotée de chaque vêtement. */
private fun badgeSpot(c: Clothing): Offset = when (c.category) {
    Category.HAUT -> Offset(100f, 112f)
    Category.PULL -> Offset(76f, 160f)
    Category.MANTEAU -> Offset(76f, 215f)
    Category.BAS -> Offset(81f, 320f)
    Category.CHAUSSURES -> Offset(150f, 426f)
    Category.ACCESSOIRE -> when (c.accessoryType) {
        AccessoryType.BONNET -> Offset(142f, 20f)
        AccessoryType.CASQUETTE -> Offset(152f, 50f)
        AccessoryType.SACOCHE -> Offset(170f, 214f)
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
    val outline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val s = FIG_HEIGHT_DP / FIG_H
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(width = (FIG_W * s).dp, height = FIG_HEIGHT_DP.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val k = size.width / FIG_W
                scale(k, pivot = Offset.Zero) { drawFigure(o, outline) }
            }
            o.slots().forEachIndexed { index, (_, item) ->
                val p = badgeSpot(item)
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

    fun col(c: Clothing) = Color(c.colorArgb)

    fun rr(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) {
        drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r, r))
        drawRoundRect(outline, Offset(x, y), Size(w, h), CornerRadius(r, r), style = Stroke(1.6f))
    }

    /** Un bras qui pend légèrement écarté du corps (side : -1 gauche, +1 droite). */
    fun arm(c: Color, side: Int, width: Float, len: Float) {
        val px = 100f + side * 34f
        rotate(-side * 7f, Offset(px, 94f)) {
            rr(c, px - width / 2f, 90f, width, len, 10f)
        }
    }

    // ---- ombre au sol ----
    drawOval(Color.Black.copy(alpha = 0.12f), Offset(36f, 432f), Size(128f, 16f))

    // ---- corps (peau) : bras, jambes, cou, tête ----
    arm(skin, -1, 20f, 150f)
    arm(skin, 1, 20f, 150f)
    rr(skin, 69f, 232f, 24f, 190f, 10f)
    rr(skin, 107f, 232f, 24f, 190f, 10f)
    rr(skin, 91f, 58f, 18f, 34f, 6f)
    drawCircle(skin, 24f, Offset(100f, 40f))
    drawCircle(outline, 24f, Offset(100f, 40f), style = Stroke(1.6f))
    drawCircle(dark, 2.2f, Offset(92f, 50f))
    drawCircle(dark, 2.2f, Offset(108f, 50f))
    drawArc(dark, 25f, 130f, false, Offset(92f, 51f), Size(16f, 10f), style = Stroke(1.6f))

    // ---- bas (pantalon ou short) ----
    val bas = col(o.bottom)
    val legEnd = if (isShorts(o.bottom)) 312f else 418f
    rr(bas, 64f, 232f, 34f, legEnd - 232f, 8f)
    rr(bas, 102f, 232f, 34f, legEnd - 232f, 8f)
    rr(bas, 64f, 198f, 72f, 56f, 10f)

    // ---- chaussures ----
    val shoe = col(o.shoes)
    val sole = lerp(shoe, Color.Black, 0.55f)
    rr(shoe, 60f, 410f, 40f, 28f, 12f)
    rr(shoe, 100f, 410f, 40f, 28f, 12f)
    rr(sole, 60f, 430f, 40f, 8f, 4f)
    rr(sole, 100f, 430f, 40f, 8f, 4f)

    // ---- haut ----
    val top = col(o.top)
    val topSleeve = if (isShortSleeve(o.top)) 52f else 138f
    arm(top, -1, 26f, topSleeve)
    arm(top, 1, 26f, topSleeve)
    rr(top, 64f, 84f, 72f, 134f, 16f)

    // ---- pull / veste ----
    o.layer?.let { l ->
        val c = col(l)
        arm(c, -1, 30f, 146f)
        arm(c, 1, 30f, 146f)
        rr(c, 60f, 84f, 80f, 148f, 18f)
    }

    // ---- manteau (ouvert au milieu, on voit ce qu'il y a dessous) ----
    o.coat?.let { m ->
        val c = col(m)
        arm(c, -1, 34f, 150f)
        arm(c, 1, 34f, 150f)
        rr(c, 55f, 82f, 90f, 186f, 20f)
        val inner = o.layer ?: o.top
        val innerHem = if (o.layer != null) 232f else 218f
        drawRect(col(inner), Offset(94f, 90f), Size(12f, innerHem - 90f))
        if (innerHem < 268f) {
            drawRect(bas, Offset(94f, innerHem), Size(12f, 268f - innerHem))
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
                rr(lerp(c, Color.Black, 0.15f), 72f, 30f, 56f, 14f, 6f)
                val pom = lerp(c, Color.White, 0.25f)
                drawCircle(pom, 7f, Offset(100f, 9f))
                drawCircle(outline, 7f, Offset(100f, 9f), style = Stroke(1.6f))
            }
            AccessoryType.CASQUETTE -> {
                drawArc(c, 180f, 180f, true, Offset(74f, 10f), Size(52f, 52f))
                drawArc(outline, 180f, 180f, true, Offset(74f, 10f), Size(52f, 52f), style = Stroke(1.6f))
                val visor = lerp(c, Color.Black, 0.25f)
                drawOval(visor, Offset(76f, 34f), Size(48f, 13f))
                drawOval(outline, Offset(76f, 34f), Size(48f, 13f), style = Stroke(1.6f))
                drawCircle(visor, 3f, Offset(100f, 10f))
            }
            else -> { // écharpe (ou ancien accessoire sans type)
                rr(c, 78f, 72f, 44f, 20f, 9f)
                rr(c, 104f, 84f, 16f, 64f, 6f)
            }
        }
    }
}
