package com.perso.garderobe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource

/* ============================================================================
 *  FOND SAISONNIER DU PERSONNAGE
 *
 *  Par défaut, le décor est dessiné par le code (léger, hors-ligne, sans droit
 *  d'auteur). Si tu veux de vraies photos, copie simplement ces fichiers dans
 *  app/src/main/res/drawable-nodpi/ : bg_spring, bg_summer, bg_autumn, bg_winter
 *  (.jpg ou .png). L'appli les utilise automatiquement à la place du dessin.
 * ==========================================================================*/

@Composable
fun SeasonBackdrop(season: Season, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val resId = remember(season) {
        ctx.resources.getIdentifier("bg_${season.key}", "drawable", ctx.packageName)
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    Box(modifier) {
        if (resId != 0) {
            Image(
                painter = painterResource(resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(Modifier.fillMaxSize()) { drawSeasonScene(season) }
        }
        // en mode sombre, on assombrit un peu le décor pour ne pas éblouir
        if (dark) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
    }
}

fun DrawScope.drawSeasonScene(season: Season) {
    when (season) {
        Season.SPRING -> spring()
        Season.SUMMER -> summer()
        Season.AUTUMN -> autumn()
        Season.WINTER -> winter()
    }
}

// ------------------------------------------------------------------ outils

/** Petit générateur pseudo-aléatoire : le décor est toujours le même (pas de scintillement). */
private class Rng(var s: Long) {
    fun next(): Float {
        s = (s * 1103515245L + 12345L) and 0x7fffffffL
        return (s % 10000L) / 10000f
    }
}

private fun DrawScope.sky(top: Color, bottom: Color) {
    drawRect(brush = Brush.verticalGradient(listOf(top, bottom)), size = size)
}

private fun DrawScope.cloud(cx: Float, cy: Float, s: Float, color: Color) {
    drawCircle(color, s * 0.55f, Offset(cx - s * 0.6f, cy))
    drawCircle(color, s * 0.75f, Offset(cx, cy - s * 0.2f))
    drawCircle(color, s * 0.55f, Offset(cx + s * 0.65f, cy))
    drawRoundRect(
        color, Offset(cx - s * 1.15f, cy), Size(s * 2.35f, s * 0.55f),
        CornerRadius(s * 0.27f, s * 0.27f)
    )
}

/** Colline douce qui remplit le bas de l'écran. */
private fun DrawScope.hill(color: Color, baseY: Float, amp: Float, tilt: Float) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(0f, h)
        lineTo(0f, baseY + tilt * amp)
        cubicTo(w * 0.3f, baseY - amp, w * 0.62f, baseY + amp, w, baseY - tilt * amp)
        lineTo(w, h)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.roundTree(x: Float, groundY: Float, u: Float, trunk: Color, leaves: List<Color>) {
    drawRoundRect(
        trunk, Offset(x - 0.17f * u, groundY - 1.7f * u), Size(0.34f * u, 1.7f * u),
        CornerRadius(0.1f * u, 0.1f * u)
    )
    val spots = listOf(
        Offset(-0.9f, 0.1f), Offset(0.9f, 0.1f), Offset(0f, -0.75f),
        Offset(-0.55f, -0.35f), Offset(0.6f, -0.4f), Offset(0f, 0.25f)
    )
    spots.forEachIndexed { i, o ->
        drawCircle(
            leaves[i % leaves.size], u * (if (i < 3) 0.95f else 0.8f),
            Offset(x + o.x * u, groundY - 2.4f * u + o.y * u)
        )
    }
}

private fun DrawScope.pine(x: Float, groundY: Float, u: Float, green: Color, snow: Color) {
    drawRect(Color(0xFF6D4C41), Offset(x - 0.12f * u, groundY - 0.6f * u), Size(0.24f * u, 0.6f * u))
    for (i in 0..2) {
        val top = groundY - 3.5f * u + i * 0.95f * u
        val half = (0.8f + i * 0.35f) * u
        val bottom = top + 1.6f * u
        drawPath(
            Path().apply { moveTo(x, top); lineTo(x + half, bottom); lineTo(x - half, bottom); close() },
            green
        )
        val capBottom = top + 0.8f * u
        val capHalf = half * 0.5f
        drawPath(
            Path().apply { moveTo(x, top); lineTo(x + capHalf, capBottom); lineTo(x - capHalf, capBottom); close() },
            snow
        )
    }
}

/** Feuille / pétale : un petit ovale incliné. */
private fun DrawScope.leafSpot(color: Color, x: Float, y: Float, len: Float, angle: Float) {
    rotate(angle, Offset(x, y)) {
        drawOval(color, Offset(x - len / 2f, y - len * 0.3f), Size(len, len * 0.6f))
    }
}

// ------------------------------------------------------------------ saisons

private fun DrawScope.spring() {
    val w = size.width
    val h = size.height
    sky(Color(0xFF9AD7F5), Color(0xFFF3FBEA))
    cloud(w * 0.24f, h * 0.10f, w * 0.07f, Color.White.copy(alpha = 0.92f))
    cloud(w * 0.80f, h * 0.20f, w * 0.05f, Color.White.copy(alpha = 0.8f))
    hill(Color(0xFFB9E4A2), h * 0.70f, h * 0.05f, 0.4f)
    hill(Color(0xFF98D582), h * 0.79f, h * 0.04f, -0.3f)
    // cerisier en fleurs
    roundTree(
        w * 0.13f, h * 0.84f, w * 0.085f, Color(0xFF7B5A45),
        listOf(Color(0xFFF8BBD0), Color(0xFFF48FB1), Color(0xFFFCE4EC))
    )
    roundTree(
        w * 0.9f, h * 0.83f, w * 0.06f, Color(0xFF7B5A45),
        listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0), Color(0xFFF48FB1))
    )
    hill(Color(0xFF6FC15C), h * 0.875f, h * 0.02f, 0.5f)
    val r = Rng(7)
    // fleurs dans l'herbe
    for (i in 0 until 16) {
        val x = r.next() * w
        val y = h * (0.9f + r.next() * 0.08f)
        val petal = if (i % 3 == 0) Color.White else if (i % 3 == 1) Color(0xFFFFEB3B) else Color(0xFFF48FB1)
        drawCircle(petal, w * 0.013f, Offset(x, y))
        drawCircle(Color(0xFFFFB300), w * 0.006f, Offset(x, y))
    }
    // pétales qui tombent
    for (i in 0 until 22) {
        leafSpot(
            Color(0xFFF8BBD0).copy(alpha = 0.9f), r.next() * w, r.next() * h * 0.85f,
            w * (0.02f + r.next() * 0.015f), r.next() * 180f
        )
    }
}

private fun DrawScope.summer() {
    val w = size.width
    val h = size.height
    sky(Color(0xFF4FC3F7), Color(0xFFD9F1FF))
    // soleil et halo
    val sun = Offset(w * 0.8f, h * 0.12f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0x88FFF59D), Color.Transparent), center = sun, radius = w * 0.32f),
        radius = w * 0.32f, center = sun
    )
    drawCircle(Color(0xFFFFD54F), w * 0.09f, sun)
    cloud(w * 0.25f, h * 0.12f, w * 0.06f, Color.White.copy(alpha = 0.9f))
    cloud(w * 0.55f, h * 0.24f, w * 0.045f, Color.White.copy(alpha = 0.75f))
    // mer
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF4FC3F7), Color(0xFF0288D1)), startY = h * 0.60f, endY = h * 0.84f
        ),
        topLeft = Offset(0f, h * 0.60f), size = Size(w, h * 0.26f)
    )
    for (i in 0 until 4) {
        val y = h * (0.64f + i * 0.045f)
        drawLine(Color.White.copy(alpha = 0.55f), Offset(w * (0.1f + i * 0.07f), y), Offset(w * (0.35f + i * 0.07f), y), w * 0.006f)
        drawLine(Color.White.copy(alpha = 0.4f), Offset(w * (0.6f - i * 0.05f), y + h * 0.012f), Offset(w * (0.85f - i * 0.05f), y + h * 0.012f), w * 0.006f)
    }
    // plage
    hill(Color(0xFFF3D9A4), h * 0.855f, h * 0.02f, 0.5f)
    hill(Color(0xFFF8E7BE), h * 0.895f, h * 0.012f, -0.4f)
    // parasol
    val px = w * 0.14f
    val py = h * 0.75f
    val u = w * 0.11f
    drawLine(Color(0xFF8D6E63), Offset(px, py), Offset(px + u * 0.15f, py + u * 2.1f), w * 0.012f)
    for (i in 0 until 4) {
        drawArc(
            color = if (i % 2 == 0) Color(0xFFE53935) else Color.White,
            startAngle = 180f + i * 45f, sweepAngle = 45f, useCenter = true,
            topLeft = Offset(px - u, py - u), size = Size(u * 2f, u * 2f)
        )
    }
    // petits coquillages / étoiles de mer
    val r = Rng(11)
    for (i in 0 until 8) {
        drawCircle(Color(0xFFF4A261).copy(alpha = 0.8f), w * 0.008f, Offset(r.next() * w, h * (0.91f + r.next() * 0.07f)))
    }
}

private fun DrawScope.autumn() {
    val w = size.width
    val h = size.height
    sky(Color(0xFFFFC98B), Color(0xFFFFF1DC))
    val sun = Offset(w * 0.22f, h * 0.14f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0x66FFF3E0), Color.Transparent), center = sun, radius = w * 0.3f),
        radius = w * 0.3f, center = sun
    )
    drawCircle(Color(0xFFFFE0B2), w * 0.07f, sun)
    cloud(w * 0.7f, h * 0.12f, w * 0.05f, Color.White.copy(alpha = 0.6f))
    hill(Color(0xFFE0B27A), h * 0.70f, h * 0.05f, 0.4f)
    hill(Color(0xFFC98A45), h * 0.79f, h * 0.04f, -0.3f)
    roundTree(
        w * 0.88f, h * 0.84f, w * 0.085f, Color(0xFF5D4037),
        listOf(Color(0xFFE65100), Color(0xFFF9A825), Color(0xFFBF360C))
    )
    roundTree(
        w * 0.12f, h * 0.83f, w * 0.06f, Color(0xFF5D4037),
        listOf(Color(0xFFF9A825), Color(0xFFE65100), Color(0xFFD84315))
    )
    hill(Color(0xFFB8702E), h * 0.875f, h * 0.02f, 0.5f)
    val colors = listOf(Color(0xFFE65100), Color(0xFFBF360C), Color(0xFFF9A825), Color(0xFF8D6E63))
    val r = Rng(21)
    // feuilles mortes au sol
    for (i in 0 until 18) {
        leafSpot(
            colors[i % colors.size], r.next() * w, h * (0.9f + r.next() * 0.08f),
            w * 0.03f, r.next() * 180f
        )
    }
    // feuilles qui tombent
    for (i in 0 until 14) {
        leafSpot(
            colors[(i + 1) % colors.size], r.next() * w, r.next() * h * 0.85f,
            w * (0.03f + r.next() * 0.02f), r.next() * 180f
        )
    }
}

private fun DrawScope.winter() {
    val w = size.width
    val h = size.height
    sky(Color(0xFF9FB3C8), Color(0xFFEAF1F7))
    hill(Color(0xFFD7E3EE), h * 0.70f, h * 0.05f, 0.4f)
    hill(Color(0xFFE6EEF5), h * 0.79f, h * 0.04f, -0.3f)
    val green = Color(0xFF2F6B52)
    pine(w * 0.12f, h * 0.84f, w * 0.06f, green, Color.White)
    pine(w * 0.23f, h * 0.83f, w * 0.045f, Color(0xFF3C7C61), Color.White)
    pine(w * 0.89f, h * 0.84f, w * 0.065f, green, Color.White)
    hill(Color(0xFFFAFCFE), h * 0.875f, h * 0.02f, 0.5f)
    val r = Rng(31)
    // flocons
    for (i in 0 until 46) {
        drawCircle(
            Color.White.copy(alpha = 0.55f + r.next() * 0.4f),
            w * (0.004f + r.next() * 0.008f),
            Offset(r.next() * w, r.next() * h * 0.92f)
        )
    }
}
