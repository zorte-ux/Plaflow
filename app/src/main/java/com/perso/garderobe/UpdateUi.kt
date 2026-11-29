package com.perso.garderobe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private fun sizeText(bytes: Long): String =
    if (bytes > 0) " · ${(bytes / 1_000_000.0 * 10).roundToInt() / 10.0} Mo" else ""

/** Bandeau affiché en haut de l'appli quand une nouvelle version est disponible. */
@Composable
fun UpdateBanner(app: AppState) {
    val info = app.update ?: return
    val progress = app.updateProgress
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PIcon(R.drawable.pf_sparkles, size = 18.dp, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Nouvelle version disponible",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "Build ${info.versionCode}${sizeText(info.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Button(onClick = { app.startUpdate() }, enabled = progress == null) {
                    Text(if (progress == null) "Mettre à jour" else "${(progress * 100).roundToInt()} %")
                }
            }
            if (progress != null) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
            app.updateMessage?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

/** Carte "Mises à jour" de l'onglet Réglages. */
@Composable
fun UpdateSettingsCard(app: AppState) {
    val scope = rememberCoroutineScope()
    val info = app.update
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(R.drawable.pf_refresh, "Mises à jour")
            Text("Version installée : build ${app.installedBuild}")
            Text(
                "Source : GitHub (${Updater.REPO})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (info != null) {
                Text("Nouvelle version : build ${info.versionCode}", fontWeight = FontWeight.SemiBold)
                if (info.notes.isNotBlank()) {
                    Text(
                        info.notes.take(300),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { app.startUpdate() },
                    enabled = app.updateProgress == null,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    PIcon(R.drawable.pf_download, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Télécharger et installer")
                }
            } else {
                OutlinedButton(
                    onClick = { scope.launch { app.checkUpdate(true) } },
                    enabled = !app.updateChecking,
                    shape = RoundedCornerShape(16.dp)
                ) { Text(if (app.updateChecking) "Vérification…" else "Vérifier maintenant") }
            }
            app.updateMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
