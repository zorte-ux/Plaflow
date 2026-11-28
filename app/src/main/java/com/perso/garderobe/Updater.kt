package com.perso.garderobe

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Une nouvelle version trouvée sur GitHub. */
data class UpdateInfo(
    val versionCode: Long,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long
)

/**
 * Mise à jour depuis GitHub (onglet "Releases" du dépôt).
 * À chaque envoi de code, GitHub Actions compile l'APK et le publie dans une release
 * dont le nom est "v<numéro de build>". L'appli compare ce numéro à celui installé,
 * télécharge l'APK et lance l'installation.
 */
object Updater {

    /** Dépôt GitHub "pseudo/nom" : rempli automatiquement au build (voir build.gradle.kts). */
    val REPO: String get() = BuildConfig.UPDATE_REPO

    fun installedVersion(ctx: Context): Long =
        PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))

    /** Retourne la nouvelle version, ou null si l'appli est déjà à jour. Lève une erreur si réseau/GitHub KO. */
    suspend fun check(ctx: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        val conn = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "Garderobe-App")
            val code = conn.responseCode
            if (code == 404) error("aucune version publiée sur $REPO (dépôt privé ou pas encore de release)")
            if (code !in 200..299) error("GitHub a répondu $code")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            val number = Regex("\\d+").find(tag)?.value?.toLongOrNull() ?: error("numéro de version illisible ($tag)")
            if (number <= installedVersion(ctx)) return@withContext null

            val assets = json.optJSONArray("assets")
            var apk: JSONObject? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk")) {
                        apk = a
                        break
                    }
                }
            }
            val found = apk ?: error("la version $tag ne contient pas d'APK")
            UpdateInfo(
                versionCode = number,
                notes = json.optString("body", "").trim(),
                apkUrl = found.getString("browser_download_url"),
                sizeBytes = found.optLong("size", 0L)
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Télécharge l'APK dans le cache. [onProgress] reçoit une valeur de 0 à 1. */
    suspend fun download(ctx: Context, info: UpdateInfo, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "Garderobe-${info.versionCode}.apk")
            val conn = URL(info.apkUrl).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 15_000
                conn.readTimeout = 30_000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "Garderobe-App")
                if (conn.responseCode !in 200..299) error("téléchargement impossible (HTTP ${conn.responseCode})")
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
                conn.inputStream.use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        var lastPct = -1
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            currentCoroutineContext().ensureActive()
                            if (total > 0) {
                                val pct = (done * 100 / total).toInt()
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct / 100f)
                                }
                            }
                        }
                    }
                }
                if (total > 0 && file.length() != total) error("téléchargement incomplet")
            } finally {
                conn.disconnect()
            }
            file
        }

    /** Android demande une autorisation "installer des applis inconnues" pour Garde-robe. */
    fun canInstall(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

    fun openInstallSettings(ctx: Context) {
        val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }

    fun install(ctx: Context, file: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}
