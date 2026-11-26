package com.perso.garderobe

import android.Manifest
import android.graphics.Color as AColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/** Palette de couleurs prédéfinies (nom, couleur ARGB). */
val PALETTE: List<Pair<String, Int>> = listOf(
    "Noir" to 0xFF111111.toInt(),
    "Blanc" to 0xFFFFFFFF.toInt(),
    "Gris" to 0xFF808080.toInt(),
    "Gris clair" to 0xFFC8C8C8.toInt(),
    "Beige" to 0xFFD8C3A5.toInt(),
    "Marron" to 0xFF6D4C41.toInt(),
    "Marine" to 0xFF1F2A44.toInt(),
    "Denim" to 0xFF3B5B85.toInt(),
    "Bleu" to 0xFF1E5AA8.toInt(),
    "Bleu ciel" to 0xFF87CEEB.toInt(),
    "Vert" to 0xFF2E7D32.toInt(),
    "Kaki" to 0xFF6B7041.toInt(),
    "Jaune" to 0xFFFBC02D.toInt(),
    "Orange" to 0xFFF57C00.toInt(),
    "Rouge" to 0xFFC62828.toInt(),
    "Bordeaux" to 0xFF6D1A2B.toInt(),
    "Rose" to 0xFFE91E8C.toInt(),
    "Violet" to 0xFF6A1B9A.toInt()
)

fun warmthLabel(w: Int) = when (w) {
    1 -> "très léger"
    2 -> "léger"
    3 -> "moyen"
    4 -> "chaud"
    else -> "très chaud"
}

fun sampleClothes(): List<Clothing> {
    fun c(n: String, cat: Category, col: String, size: String, w: Int, wp: Boolean, st: Style): Clothing {
        val argb = PALETTE.first { it.first == col }.second
        return Clothing(name = n, category = cat, colorName = col, colorArgb = argb, size = size,
            warmth = w, waterproof = wp, style = st)
    }
    return listOf(
        c("T-shirt blanc", Category.HAUT, "Blanc", "M", 1, false, Style.DECONTRACTE),
        c("Chemise bleu ciel", Category.HAUT, "Bleu ciel", "M", 2, false, Style.TRAVAIL),
        c("T-shirt noir", Category.HAUT, "Noir", "M", 1, false, Style.SPORT),
        c("Pull marine fin", Category.PULL, "Marine", "M", 3, false, Style.DECONTRACTE),
        c("Gros pull gris", Category.PULL, "Gris", "M", 4, false, Style.DECONTRACTE),
        c("Sweat rouge", Category.PULL, "Rouge", "M", 3, false, Style.DECONTRACTE),
        c("Veste de pluie marine", Category.MANTEAU, "Marine", "M", 2, true, Style.DECONTRACTE),
        c("Manteau d'hiver noir", Category.MANTEAU, "Noir", "M", 5, false, Style.TRAVAIL),
        c("Jean denim", Category.BAS, "Denim", "40", 2, false, Style.DECONTRACTE),
        c("Chino beige", Category.BAS, "Beige", "40", 2, false, Style.TRAVAIL),
        c("Pantalon noir", Category.BAS, "Noir", "40", 3, false, Style.SOIREE),
        c("Short kaki", Category.BAS, "Kaki", "40", 1, false, Style.DECONTRACTE),
        c("Baskets blanches", Category.CHAUSSURES, "Blanc", "42", 1, false, Style.DECONTRACTE),
        c("Bottines noires imperméables", Category.CHAUSSURES, "Noir", "42", 3, true, Style.DECONTRACTE),
        c("Écharpe grise", Category.ACCESSOIRE, "Gris", "-", 3, false, Style.DECONTRACTE)
    )
}

@Composable
fun ColorDot(argb: Int, size: Dp = 28.dp, selected: Boolean = false) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(argb))
            .border(
                if (selected) 3.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                CircleShape
            )
    )
}

// ============================ ÉCRAN TENUE ============================

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OutfitScreen(app: AppState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) {
            scope.launch { app.refreshWeather() }
        } else {
            app.message = "Localisation refusée. Tu peux saisir une ville dans l'onglet Réglages."
        }
    }

    fun refresh() {
        if (app.place == null && !hasLocationPermission(ctx)) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            )
        } else {
            scope.launch { app.refreshWeather() }
        }
    }

    LaunchedEffect(Unit) { if (app.weather == null) refresh() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Ma tenue du jour", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        WeatherCard(app, onRefresh = { refresh() })

        Text("Style", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = app.styleFilter == null,
                onClick = { app.styleFilter = null },
                label = { Text("Tous") }
            )
            Style.entries.forEach { s ->
                FilterChip(
                    selected = app.styleFilter == s,
                    onClick = { app.styleFilter = s },
                    label = { Text(s.label) }
                )
            }
        }

        Button(
            onClick = { scope.launch { app.suggest(false) } },
            enabled = app.weather != null && !app.loading,
            modifier = Modifier.fillMaxWidth().height(64.dp)
        ) {
            Text("Que mettre aujourd'hui ?", style = MaterialTheme.typography.titleMedium)
        }

        when (val r = app.result) {
            is OutfitResult.Ok -> {
                OutfitCard(r.outfit)
                OutlinedButton(
                    onClick = { scope.launch { app.suggest(true) } },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) { Text("Autre proposition") }
            }
            is OutfitResult.Missing -> Text(r.message, color = MaterialTheme.colorScheme.error)
            null -> {}
        }
    }
}

@Composable
fun WeatherCard(app: AppState, onRefresh: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val w = app.weather
            if (app.loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    Text("Récupération de la météo…")
                }
            } else if (w != null) {
                Text("${w.city} · ${WeatherApi.describe(w.code)}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${w.feelsLike.roundToInt()}°C ressentis (réel ${w.temperature.roundToInt()}°C)",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text("Min ${w.tempMin.roundToInt()}° · Max ${w.tempMax.roundToInt()}° · Vent ${w.windKmh.roundToInt()} km/h")
                val mm = "%.1f".format(max(w.rainSumToday, w.precipitation))
                Text(
                    when {
                        w.isSnowing -> "Neige en cours"
                        w.isRaining -> "Pluie : $mm mm aujourd'hui"
                        else -> "Pas de pluie prévue"
                    }
                )
            } else {
                Text("Météo non chargée.")
            }
            app.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            OutlinedButton(
                onClick = onRefresh,
                enabled = !app.loading,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Actualiser la météo") }
        }
    }
}

@Composable
fun OutfitCard(o: Outfit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            o.slots().forEach { (label, item) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorDot(item.colorArgb)
                    Column {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                        Text(item.name, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            HorizontalDivider()
            Text(o.explanation, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ============================ ÉCRAN GARDE-ROBE ============================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeScreen(app: AppState) {
    var editing by remember { mutableStateOf<Clothing?>(null) }
    var creating by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf<Category?>(null) }
    var toDelete by remember { mutableStateOf<Clothing?>(null) }

    if (creating || editing != null) {
        ClothingForm(
            initial = editing,
            onSave = { app.addOrUpdate(it); creating = false; editing = null },
            onCancel = { creating = false; editing = null }
        )
    } else {
        val shown = app.clothes.filter { filter == null || it.category == filter }
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("Tout") })
                    }
                    items(Category.entries.toList()) { c ->
                        FilterChip(selected = filter == c, onClick = { filter = c }, label = { Text(c.label) })
                    }
                }
                if (app.clothes.isEmpty()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Ta garde-robe est vide. Ajoute tes vêtements avec le bouton « Ajouter ».")
                        OutlinedButton(onClick = { app.addSamples() }) { Text("Ajouter des vêtements d'exemple") }
                    }
                } else if (shown.isEmpty()) {
                    Text("Aucun vêtement dans cette catégorie.", Modifier.padding(16.dp))
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shown, key = { it.id }) { c ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ColorDot(c.colorArgb, 36.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${c.category.label} · ${c.colorName} · taille ${c.size}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "Chaleur ${c.warmth}/5 · ${c.style.label}" +
                                            if (c.waterproof) " · imperméable" else "",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                IconButton(onClick = { editing = c }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Modifier")
                                }
                                IconButton(onClick = { toDelete = c }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Supprimer")
                                }
                            }
                        }
                    }
                }
            }
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Ajouter") }
            )
        }
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Supprimer ?") },
            text = { Text("« ${c.name} » sera retiré de ta garde-robe.") },
            confirmButton = { TextButton(onClick = { app.remove(c); toDelete = null }) { Text("Supprimer") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Annuler") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ClothingForm(initial: Clothing?, onSave: (Clothing) -> Unit, onCancel: () -> Unit) {
    BackHandler { onCancel() }

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: Category.HAUT) }
    var colorArgb by remember { mutableIntStateOf(initial?.colorArgb ?: PALETTE[0].second) }
    var colorName by remember { mutableStateOf(initial?.colorName ?: PALETTE[0].first) }
    var custom by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(initial?.size ?: "") }
    var warmth by remember { mutableIntStateOf(initial?.warmth ?: 2) }
    var waterproof by remember { mutableStateOf(initial?.waterproof ?: false) }
    var style by remember { mutableStateOf(initial?.style ?: Style.DECONTRACTE) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            if (initial == null) "Nouveau vêtement" else "Modifier le vêtement",
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Nom (ex : Jean slim bleu)") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        Text("Catégorie", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Category.entries.forEach { c ->
                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
            }
        }

        Text("Couleur", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PALETTE.forEach { (n, argb) ->
                Box(Modifier.clickable { colorArgb = argb; colorName = n; custom = false }) {
                    ColorDot(argb, 40.dp, selected = !custom && colorArgb == argb)
                }
            }
        }
        FilterChip(selected = custom, onClick = { custom = !custom }, label = { Text("Couleur personnalisée") })
        if (custom) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorDot(colorArgb, 40.dp)
                Text("Règle les curseurs")
            }
            Text("Rouge")
            Slider(
                value = AColor.red(colorArgb).toFloat(),
                onValueChange = { colorArgb = AColor.rgb(it.roundToInt(), AColor.green(colorArgb), AColor.blue(colorArgb)) },
                valueRange = 0f..255f
            )
            Text("Vert")
            Slider(
                value = AColor.green(colorArgb).toFloat(),
                onValueChange = { colorArgb = AColor.rgb(AColor.red(colorArgb), it.roundToInt(), AColor.blue(colorArgb)) },
                valueRange = 0f..255f
            )
            Text("Bleu")
            Slider(
                value = AColor.blue(colorArgb).toFloat(),
                onValueChange = { colorArgb = AColor.rgb(AColor.red(colorArgb), AColor.green(colorArgb), it.roundToInt()) },
                valueRange = 0f..255f
            )
        }
        OutlinedTextField(
            value = colorName, onValueChange = { colorName = it },
            label = { Text("Nom de la couleur") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = size, onValueChange = { size = it },
            label = { Text("Taille (ex : M, 40, 42)") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        Text("Chaleur : $warmth/5 (${warmthLabel(warmth)})", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = warmth.toFloat(),
            onValueChange = { warmth = it.roundToInt() },
            valueRange = 1f..5f, steps = 3
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = waterproof, onCheckedChange = { waterproof = it })
            Spacer(Modifier.width(12.dp))
            Text("Imperméable")
        }

        Text("Style", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Style.entries.forEach { s ->
                FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s.label) })
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(52.dp)) { Text("Annuler") }
            Button(
                onClick = {
                    onSave(
                        Clothing(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            category = category,
                            colorName = colorName.trim(),
                            colorArgb = colorArgb,
                            size = size.trim(),
                            warmth = warmth,
                            waterproof = waterproof,
                            style = style
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.weight(1f).height(52.dp)
            ) { Text("Enregistrer") }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ============================ ÉCRAN RÉGLAGES ============================

@Composable
fun SettingsScreen(app: AppState) {
    val scope = rememberCoroutineScope()
    var cityInput by remember { mutableStateOf("") }
    var info by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            info = try {
                app.export(uri)
                "Sauvegarde enregistrée ✔"
            } catch (e: Exception) {
                "Échec de l'export : ${e.message}"
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            info = try {
                "${app.importMerge(uri)} vêtement(s) importé(s) ✔"
            } catch (e: Exception) {
                "Fichier invalide : ${e.message}"
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Réglages", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Text("Lieu de la météo", style = MaterialTheme.typography.titleMedium)
        Text("Actuel : ${app.place?.name ?: "position GPS du téléphone"}")
        OutlinedTextField(
            value = cityInput, onValueChange = { cityInput = it },
            label = { Text("Ville (ex : Lyon)") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { scope.launch { info = if (app.setCity(cityInput)) "Ville enregistrée ✔" else app.message } },
            enabled = cityInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Utiliser cette ville") }
        OutlinedButton(
            onClick = {
                app.useGps()
                info = "GPS activé : appuie sur « Actualiser la météo » dans l'onglet Tenue."
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Revenir à ma position GPS") }

        HorizontalDivider()

        Text("Sauvegarde de la garde-robe", style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = { exportLauncher.launch("garde-robe.json") },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Exporter (JSON)") }
        OutlinedButton(
            onClick = { importLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Importer (JSON)") }

        info?.let { Text(it) }
    }
}
