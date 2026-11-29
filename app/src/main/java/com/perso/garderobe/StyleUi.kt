package com.perso.garderobe

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Une tuile de choix : icône au-dessus, nom en dessous. Pleine couleur quand elle est choisie. */
@Composable
fun StyleTile(
    label: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val fg = if (selected) cs.onPrimary else cs.onSurfaceVariant
    Column(
        modifier
            .clip(shape)
            .background(if (selected) cs.primary else cs.surface)
            .border(1.dp, if (selected) Color.Transparent else cs.outline.copy(alpha = 0.4f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PIcon(icon, size = 26.dp, tint = fg)
        Text(
            label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Écran Tenue : choix du style pour la proposition du jour.
 * Une rangée de tuiles qui défile ; « Tous » = aucun filtre.
 */
@Composable
fun StyleFilterBar(selected: Style?, onSelect: (Style?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Style du jour", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (selected == null) "Toutes tes pièces sont possibles"
                    else "Seulement les pièces « ${selected.label} »",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val options: List<Style?> = listOf<Style?>(null) + Style.entries
            options.forEach { s ->
                StyleTile(
                    label = s?.label ?: "Tous",
                    icon = styleIconRes(s),
                    selected = selected == s,
                    onClick = { onSelect(s) },
                    modifier = Modifier.width(96.dp)
                )
            }
        }
    }
}

/** Formulaire vêtement : on peut choisir plusieurs styles (au moins un). */
@Composable
fun StyleMultiPicker(selected: List<Style>, onChange: (List<Style>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Style.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { s ->
                    val on = s in selected
                    StyleTile(
                        label = s.label,
                        icon = styleIconRes(s),
                        selected = on,
                        onClick = {
                            onChange(
                                if (on) {
                                    if (selected.size > 1) selected - s else selected
                                } else selected + s
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}
