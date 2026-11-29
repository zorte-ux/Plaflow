package com.perso.garderobe

import android.Manifest
import android.graphics.Color as AColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalTime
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

fun warmthDots(w: Int): String = "●".repeat(w) + "○".repeat(5 - w)

fun sampleClothes(): List<Clothing> {
    fun c(
        n: String, cat: Category, col: String, size: String, w: Int, wp: Boolean, st: Style,
        acc: AccessoryType? = null
    ): Clothing {
        val argb = PALETTE.first { it.first == col }.second
        return Clothing(
            name = n, category = cat, colorName = col, colorArgb = argb, size = size,
            warmth = w, waterproof = wp, style = st, accessoryType = acc
        )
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
        c("Écharpe grise", Category.ACCESSOIRE, "Gris", "-", 3, false, Style.DECONTRACTE, AccessoryType.ECHARPE),
        c("Bonnet noir", Category.ACCESSOIRE, "Noir", "-", 3, false, Style.DECONTRACTE, AccessoryType.BONNET),
        c("Casquette beige", Category.ACCESSOIRE, "Beige", "-", 1, false, Style.DECONTRACTE, AccessoryType.CASQUETTE),
        c("Sacoche marron", Category.ACCESSOIRE, "Marron", "-", 1, false, Style.DECONTRACTE, AccessoryType.SACOCHE)
    )
}

// ============================ COMPOSANTS COMMUNS ============================

/** Carte arrondie avec une légère ombre. */
@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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

/** Vignette d'un vêtement : sa photo si elle existe, sinon un carré de sa couleur avec une icône. */
@Composable
fun ItemThumb(
    id: String, photoRev: Int, argb: Int, category: Category, size: Dp,
    accessoryType: AccessoryType? = null
) {
    val ctx = LocalContext.current
    val bmp = remember(id, photoRev) { if (photoRev > 0) PhotoStore.load(ctx, id) else null }
    val shape = RoundedCornerShape(size / 4)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(shape)
        )
    } else {
        Box(
            Modifier
                .size(size)
                .clip(shape)
                .background(Color(argb))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), shape),
            contentAlignment = Alignment.Center
        ) {
            val base = Color(argb)
            val fg = if (base.luminance() > 0.55f) Color(0xFF2A2A33) else Color.White
            PIcon(clothingIconRes(category, accessoryType), size = size * 0.5f, tint = fg)
        }
    }
}

@Composable
fun StatPill(text: String, icon: Int? = null) {
    Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.22f)) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) PIcon(icon, size = 16.dp, tint = Color.White)
            Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Une ligne « icône + texte + interrupteur ». */
@Composable
fun SwitchRow(icon: Int, text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = checked, onCheckedChange = onChange)
        Spacer(Modifier.width(12.dp))
        PIcon(icon, size = 20.dp, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon(greetingIconRes(), size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    greeting(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "Ta tenue du jour",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        WeatherHero(app, onRefresh = { refresh() })

        val w = app.weather
        if (w != null) {
            val tips = OutfitEngine.tips(w, Rules.effectiveTemperature(w))
            if (tips.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        tips.forEach { tip ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PIcon(tip.icon, size = 22.dp, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Text(
                                    tip.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        StyleFilterBar(selected = app.styleFilter, onSelect = { app.styleFilter = it })

        Button(
            onClick = { scope.launch { app.suggest(false) } },
            enabled = app.weather != null && !app.loading,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(64.dp)
        ) {
            PIcon(R.drawable.pf_sparkles, size = 24.dp)
            Spacer(Modifier.width(10.dp))
            Text("Que mettre aujourd'hui ?", style = MaterialTheme.typography.titleMedium)
        }

        when (val r = app.result) {
            is OutfitResult.Ok -> {
                OutfitCard(r.outfit)
                val worn = app.wornSignature == r.outfit.signature
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { scope.launch { app.suggest(true) } },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) {
                        PIcon(R.drawable.pf_refresh, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Autre idée")
                    }
                    Button(
                        onClick = { app.wearToday(r.outfit) },
                        enabled = !worn,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) {
                        PIcon(R.drawable.pf_check, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(if (worn) "Portée" else "Je la porte")
                    }
                }
            }
            is OutfitResult.Missing -> Text(r.message, color = MaterialTheme.colorScheme.error)
            null -> {}
        }
    }
}

@Composable
fun WeatherHero(app: AppState, onRefresh: () -> Unit) {
    val w = app.weather
    val gradient = when {
        w != null && w.isSnowing -> listOf(Color(0xFF4A6FA5), Color(0xFF9DB7D5))
        w != null && w.isRaining -> listOf(Color(0xFF334155), Color(0xFF64748B))
        w != null && w.code <= 1 -> listOf(Color(0xFFF97316), Color(0xFFFBBF24))
        else -> usableAccent(app.accent).let { a -> listOf(a, lerp(a, Color.White, 0.3f)) }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(gradient), RoundedCornerShape(28.dp))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (w != null) {
                        PIcon(R.drawable.pf_pin, size = 20.dp, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        if (w != null) w.city else "Météo",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                TextButton(onClick = onRefresh, enabled = !app.loading) {
                    PIcon(R.drawable.pf_refresh, size = 18.dp, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Actualiser", color = Color.White)
                }
            }
            if (app.loading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                    Text("Récupération de la météo…", color = Color.White)
                }
            } else if (w != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${w.temperature.roundToInt()}°",
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "${WeatherApi.describe(w.code)} · ressenti ${w.feelsLike.roundToInt()}°",
                            color = Color.White
                        )
                    }
                    PIcon(weatherIconRes(w.code, w.isSnowing), size = 76.dp, tint = Color.White)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("↓${w.tempMin.roundToInt()}° ↑${w.tempMax.roundToInt()}°")
                    StatPill("${w.windKmh.roundToInt()} km/h", R.drawable.pf_wind)
                    StatPill("${w.rainChance.roundToInt()} %", R.drawable.pf_umbrella)
                }
            } else {
                Text("Météo non chargée.", color = Color.White)
            }
            app.message?.let { Text(it, color = Color.White, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
fun OutfitCard(o: Outfit) {
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutfitFigure(o)
            o.slots().forEachIndexed { index, (label, item) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ItemThumb(item.id, item.photoRev, item.colorArgb, item.category, 64.dp, item.accessoryType)
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${index + 1} · ${label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            (if (item.hasWarmth) "${item.colorLabel} · chaleur ${item.warmth}/5" else item.colorLabel) +
                                if (item.waterproof) " · imperméable" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.favorite) PIcon(R.drawable.pf_heart_fill, size = 20.dp, tint = Color(0xFFE53935))
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    o.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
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
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableIntStateOf(0) } // 0 = tête → pieds, 1 = A → Z, 2 = plus portés
    var toDelete by remember { mutableStateOf<Clothing?>(null) }

    if (creating || editing != null) {
        ClothingForm(
            initial = editing,
            onSave = { app.addOrUpdate(it); creating = false; editing = null },
            onCancel = { creating = false; editing = null },
            onDelete = { toDelete = editing }
        )
    } else {
        val shown = app.clothes
            .filter { c ->
                (filter == null || filter in c.categories) &&
                    (query.isBlank() ||
                        c.name.contains(query, ignoreCase = true) ||
                        c.colors.any { it.name.contains(query, ignoreCase = true) })
            }
            .let { list ->
                when (sortMode) {
                    1 -> list.sortedBy { it.name.lowercase() }
                    2 -> list.sortedWith(compareByDescending<Clothing> { it.wornCount }.thenBy { it.name.lowercase() })
                    else -> list.sortedWith(compareBy<Clothing>({ it.bodyOrder() }, { it.name.lowercase() }))
                }
            }
        val dirtyCount = app.clothes.count { it.dirty }

        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Text(
                    "Ma garde-robe",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
                )
                Text(
                    "${app.clothes.size} vêtement(s)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Rechercher (nom, couleur)") },
                    leadingIcon = { PIcon(R.drawable.pf_search, size = 20.dp) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("Tout") })
                    }
                    items(Category.entries.toList()) { c ->
                        FilterChip(selected = filter == c, onClick = { filter = c }, label = { Text(c.label) })
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf(0 to "↕ Tête → pieds", 1 to "A → Z", 2 to "Plus portés")) { (m, label) ->
                        FilterChip(selected = sortMode == m, onClick = { sortMode = m }, label = { Text(label) })
                    }
                }
                if (dirtyCount > 0) {
                    TextButton(
                        onClick = { app.markAllClean() },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        PIcon(R.drawable.pf_basket, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Tout remettre au propre ($dirtyCount au sale)")
                    }
                }
                if (app.clothes.isEmpty()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Ta garde-robe est vide. Ajoute tes vêtements avec le bouton « Ajouter ».")
                        OutlinedButton(onClick = { app.addSamples() }) { Text("Ajouter des vêtements d'exemple") }
                    }
                } else if (shown.isEmpty()) {
                    Text("Aucun vêtement ne correspond.", Modifier.padding(16.dp))
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(shown, key = { it.id }) { c ->
                        AppCard(
                            Modifier
                                .fillMaxWidth()
                                .alpha(if (c.dirty) 0.55f else 1f)
                                .clickable { editing = c }
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ItemThumb(c.id, c.photoRev, c.colorArgb, c.category, 68.dp, c.accessoryType)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        c.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${c.categoryLabel} · ${c.colorLabel} · ${c.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        (if (c.hasWarmth) "${warmthDots(c.warmth)} · " else "") +
                                            c.styleLabel +
                                            if (c.waterproof) " · imperméable" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (c.wornCount > 0) {
                                        Text(
                                            "Porté ${c.wornCount} fois",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(onClick = { app.toggleFavorite(c) }) {
                                        PIcon(
                                            if (c.favorite) R.drawable.pf_heart_fill else R.drawable.pf_heart,
                                            size = 24.dp,
                                            tint = if (c.favorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { app.toggleDirty(c) }) {
                                        PIcon(
                                            if (c.dirty) R.drawable.pf_basket else R.drawable.pf_sparkles,
                                            size = 22.dp,
                                            tint = if (c.dirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Text("＋ Ajouter", fontWeight = FontWeight.SemiBold) }
        }
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Supprimer ?") },
            text = { Text("« ${c.name} » sera retiré de ta garde-robe.") },
            confirmButton = {
                TextButton(onClick = {
                    app.remove(c)
                    toDelete = null
                    editing = null
                    creating = false
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Annuler") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ClothingForm(
    initial: Clothing?,
    onSave: (Clothing) -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val ctx = LocalContext.current
    val itemId = remember { initial?.id ?: UUID.randomUUID().toString() }
    val baseRev = initial?.photoRev ?: 0

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var cats by remember { mutableStateOf(initial?.categories ?: listOf(Category.HAUT)) }
    var colors by remember {
        mutableStateOf(initial?.colors ?: listOf(ColorSpot(PALETTE[0].first, PALETTE[0].second)))
    }
    var custom by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customArgb by remember { mutableIntStateOf(0xFF808080.toInt()) }
    var size by remember { mutableStateOf(initial?.size ?: "") }
    var warmth by remember { mutableIntStateOf(initial?.warmth ?: 2) }
    var waterproof by remember { mutableStateOf(initial?.waterproof ?: false) }
    var styles by remember { mutableStateOf(initial?.styles ?: listOf(Style.DECONTRACTE)) }
    var accType by remember { mutableStateOf(initial?.accessoryType ?: AccessoryType.ECHARPE) }
    var favorite by remember { mutableStateOf(initial?.favorite ?: false) }
    var dirty by remember { mutableStateOf(initial?.dirty ?: false) }
    var photoRev by remember { mutableIntStateOf(baseRev) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && PhotoStore.save(ctx, itemId, uri)) {
            photoRev = max(photoRev, baseRev) + 1
        }
    }

    val category = cats.first()
    val colorArgb = colors.first().argb
    // Pas de chaleur pour les chaussures ni pour les accessoires sans rapport avec le froid.
    val usesWarmth = cats.any {
        it == Category.HAUT || it == Category.PULL || it == Category.BAS || it == Category.MANTEAU
    } || (Category.ACCESSOIRE in cats &&
        (accType == AccessoryType.BONNET || accType == AccessoryType.ECHARPE || accType == AccessoryType.GANTS))

    val cancel = {
        if (initial == null && photoRev > 0) PhotoStore.delete(ctx, itemId)
        onCancel()
    }
    BackHandler { cancel() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            if (initial == null) "Nouveau vêtement" else "Modifier le vêtement",
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ItemThumb(
                itemId, photoRev, colorArgb, category, 96.dp,
                if (category == Category.ACCESSOIRE) accType else null
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    PIcon(R.drawable.pf_camera, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Choisir une photo")
                }
                if (photoRev > 0) {
                    TextButton(onClick = { photoRev = 0 }) { Text("Retirer la photo") }
                }
            }
        }

        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Nom (ex : Jean slim bleu)") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        SectionTitle("Catégories")
        Text(
            "Tu peux en choisir plusieurs (ex : un sweat = Haut + Pull / veste).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Category.entries.forEach { c ->
                FilterChip(
                    selected = c in cats,
                    onClick = {
                        cats = if (c in cats) {
                            if (cats.size > 1) cats - c else cats
                        } else cats + c
                    },
                    label = { Text(c.label) }
                )
            }
        }
        if (Category.ACCESSOIRE in cats) {
            SectionTitle("Type d'accessoire")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccessoryType.entries.forEach { t ->
                    FilterChip(
                        selected = accType == t,
                        onClick = { accType = t },
                        leadingIcon = { PIcon(accessoryIconRes(t), size = 18.dp) },
                        label = { Text(t.label) }
                    )
                }
            }
        }

        SectionTitle("Couleurs")
        Text(
            "Touche pour ajouter ou retirer. La 1re est la couleur principale ; les autres font des rayures sur le dessin.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PALETTE.forEach { (n, argb) ->
                val on = colors.any { it.argb == argb }
                Box(
                    Modifier.clickable {
                        colors = if (on) {
                            if (colors.size > 1) colors.filterNot { it.argb == argb } else colors
                        } else colors + ColorSpot(n, argb)
                    }
                ) {
                    ColorDot(argb, 40.dp, selected = on)
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            colors.forEachIndexed { i, c ->
                FilterChip(
                    selected = true,
                    onClick = { if (colors.size > 1) colors = colors.filterIndexed { j, _ -> j != i } },
                    leadingIcon = { ColorDot(c.argb, 18.dp) },
                    trailingIcon = { PIcon(R.drawable.pf_close, size = 14.dp) },
                    label = { Text(c.name + if (i == 0) " · principale" else "") }
                )
            }
        }
        FilterChip(selected = custom, onClick = { custom = !custom }, label = { Text("＋ Couleur personnalisée") })
        if (custom) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorDot(customArgb, 40.dp)
                Text("Règle les curseurs")
            }
            Text("Rouge")
            Slider(
                value = AColor.red(customArgb).toFloat(),
                onValueChange = { customArgb = AColor.rgb(it.roundToInt(), AColor.green(customArgb), AColor.blue(customArgb)) },
                valueRange = 0f..255f
            )
            Text("Vert")
            Slider(
                value = AColor.green(customArgb).toFloat(),
                onValueChange = { customArgb = AColor.rgb(AColor.red(customArgb), it.roundToInt(), AColor.blue(customArgb)) },
                valueRange = 0f..255f
            )
            Text("Bleu")
            Slider(
                value = AColor.blue(customArgb).toFloat(),
                onValueChange = { customArgb = AColor.rgb(AColor.red(customArgb), AColor.green(customArgb), it.roundToInt()) },
                valueRange = 0f..255f
            )
            OutlinedTextField(
                value = customName, onValueChange = { customName = it },
                label = { Text("Nom de la couleur") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                colors = colors + ColorSpot(customName.trim().ifBlank { "Perso" }, customArgb)
                custom = false
                customName = ""
            }) { Text("Ajouter cette couleur") }
        }

        OutlinedTextField(
            value = size, onValueChange = { size = it },
            label = { Text("Taille (ex : M, 40, 42)") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        if (usesWarmth) {
            SectionTitle("Chaleur : $warmth/5 (${warmthLabel(warmth)})")
            Slider(
                value = warmth.toFloat(),
                onValueChange = { warmth = it.roundToInt() },
                valueRange = 1f..5f, steps = 3
            )
        }

        SwitchRow(R.drawable.pf_drop, "Imperméable", waterproof) { waterproof = it }
        SwitchRow(R.drawable.pf_heart, "Favori (proposé plus souvent)", favorite) { favorite = it }
        SwitchRow(R.drawable.pf_basket, "Au sale (jamais proposé)", dirty) { dirty = it }

        SectionTitle("Styles")
        Text(
            "Tu peux en choisir plusieurs (ex : un blazer = Travail + Soirée).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        StyleMultiPicker(selected = styles, onChange = { styles = it })

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { cancel() },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f).height(54.dp)
            ) { Text("Annuler") }
            Button(
                onClick = {
                    if (photoRev == 0 && baseRev > 0) PhotoStore.delete(ctx, itemId)
                    onSave(
                        Clothing(
                            id = itemId,
                            name = name.trim(),
                            category = cats.first(),
                            extraCategories = cats.drop(1),
                            colorName = colors.first().name.trim(),
                            colorArgb = colors.first().argb,
                            extraColors = colors.drop(1),
                            size = size.trim(),
                            warmth = if (usesWarmth) warmth else 2,
                            waterproof = waterproof,
                            style = styles.first(),
                            extraStyles = styles.drop(1),
                            favorite = favorite,
                            dirty = dirty,
                            wornCount = initial?.wornCount ?: 0,
                            lastWorn = initial?.lastWorn ?: 0L,
                            photoRev = photoRev,
                            accessoryType = if (Category.ACCESSOIRE in cats) accType else null
                        )
                    )
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f).height(54.dp)
            ) { Text("Enregistrer") }
        }
        if (initial != null) {
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                PIcon(R.drawable.pf_trash, size = 18.dp, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("Supprimer ce vêtement", color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ============================ ÉCRAN RÉGLAGES ============================

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
                "Sauvegarde enregistrée"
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
                "${app.importMerge(uri)} vêtement(s) importé(s)"
            } catch (e: Exception) {
                "Fichier invalide : ${e.message}"
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Réglages", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        BrandHeader(app)

        ThemeSettingsCard(app)

        UpdateSettingsCard(app)

        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(R.drawable.pf_chart, "Statistiques")
                val total = app.clothes.size
                val fav = app.clothes.count { it.favorite }
                val dirty = app.clothes.count { it.dirty }
                val most = app.clothes.filter { it.wornCount > 0 }.maxByOrNull { it.wornCount }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconLabel(R.drawable.pf_shirt, "$total vêtements", tint = MaterialTheme.colorScheme.primary)
                    IconLabel(R.drawable.pf_heart_fill, "$fav favoris", tint = Color(0xFFE53935))
                    IconLabel(R.drawable.pf_basket, "$dirty au sale", tint = MaterialTheme.colorScheme.primary)
                }
                if (most != null) {
                    IconLabel(
                        R.drawable.pf_trophy,
                        "Le plus porté : ${most.name} (${most.wornCount} fois)",
                        tint = Color(0xFFF59E0B)
                    )
                }
                Text(
                    "Astuce : « Je la porte » sur l'écran Tenue fait tourner tes vêtements pour éviter de remettre toujours les mêmes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(R.drawable.pf_pin, "Lieu de la météo")
                Text("Actuel : ${app.place?.name ?: "position GPS du téléphone"}")
                OutlinedTextField(
                    value = cityInput, onValueChange = { cityInput = it },
                    label = { Text("Ville (ex : Lyon)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { scope.launch { info = if (app.setCity(cityInput)) "Ville enregistrée" else app.message } },
                    enabled = cityInput.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Utiliser cette ville") }
                OutlinedButton(
                    onClick = {
                        app.useGps()
                        info = "GPS activé : appuie sur « Actualiser » dans l'onglet Tenue."
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Revenir à ma position GPS") }
            }
        }

        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(R.drawable.pf_save, "Sauvegarde")
                Button(
                    onClick = { exportLauncher.launch("garde-robe.json") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Exporter (JSON)") }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Importer (JSON)") }
                Text(
                    "Les photos ne sont pas incluses dans la sauvegarde JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        info?.let { Text(it) }
    }
}
