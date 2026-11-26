package com.perso.garderobe

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GarderobeTheme { Root() }
        }
    }
}

/** Thème Material 3 clair/sombre automatique (couleurs dynamiques sur Android 12+). */
@Composable
fun GarderobeTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(ctx)
        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(ctx)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

fun hasLocationPermission(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** État de l'application (garde-robe, météo, tenue proposée). */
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
    private val seen = mutableSetOf<String>()

    init {
        clothes.addAll(storage.loadWardrobe())
    }

    private fun save() = storage.saveWardrobe(clothes.toList())

    fun addOrUpdate(c: Clothing) {
        val i = clothes.indexOfFirst { it.id == c.id }
        if (i >= 0) clothes[i] = c else clothes.add(c)
        save()
    }

    fun remove(c: Clothing) {
        clothes.removeAll { it.id == c.id }
        save()
    }

    fun addSamples() {
        sampleClothes().forEach { clothes.add(it) }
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
            result = OutfitResult.Missing("Météo indisponible : appuie d'abord sur « Actualiser la météo ».")
            return
        }
        if (!another) seen.clear()
        val style = styleFilter
        val wardrobe = clothes.toList()
        val already = seen.toSet()
        val r = withContext(Dispatchers.Default) { OutfitEngine.suggest(wardrobe, w, style, already) }
        if (r is OutfitResult.Ok) {
            if (r.outfit.signature in seen) seen.clear() // toutes les combinaisons ont été vues
            seen.add(r.outfit.signature)
        }
        result = r
    }
}

@Composable
fun Root() {
    val ctx = LocalContext.current
    val app = remember { AppState(ctx) }
    var tab by remember { mutableIntStateOf(0) }
    val labels = listOf("Tenue", "Garde-robe", "Réglages")
    val icons = listOf("👕", "🧺", "⚙️")

    Scaffold(
        bottomBar = {
            NavigationBar {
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
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> OutfitScreen(app)
                1 -> WardrobeScreen(app)
                else -> SettingsScreen(app)
            }
        }
    }
}
