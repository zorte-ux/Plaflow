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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.luminance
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
import kotlin.math.sqrt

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
    Category.HAUT -> Offset(100f, 128f)
    Category.PULL -> Offset(76f, 176f)
    Category.MANTEAU -> Offset(64f, 150f)
    Category.BAS -> Offset(76f, 306f)
    Category.CHAUSSURES -> Offset(152f, 430f)
    Category.ACCESSOIRE -> when (type) {
        AccessoryType.BONNET -> Offset(134f, 10f)
        AccessoryType.CASQUETTE -> Offset(134f, 14f)
        AccessoryType.LUNETTES -> Offset(70f, 40f)
        AccessoryType.COLLIER -> Offset(124f, 100f)
        AccessoryType.CRAVATE -> Offset(116f, 130f)
        AccessoryType.MONTRE -> Offset(40f, 190f)
        AccessoryType.BRACELET -> Offset(160f, 190f)
        AccessoryType.GANTS -> Offset(160f, 238f)
        AccessoryType.SACOCHE -> Offset(170f, 214f)
        AccessoryType.CEINTURE -> Offset(100f, 218f)
        else -> Offset(66f, 76f) // écharpe (ou ancien accessoire sans type)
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
    val outline = Color(0xFF1E1E28).copy(alpha = 0.92f)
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
    val ow = 2.2f // épaisseur du contour (style dessin)
    val mannequin = Color(0xFFECECF0)

    fun col(c: Clothing): Color = Color(c.colors.first().argb)
    fun cols(c: Clothing): List<Color> = c.colors.map { Color(it.argb) }
    fun has(c: Clothing, vararg words: String): Boolean {
        val n = c.name.lowercase()
        return words.any { n.contains(it) }
    }
    fun shade(c: Color, k: Float): Color = if (k >= 0f) lerp(c, Color.Black, k) else lerp(c, Color.White, -k)
    fun foldColor(c: Color): Color =
        if (c.luminance() < 0.22f) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.2f)
    fun accessories(type: AccessoryType): List<Clothing> = o.accessories.filter { it.accessoryType == type }

    // ---- reconnaissance du type de vêtement d'après son nom ----
    fun isHood(c: Clothing) = has(c, "hoodie", "capuche")
    fun isSweat(c: Clothing) = has(c, "hoodie", "capuche", "sweat")
    fun isPuffer(c: Clothing) = has(c, "doudoune", "puffer", "parka", "anorak")
    fun isSleeveless(c: Clothing) = has(c, "sans manche", "bodywarmer", "sleeveless")
    fun isCargo(c: Clothing) = has(c, "cargo")
    fun isTrack(c: Clothing) = has(c, "jogging", "survêt", "survet", "jogger", "training")
    fun isSlim(c: Clothing) = has(c, "slim", "skinny", "chino", "costume", "tailleur", "cigarette")
    fun isPolo(c: Clothing) = has(c, "polo")

    // ---- outils de dessin ----
    /** Remplit une forme : dégradé léger + ombre côté droit (volume) + rayures si plusieurs couleurs + contour. */
    fun paint(path: Path, colors: List<Color>, left: Float, top: Float, right: Float, bottom: Float, band: Float = 10f) {
        val base = colors[0]
        drawPath(path, Brush.verticalGradient(listOf(shade(base, -0.07f), shade(base, 0.1f)), startY = top, endY = bottom))
        clipPath(path) {
            if (colors.size > 1) {
                val extras = colors.drop(1)
                var k = 1
                while (top + k * band < bottom) {
                    if (k % 2 == 1) {
                        drawRect(extras[(k / 2) % extras.size], Offset(left, top + k * band), Size(right - left, band))
                    }
                    k++
                }
            }
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.15f)),
                    startX = left,
                    endX = right
                ),
                Offset(left, top),
                Size(right - left, bottom - top)
            )
        }
        drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
    }

    fun rrPath(x: Float, y: Float, w: Float, h: Float, r: Float): Path =
        Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(r, r))) }

    fun rr(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
        paint(rrPath(x, y, w, h, r), listOf(c), x, y, x + w, y + h)

    fun foldLine(c: Color, x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(foldColor(c), Offset(x1, y1), Offset(x2, y2), 1.8f, StrokeCap.Round)

    // courbes quadratiques (bras)
    fun mix(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
    fun quadPt(p0: Offset, p1: Offset, p2: Offset, t: Float) = mix(mix(p0, p1, t), mix(p1, p2, t), t)
    fun quadSub(p0: Offset, p1: Offset, p2: Offset, t0: Float, t1: Float): Triple<Offset, Offset, Offset> {
        val a1 = mix(p0, p1, t1)
        val a2 = quadPt(p0, p1, p2, t1)
        val s = if (t1 <= 0f) 0f else t0 / t1
        return Triple(quadPt(p0, a1, a2, s), mix(a1, a2, s), a2)
    }
    fun quadPath(a: Offset, b: Offset, c: Offset): Path = Path().apply {
        moveTo(a.x, a.y)
        cubicTo(
            a.x + (b.x - a.x) * 2f / 3f, a.y + (b.y - a.y) * 2f / 3f,
            c.x + (b.x - c.x) * 2f / 3f, c.y + (b.y - c.y) * 2f / 3f,
            c.x, c.y
        )
    }
    fun tAtY(p0: Offset, p1: Offset, p2: Offset, y: Float): Float {
        var t = 0f
        while (t < 1f) {
            if (quadPt(p0, p1, p2, t).y >= y) return t
            t += 0.01f
        }
        return 1f
    }

    /** Un bras : tube contouré qui part de l'épaule, s'écarte un peu puis rentre vers la poche. */
    fun armPts(side: Int, endY: Float): Triple<Offset, Offset, Offset> = Triple(
        Offset(100f + side * 46f, 108f),
        Offset(100f + side * 62f, (108f + endY) / 2f + 4f),
        Offset(100f + side * 45f, endY)
    )

    fun tube(p0: Offset, p1: Offset, p2: Offset, t1: Float, w: Float, color: Color, cuff: Color?, shoulder: Boolean) {
        val (a, b, c) = quadSub(p0, p1, p2, 0f, t1)
        val path = quadPath(a, b, c)
        drawPath(path, outline, style = Stroke(w + ow * 2f, cap = StrokeCap.Butt))
        if (shoulder) drawCircle(outline, w / 2f + ow, a)
        drawPath(path, color, style = Stroke(w, cap = StrokeCap.Butt))
        if (shoulder) drawCircle(color, w / 2f, a)
        // léger volume : liseré plus sombre côté extérieur
        val dx = c.x - b.x
        val dy = c.y - b.y
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
        val n = Offset(-dy / len, dx / len)
        if (cuff != null) {
            val (ca, cb, cc) = quadSub(p0, p1, p2, (t1 - 0.07f).coerceAtLeast(0f), t1)
            drawPath(quadPath(ca, cb, cc), cuff, style = Stroke(w, cap = StrokeCap.Butt))
            drawLine(
                outline,
                Offset(ca.x + n.x * (w / 2f + ow), ca.y + n.y * (w / 2f + ow)),
                Offset(ca.x - n.x * (w / 2f + ow), ca.y - n.y * (w / 2f + ow)),
                ow * 0.8f
            )
        }
        drawLine(
            outline,
            Offset(c.x + n.x * (w / 2f + ow), c.y + n.y * (w / 2f + ow)),
            Offset(c.x - n.x * (w / 2f + ow), c.y - n.y * (w / 2f + ow)),
            ow
        )
    }

    // =====================================================================
    //  Mannequin
    // =====================================================================
    drawOval(Color.Black.copy(alpha = 0.14f), Offset(28f, 428f), Size(144f, 20f))

    // cou + tête sans visage (ovale légèrement plus étroit au menton)
    paint(rrPath(93f, 54f, 14f, 32f, 5f), listOf(mannequin), 93f, 54f, 107f, 86f)
    val head = Path().apply {
        moveTo(100f, 12f)
        cubicTo(112f, 12f, 119f, 27f, 118f, 40f)
        cubicTo(117f, 54f, 110f, 62f, 100f, 62f)
        cubicTo(90f, 62f, 83f, 54f, 82f, 40f)
        cubicTo(81f, 27f, 88f, 12f, 100f, 12f)
        close()
    }
    paint(head, listOf(mannequin), 80f, 12f, 120f, 62f)

    // ---- bas : forme du pantalon / du short ----
    val bottom = o.bottom
    val shorts = isShorts(bottom)
    val slim = isSlim(bottom)
    val basCols = cols(bottom)
    val ho = if (slim) 38f else 57f   // demi-largeur extérieure à l'ourlet
    val hi = if (slim) 5f else 7f     // demi-écart intérieur à l'ourlet
    val hemY = if (shorts) 332f else 410f

    // jambes nues + chaussettes si short
    if (shorts) {
        for (side in listOf(-1, 1)) {
            val lx = 100f + side * 20f - 14f
            rr(mannequin, lx, 320f, 28f, 96f, 8f)
            rr(Color.White, lx - 1f, 386f, 30f, 30f, 7f)
            drawRect(Color(0xFFB9BCC6), Offset(lx, 386f), Size(28f, 4f))
        }
    }

    // ---- chaussures (dessinées avant le pantalon, qui retombe dessus) ----
    val shoeCols = cols(o.shoes)
    val shoeBase = shoeCols[0]
    val sole = if (shoeBase.luminance() > 0.75f) Color(0xFFCDD0D6) else lerp(shoeBase, Color.White, 0.72f)
    for (side in listOf(-1, 1)) {
        val x0 = if (side < 0) 34f else 108f
        val x1 = x0 + 58f
        val outerR = CornerRadius(15f, 15f)
        val innerR = CornerRadius(8f, 8f)
        val shoe = Path().apply {
            addRoundRect(
                RoundRect(
                    x0, 408f, x1, 440f,
                    topLeftCornerRadius = if (side < 0) outerR else innerR,
                    topRightCornerRadius = if (side < 0) innerR else outerR,
                    bottomRightCornerRadius = if (side < 0) innerR else outerR,
                    bottomLeftCornerRadius = if (side < 0) outerR else innerR
                )
            )
        }
        paint(shoe, shoeCols, x0, 408f, x1, 440f, band = 7f)
        clipPath(shoe) { drawRect(sole, Offset(x0, 432f), Size(58f, 10f)) }
        drawPath(shoe, outline, style = Stroke(ow, join = StrokeJoin.Round))
        // lacets
        val lx = if (side < 0) x1 - 22f else x0 + 10f
        for (i in 0..2) {
            drawLine(foldColor(shoeBase), Offset(lx, 414f + i * 5f), Offset(lx + 12f, 414f + i * 5f), 1.6f, StrokeCap.Round)
        }
    }

    // ---- pantalon / short ----
    val pants = Path().apply {
        moveTo(56f, 204f)
        lineTo(144f, 204f)
        if (shorts) {
            cubicTo(150f, 245f, 155f, 300f, 154f, hemY)
            lineTo(100f + hi, hemY + 2f)
            lineTo(100f, 262f)
            lineTo(100f - hi, hemY + 2f)
            lineTo(46f, hemY)
            cubicTo(45f, 300f, 50f, 245f, 56f, 204f)
        } else {
            cubicTo(150f, 262f, 100f + ho + 2f, 340f, 100f + ho, hemY)
            lineTo(100f + hi, hemY + 2f)
            cubicTo(106f, 350f, 103f, 300f, 100f, 262f)
            cubicTo(97f, 300f, 94f, 350f, 100f - hi, hemY + 2f)
            lineTo(100f - ho, hemY)
            cubicTo(100f - ho - 2f, 340f, 50f, 262f, 56f, 204f)
        }
        close()
    }
    paint(pants, basCols, 40f, 204f, 160f, hemY)
    val pc = basCols[0]
    if (!shorts) {
        // plis au genou et à l'ourlet
        foldLine(pc, 60f, 332f, 78f, 338f); foldLine(pc, 140f, 332f, 122f, 338f)
        foldLine(pc, 62f, 392f, 80f, 398f); foldLine(pc, 138f, 392f, 120f, 398f)
        foldLine(pc, 66f, 262f, 80f, 250f); foldLine(pc, 134f, 262f, 120f, 250f)
    } else {
        foldLine(pc, 60f, 300f, 76f, 306f); foldLine(pc, 140f, 300f, 124f, 306f)
    }
    if (isCargo(bottom)) {
        for (side in listOf(-1, 1)) {
            val px = if (side < 0) 42f else 134f
            val pocket = rrPath(px, 280f, 24f, 46f, 4f)
            paint(pocket, listOf(shade(pc, -0.08f)), px, 280f, px + 24f, 326f)
            drawLine(outline.copy(alpha = 0.8f), Offset(px, 292f), Offset(px + 24f, 292f), 1.6f)
            drawCircle(outline.copy(alpha = 0.8f), 1.6f, Offset(px + 12f, 292f))
        }
    }
    if (isTrack(bottom)) {
        drawLine(Color.White, Offset(60f, 210f), Offset(50f, hemY - 6f), 2.6f, StrokeCap.Round)
        drawLine(Color.White, Offset(140f, 210f), Offset(150f, hemY - 6f), 2.6f, StrokeCap.Round)
    }

    // ---- ceinture (cachée si un haut long passe par-dessus) ----
    accessories(AccessoryType.CEINTURE).firstOrNull()?.let { b ->
        rr(col(b), 56f, 200f, 88f, 9f, 2f)
        rr(Color(0xFFD4AF37), 93f, 199f, 14f, 11f, 2f)
    }

    // ---- haut, pull / veste, manteau ----
    fun torsoPath(x0: Float, hem: Float, flare: Float): Path {
        val x1 = 200f - x0
        return Path().apply {
            moveTo(92f, 77f)
            cubicTo(78f, 78f, x0 + 6f, 82f, x0 + 1f, 98f)
            lineTo(x0 - flare, hem - 10f)
            cubicTo(x0 - flare, hem - 3f, x0 - flare + 3f, hem, x0 - flare + 10f, hem)
            lineTo(x1 + flare - 10f, hem)
            cubicTo(x1 + flare - 3f, hem, x1 + flare, hem - 3f, x1 + flare, hem - 10f)
            lineTo(x1 - 1f, 98f)
            cubicTo(x1 - 6f, 82f, 122f, 78f, 108f, 77f)
            close()
        }
    }

    fun torso(c: Clothing, x0: Float, hem: Float, flare: Float) {
        val x1 = 200f - x0
        val base = col(c)
        paint(torsoPath(x0, hem, flare), cols(c), x0 - flare, 77f, x1 + flare, hem)
        // plis sur les côtés
        foldLine(base, x0 + 4f, hem - 40f, x0 + 14f, hem - 26f)
        foldLine(base, x1 - 4f, hem - 40f, x1 - 14f, hem - 26f)
        if (isSweat(c)) { // poche kangourou
            val pocket = Path().apply {
                moveTo(x0 + 20f, hem - 52f); lineTo(x1 - 20f, hem - 52f)
                lineTo(x1 - 8f, hem - 8f); lineTo(x0 + 8f, hem - 8f); close()
            }
            drawPath(pocket, Color.Black.copy(alpha = 0.07f))
            drawPath(pocket, outline.copy(alpha = 0.75f), style = Stroke(1.6f, join = StrokeJoin.Round))
        }
        if (isPuffer(c)) { // surpiqûres matelassées
            var y = 112f
            while (y < hem - 10f) {
                val seam = Path().apply {
                    moveTo(x0 + 3f, y)
                    cubicTo(x0 + 30f, y + 6f, x1 - 30f, y + 6f, x1 - 3f, y)
                }
                drawPath(seam, foldColor(base), style = Stroke(1.8f, cap = StrokeCap.Round))
                y += 30f
            }
        }
        if (isPolo(c)) { // patte de boutonnage
            drawLine(foldColor(base), Offset(100f, 88f), Offset(100f, 114f), 1.8f)
            drawCircle(foldColor(base), 1.5f, Offset(100f, 98f))
            drawCircle(foldColor(base), 1.5f, Offset(100f, 108f))
        }
    }

    val top = o.top
    val layer = o.layer
    val coat = o.coat
    val topShort = isShortSleeve(top)
    val topX0 = if (topShort) 56f else if (isSweat(top)) 50f else 54f
    val topHem = if (topShort) 204f else if (isSweat(top)) 214f else 208f
    val layerHem = 218f
    val coatShortLen = coat != null && has(coat, "doudoune", "puffer", "blouson", "bomber", "veste", "jacket", "gilet")
    val coatHem = if (coatShortLen) 230f else 268f
    val coatOpen = coat != null && !isPuffer(coat) && !has(coat, "blouson", "bomber", "doudoune")

    torso(top, topX0, topHem, 2f)
    if (layer != null) torso(layer, 49f, layerHem, 3f)
    if (coat != null) {
        torso(coat, 46f, coatHem, 4f)
        if (coatOpen) {
            // ouvert au milieu : on voit ce qu'il y a dessous
            val inner = layer ?: top
            val innerHem = if (layer != null) layerHem else topHem
            drawRect(col(inner), Offset(91f, 84f), Size(18f, innerHem - 84f))
            if (innerHem < coatHem - 2f) {
                drawRect(basCols[0], Offset(91f, innerHem), Size(18f, coatHem - 2f - innerHem))
            }
            drawLine(outline, Offset(91f, 84f), Offset(91f, coatHem - 1f), ow)
            drawLine(outline, Offset(109f, 84f), Offset(109f, coatHem - 1f), ow)
        } else {
            drawLine(foldColor(col(coat)), Offset(100f, 90f), Offset(100f, coatHem - 2f), 1.8f)
        }
    }

    // ---- encolure ----
    fun neckline(c: Clothing) {
        val color = col(c)
        val hood = isHood(c)
        val stand = isPuffer(c)
        if (hood) {
            val ring = Path().apply { addOval(Rect(72f, 70f, 128f, 96f)) }
            paint(ring, listOf(color), 72f, 70f, 128f, 96f)
            val hole = Path().apply { addOval(Rect(86f, 74f, 114f, 90f)) }
            paint(hole, listOf(mannequin), 86f, 74f, 114f, 90f)
        } else if (stand) {
            paint(rrPath(80f, 66f, 40f, 24f, 9f), listOf(color), 80f, 66f, 120f, 90f)
            val hole = Path().apply { addOval(Rect(88f, 64f, 112f, 76f)) }
            paint(hole, listOf(mannequin), 88f, 64f, 112f, 76f)
        } else {
            val ring = Path().apply { addOval(Rect(83f, 72f, 117f, 90f)) }
            paint(ring, listOf(shade(color, 0.1f)), 83f, 72f, 117f, 90f)
            val hole = Path().apply { addOval(Rect(88f, 73f, 112f, 85f)) }
            paint(hole, listOf(mannequin), 88f, 73f, 112f, 85f)
        }
    }

    fun lapels(c: Clothing) {
        val color = col(c)
        for (side in listOf(-1, 1)) {
            val flap = Path().apply {
                moveTo(100f + side * 6f, 74f)
                lineTo(100f + side * 26f, 78f)
                lineTo(100f + side * 20f, 104f)
                lineTo(100f + side * 9f, 98f)
                close()
            }
            paint(flap, listOf(shade(color, 0.08f)), 74f, 74f, 126f, 104f)
        }
    }

    if (coat == null || coatOpen) neckline(layer ?: top)
    if (coat != null) {
        if (coatOpen) lapels(coat) else neckline(coat)
    }

    // ---- bras : avant-bras nus + manches, mains dans les poches ----
    val sleeveSource = listOfNotNull(coat, layer, top).firstOrNull { !isSleeveless(it) }
    val bareForearm = sleeveSource == null || isShortSleeve(sleeveSource)
    val outerHem = when {
        coat != null && !isSleeveless(coat) -> coatHem
        layer != null && !isSleeveless(layer) -> layerHem
        else -> topHem
    }

    if (bareForearm) {
        for (side in listOf(-1, 1)) {
            val (p0, p1, p2) = armPts(side, 218f)
            tube(p0, p1, p2, 1f, 22f, mannequin, null, false)
        }
    }

    fun sleeves(c: Clothing, w: Float) {
        if (isSleeveless(c)) return
        val short = isShortSleeve(c)
        val color = col(c)
        val endY = (outerHem - 4f).coerceIn(206f, 240f)
        for (side in listOf(-1, 1)) {
            val (p0, p1, p2) = armPts(side, endY)
            val t1 = if (short) tAtY(p0, p1, p2, 138f) else 1f
            tube(p0, p1, p2, t1, w, color, if (short) null else shade(color, 0.14f), true)
        }
    }
    sleeves(top, if (topShort) 31f else 33f)
    if (layer != null) sleeves(layer, 35f)
    if (coat != null) sleeves(coat, 38f)

    // mains dans les poches : le tissu du pantalon recouvre la main
    val gloves = accessories(AccessoryType.GANTS).firstOrNull()
    if (bareForearm) {
        for (side in listOf(-1, 1)) {
            val cx = 100f + side * 46f
            if (gloves != null) {
                rr(col(gloves), cx - 12f, 208f, 24f, 30f, 10f)
            } else {
                rr(pc, cx - 15f, 210f, 30f, 26f, 12f)
            }
        }
    } else if (gloves != null) {
        for (side in listOf(-1, 1)) rr(col(gloves), 100f + side * 46f - 12f, 222f, 24f, 28f, 10f)
    }

    // ---- accessoires ----
    for (a in o.accessories) {
        val c = col(a)
        when (a.accessoryType) {
            AccessoryType.SACOCHE -> {
                val strap = shade(c, 0.3f)
                drawLine(outline, Offset(66f, 92f), Offset(146f, 212f), 6f)
                drawLine(strap, Offset(66f, 92f), Offset(146f, 212f), 3.4f)
                rr(c, 132f, 206f, 42f, 34f, 7f)
                rr(shade(c, 0.2f), 132f, 206f, 42f, 15f, 7f)
                drawCircle(Color(0xFFD4AF37), 2.5f, Offset(153f, 222f))
            }
            AccessoryType.BONNET -> {
                val dome = Path().apply {
                    moveTo(78f, 36f)
                    cubicTo(76f, 2f, 124f, 2f, 122f, 36f)
                    close()
                }
                paint(dome, listOf(c), 76f, 6f, 124f, 36f)
                rr(shade(c, 0.14f), 77f, 28f, 46f, 14f, 6f)
                for (i in 0..4) {
                    drawLine(foldColor(c), Offset(84f + i * 8f, 30f), Offset(84f + i * 8f, 40f), 1.4f)
                }
            }
            AccessoryType.CASQUETTE -> {
                val dome = Path().apply {
                    moveTo(80f, 34f)
                    cubicTo(80f, 4f, 120f, 4f, 120f, 34f)
                    close()
                }
                paint(dome, listOf(c), 80f, 6f, 120f, 34f)
                val visor = shade(c, 0.25f)
                drawOval(visor, Offset(76f, 30f), Size(48f, 11f))
                drawOval(outline, Offset(76f, 30f), Size(48f, 11f), style = Stroke(ow))
                drawCircle(visor, 3f, Offset(100f, 8f))
            }
            AccessoryType.LUNETTES -> {
                val lens = c.copy(alpha = 0.92f)
                for (lx in listOf(83f, 103f)) {
                    drawRoundRect(lens, Offset(lx, 33f), Size(14f, 11f), CornerRadius(4f, 4f))
                    drawRoundRect(outline, Offset(lx, 33f), Size(14f, 11f), CornerRadius(4f, 4f), style = Stroke(ow * 0.8f))
                }
                drawLine(outline, Offset(97f, 37f), Offset(103f, 37f), ow * 0.8f)
            }
            AccessoryType.MONTRE -> {
                rr(c, 43f, 197f, 24f, 10f, 3f)
                drawCircle(Color.White, 4.6f, Offset(55f, 202f))
                drawCircle(outline, 4.6f, Offset(55f, 202f), style = Stroke(1.4f))
            }
            AccessoryType.BRACELET -> rr(c, 133f, 197f, 24f, 8f, 3f)
            AccessoryType.COLLIER -> {
                drawArc(c, 15f, 150f, false, Offset(88f, 80f), Size(24f, 28f), style = Stroke(2.4f))
                drawCircle(c, 3.6f, Offset(100f, 108f))
                drawCircle(outline, 3.6f, Offset(100f, 108f), style = Stroke(1.3f))
            }
            AccessoryType.CRAVATE -> {
                rr(c, 95f, 88f, 10f, 9f, 3f)
                val tie = Path().apply {
                    moveTo(96f, 97f); lineTo(104f, 97f); lineTo(108f, 152f); lineTo(100f, 164f); lineTo(92f, 152f); close()
                }
                paint(tie, listOf(c), 92f, 97f, 108f, 164f)
            }
            AccessoryType.GANTS, AccessoryType.CEINTURE -> {} // déjà dessinés
            else -> { // écharpe (ou ancien accessoire sans type)
                rr(c, 76f, 68f, 48f, 22f, 10f)
                rr(c, 104f, 84f, 18f, 66f, 7f)
            }
        }
    }
}
