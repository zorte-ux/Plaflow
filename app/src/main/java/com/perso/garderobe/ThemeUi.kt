package com.perso.garderobe

import android.graphics.Color as AColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Couleurs proposées pour l'appli (nom, couleur). */
private val ACCENTS = listOf(
    "Indigo" to 0xFF4F46E5.toInt(),
    "Bleu" to 0xFF2563EB.toInt(),
    "Turquoise" to 0xFF0D9488.toInt(),
    "Vert" to 0xFF16A34A.toInt(),
    "Orange" to 0xFFEA580C.toInt(),
    "Rouge" to 0xFFDC2626.toInt(),
    "Rose" to 0xFFDB2777.toInt(),
    "Violet" to 0xFF7C3AED.toInt(),
    "Noir" to 0xFF111111.toInt()
)

private const val DEFAULT_ACCENT = 0xFF4F46E5.toInt()

/** En-tête Réglages : logo Plaflow. */
@Composable
fun BrandHeader(app: AppState) {
    AppCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.plaflow_logo),
                contentDescription = "Plaflow",
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.height(84.dp).aspectRatio(700f / 380f)
            )
            Text(
                "Ta tenue du jour, selon la météo · build ${app.installedBuild}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Carte Réglages : mode clair/sombre, couleur de l'appli, fond noir pur. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeSettingsCard(app: AppState) {
    var custom by remember { mutableStateOf(false) }
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(R.drawable.pf_palette, "Apparence")

            Text("Mode", fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Automatique", 1 to "Clair", 2 to "Sombre").forEach { (mode, label) ->
                    FilterChip(
                        selected = app.themeMode == mode,
                        onClick = { app.setTheme(mode) },
                        label = { Text(label) }
                    )
                }
            }

            Text("Couleur de l'appli", fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ACCENTS.forEach { (_, argb) ->
                    Box(Modifier.clickable { app.updateAccent(argb); custom = false }) {
                        ColorDot(argb, 40.dp, selected = !custom && app.accent == argb)
                    }
                }
                FilterChip(
                    selected = custom,
                    onClick = { custom = !custom },
                    label = { Text("Personnalisée") }
                )
            }
            if (custom) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorDot(app.accent, 40.dp)
                    Text("Règle les curseurs")
                }
                Text("Rouge")
                Slider(
                    value = AColor.red(app.accent).toFloat(),
                    onValueChange = { app.updateAccent(AColor.rgb(it.roundToInt(), AColor.green(app.accent), AColor.blue(app.accent))) },
                    valueRange = 0f..255f
                )
                Text("Vert")
                Slider(
                    value = AColor.green(app.accent).toFloat(),
                    onValueChange = { app.updateAccent(AColor.rgb(AColor.red(app.accent), it.roundToInt(), AColor.blue(app.accent))) },
                    valueRange = 0f..255f
                )
                Text("Bleu")
                Slider(
                    value = AColor.blue(app.accent).toFloat(),
                    onValueChange = { app.updateAccent(AColor.rgb(AColor.red(app.accent), AColor.green(app.accent), it.roundToInt())) },
                    valueRange = 0f..255f
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = app.amoled, onCheckedChange = { app.updateAmoled(it) })
                Spacer(Modifier.width(12.dp))
                Text("Fond noir pur en mode sombre (écrans OLED)", modifier = Modifier.weight(1f))
            }

            TextButton(onClick = {
                app.updateAccent(DEFAULT_ACCENT)
                app.updateAmoled(false)
                app.setTheme(0)
                custom = false
            }) { Text("↩︎ Rétablir le thème par défaut") }
        }
    }
}
