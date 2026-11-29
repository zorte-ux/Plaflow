package com.perso.garderobe

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = remember { AppState(applicationContext) }
            GarderobeTheme(app.themeMode, app.accent, app.amoled) { Root(app) }
        }
    }
}

// ---------------------------------------------------------------------------
// Thème : palette indigo / turquoise, coins arrondis, clair / sombre / auto.
// ---------------------------------------------------------------------------

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

/** Couleur d'accent utilisable : si elle est trop claire, on la fonce (texte blanc lisible). */
fun usableAccent(argb: Int): Color {
    val c = Color(argb)
    return if (c.luminance() > 0.6f) lerp(c, Color.Black, 0.35f) else c
}

private fun shiftHue(c: Color, deg: Float): Color {
    val hsv = FloatArray(3)
    AColor.colorToHSV(c.toArgb(), hsv)
    hsv[0] = (hsv[0] + deg) % 360f
    return Color(AColor.HSVToColor(hsv))
}

private fun lightSchemeFor(a: Color): ColorScheme {
    val sec = shiftHue(a, 40f)
    return lightColorScheme(
        primary = a,
        onPrimary = if (a.luminance() > 0.5f) Color.Black else Color.White,
        primaryContainer = lerp(a, Color.White, 0.85f),
        onPrimaryContainer = lerp(a, Color.Black, 0.6f),
        secondary = sec,
        onSecondary = Color.White,
        secondaryContainer = lerp(sec, Color.White, 0.85f),
        onSecondaryContainer = lerp(sec, Color.Black, 0.6f),
        background = lerp(Color.White, a, 0.04f),
        onBackground = Color(0xFF16161D),
        surface = Color.White,
        onSurface = Color(0xFF16161D),
        surfaceVariant = lerp(Color.White, a, 0.10f),
        onSurfaceVariant = Color(0xFF4A4A5A),
        outline = Color(0xFFB7B7C9)
    )
}

private fun darkSchemeFor(a: Color, amoled: Boolean): ColorScheme {
    val p = lerp(a, Color.White, 0.45f)
    val sec = shiftHue(p, 40f)
    return darkColorScheme(
        primary = p,
        onPrimary = Color(0xFF101018),
        primaryContainer = lerp(a, Color.Black, 0.45f),
        onPrimaryContainer = lerp(a, Color.White, 0.85f),
        secondary = sec,
        onSecondary = Color(0xFF101018),
        secondaryContainer = lerp(sec, Color.Black, 0.6f),
        onSecondaryContainer = lerp(sec, Color.White, 0.85f),
        background = if (amoled) Color.Black else lerp(Color(0xFF0E0F14), a, 0.07f),
        onBackground = Color(0xFFEDEDF5),
        surface = if (amoled) Color(0xFF0C0C0F) else lerp(Color(0xFF181920), a, 0.08f),
        onSurface = Color(0xFFEDEDF5),
        surfaceVariant = lerp(Color(0xFF24252E), a, 0.12f),
        onSurfaceVariant = Color(0xFFC4C4D6),
        outline = Color(0xFF6E6F86)
    )
}

/** mode : 0 = automatique (suit le téléphone), 1 = clair, 2 = sombre. accent : couleur principale (ARGB). */
@Composable
fun GarderobeTheme(mode: Int, accent: Int, amoled: Boolean, content: @Composable () -> Unit) {
    val dark = when (mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    SideEffect {
        (ctx as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark }
        )
    }
    val a = usableAccent(accent)
    MaterialTheme(
        colorScheme = if (dark) darkSchemeFor(a, amoled) else lightSchemeFor(a),
        shapes = AppShapes,
        content = content
    )
}

fun hasLocationPermission(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** État de l'application (garde-robe, météo, tenue proposée, réglages). */
class AppState(context: Context) {
    private val appContext = context.applicationContext
    private val storage = Storage(appContext)

    val clothes = mutableStateListOf<Clothing>()
    var place by mutableStateOf<Place?>(storage.loadPlace()) // ville choisie (null = GPS)
    var weather by mutableStateOf<Weather?>(null)
    var loading by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var styleFilter by mutableStateOf<Style?>(null)
    var result by mutableStateOf<OutfitResult?>(null)
    var themeMode by mutableIntStateOf(storage.loadTheme())
    var accent by mutableIntStateOf(storage.loadAccent())
    var amoled by mutableStateOf(storage.loadAmoled())
    var wornSignature by mutableStateOf<String?>(null)
    private val seen = mutableSetOf<String>()

    // ---- mise à jour depuis GitHub ----
    var update by mutableStateOf<UpdateInfo?>(null)
    var updateMessage by mutableStateOf<String?>(null)
    var updateChecking by mutableStateOf(false)
    var updateProgress by mutableStateOf<Float?>(null) // null = pas de téléchargement en cours
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val installedBuild: Long get() = Updater.installedVersion(appContext)

    suspend fun checkUpdate(manual: Boolean) {
        if (updateChecking || updateProgress != null) return
        updateChecking = true
        if (manual) updateMessage = null
        try {
            val info = Updater.check(appContext)
            update = info
            if (manual) updateMessage = if (info == null) "Tu as déjà la dernière version" else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (manual) updateMessage = "Vérification impossible : ${e.message ?: "erreur réseau"}"
        } finally {
            updateChecking = false
        }
    }

    /** Télécharge puis installe la mise à jour (continue même si tu changes d'onglet). */
    fun startUpdate() {
        scope.launch { downloadAndInstall() }
    }

    private suspend fun downloadAndInstall() {
        val info = update ?: return
        if (updateProgress != null) return
        if (!Updater.canInstall(appContext)) {
            updateMessage = "Autorise d'abord l'installation depuis Plaflow, puis reviens appuyer sur « Mettre à jour »."
            Updater.openInstallSettings(appContext)
            return
        }
        updateMessage = null
        updateProgress = 0f
        try {
            val file = Updater.download(appContext, info) { updateProgress = it }
            Updater.install(appContext, file)
            updateMessage = "Installation lancée : valide à l'écran, l'appli va redémarrer."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            updateMessage = "Mise à jour impossible : ${e.message ?: "erreur"}"
        } finally {
            updateProgress = null
        }
    }

    init {
        clothes.addAll(storage.loadWardrobe())
    }

    private fun save() = storage.saveWardrobe(clothes.toList())

    fun setTheme(mode: Int) {
        themeMode = mode
        storage.saveTheme(mode)
    }

    fun updateAccent(argb: Int) {
        accent = argb
        storage.saveAccent(argb)
    }

    fun updateAmoled(on: Boolean) {
        amoled = on
        storage.saveAmoled(on)
    }

    fun addOrUpdate(c: Clothing, clearResult: Boolean = true) {
        val i = clothes.indexOfFirst { it.id == c.id }
        if (i >= 0) clothes[i] = c else clothes.add(c)
        if (clearResult) result = null
        save()
    }

    fun remove(c: Clothing) {
        clothes.removeAll { it.id == c.id }
        PhotoStore.delete(appContext, c.id)
        result = null
        save()
    }

    fun toggleFavorite(c: Clothing) = addOrUpdate(c.copy(favorite = !c.favorite), clearResult = false)

    fun toggleDirty(c: Clothing) = addOrUpdate(c.copy(dirty = !c.dirty), clearResult = false)

    fun markAllClean() {
        for (i in clothes.indices) {
            if (clothes[i].dirty) clothes[i] = clothes[i].copy(dirty = false)
        }
        save()
    }

    fun addSamples() {
        sampleClothes().forEach { clothes.add(it) }
        save()
    }

    /** Enregistre que la tenue a été portée aujourd'hui (rotation + compteur). */
    fun wearToday(o: Outfit) {
        val today = LocalDate.now().toEpochDay()
        val ids = o.slots().map { it.item.id }.toSet()
        for (i in clothes.indices) {
            val c = clothes[i]
            if (c.id in ids) clothes[i] = c.copy(wornCount = c.wornCount + 1, lastWorn = today)
        }
        wornSignature = o.signature
        save()
    }

    fun export(uri: Uri) = storage.exportTo(uri, clothes.toList())

    /** Fusionne une sauvegarde : mêmes identifiants = remplacés, nouveaux = ajoutés. */
    fun importMerge(uri: Uri): Int {
        val list = storage.importFrom(uri)
        list.forEach { c ->
            val i = clothes.indexOfFirst { it.id == c.id }
            if (i >= 0) clothes[i] = c else clothes.add(c)
        }
        save()
        return list.size
    }

    suspend fun refreshWeather() {
        loading = true
        message = null
        try {
            val p = place ?: run {
                val loc = WeatherApi.currentLocation(appContext)
                if (loc == null) {
                    message = "Position introuvable. Active la localisation ou saisis une ville dans Réglages."
                    return
                }
                Place("Ma position", loc.latitude, loc.longitude)
            }
            weather = WeatherApi.fetchWeather(p)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message = "Impossible de récupérer la météo (${e.message ?: "erreur réseau"})."
        } finally {
            loading = false
        }
    }

    suspend fun setCity(name: String): Boolean {
        message = null
        val p = try {
            WeatherApi.geocode(name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (p == null) {
            message = "Ville introuvable (ou pas de connexion)."
            return false
        }
        place = p
        storage.savePlace(p)
        refreshWeather()
        return true
    }

    fun useGps() {
        place = null
        storage.savePlace(null)
    }

    suspend fun suggest(another: Boolean) {
        val w = weather
        if (w == null) {
            result = OutfitResult.Missing("Météo indisponible : appuie d'abord sur « Actualiser ».")
            return
        }
        if (!another) seen.clear()
        val style = styleFilter
        val wardrobe = clothes.toList()
        val already = seen.toSet()
        val today = LocalDate.now().toEpochDay()
        val r = withContext(Dispatchers.Default) {
            OutfitEngine.suggest(wardrobe, w, style, already, today)
        }
        if (r is OutfitResult.Ok) {
            if (r.outfit.signature in seen) seen.clear() // toutes les combinaisons ont été vues
            seen.add(r.outfit.signature)
        }
        result = r
    }
}

@Composable
fun Root(app: AppState) {
    var tab by remember { mutableIntStateOf(0) }
    val labels = listOf("Tenue", "Garde-robe", "Réglages")
    val icons = listOf(R.drawable.pf_shirt, R.drawable.pf_hanger, R.drawable.pf_settings)

    LaunchedEffect(Unit) { app.checkUpdate(false) }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                labels.forEachIndexed { i, label ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { PIcon(icons[i]) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            UpdateBanner(app)
            Box(Modifier.weight(1f).fillMaxSize()) {
                when (tab) {
                    0 -> OutfitScreen(app)
                    1 -> WardrobeScreen(app)
                    else -> SettingsScreen(app)
                }
            }
        }
    }
}
