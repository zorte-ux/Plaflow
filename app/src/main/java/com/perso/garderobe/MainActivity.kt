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
            GarderobeTheme(app.themeMode) { Root(app) }
        }
    }
}

// ---------------------------------------------------------------------------
// Thème : palette indigo / turquoise, coins arrondis, clair / sombre / auto.
// ---------------------------------------------------------------------------

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B6B),
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    background = Color(0xFFF6F6FB),
    onBackground = Color(0xFF16161D),
    surface = Color.White,
    onSurface = Color(0xFF16161D),
    surfaceVariant = Color(0xFFEAEAF4),
    onSurfaceVariant = Color(0xFF4A4A5A),
    outline = Color(0xFFB7B7C9)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9AA2FF),
    onPrimary = Color(0xFF11124A),
    primaryContainer = Color(0xFF2F2F7A),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0E0F1A),
    onBackground = Color(0xFFEDEDF5),
    surface = Color(0xFF1A1B2B),
    onSurface = Color(0xFFEDEDF5),
    surfaceVariant = Color(0xFF2A2B3F),
    onSurfaceVariant = Color(0xFFC4C4D6),
    outline = Color(0xFF6E6F86)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

/** mode : 0 = automatique (suit le téléphone), 1 = clair, 2 = sombre. */
@Composable
fun GarderobeTheme(mode: Int, content: @Composable () -> Unit) {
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
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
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
            if (manual) updateMessage = if (info == null) "Tu as déjà la dernière version ✔" else null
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
            updateMessage = "Autorise d'abord l'installation depuis Garde-robe, puis reviens appuyer sur « Mettre à jour »."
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
        val ids = o.slots().map { it.second.id }.toSet()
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
    val icons = listOf("👕", "🧺", "⚙️")

    LaunchedEffect(Unit) { app.checkUpdate(false) }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                labels.forEachIndexed { i, label ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Text(icons[i]) },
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
