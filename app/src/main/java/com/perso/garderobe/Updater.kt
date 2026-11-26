package com.perso.garderobe

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Mise à jour automatique : lit version.json, télécharge l'APK, lance l'installation. */
object Updater {

    // À MODIFIER : ton pseudo GitHub et le nom du dépôt
    const val VERSION_URL =
        "https://github.com/TON_PSEUDO/TON_DEPOT/releases/latest/download/version.json"

    data class Info(val code: Long, val name: String, val apkUrl: String, val notes: String)

    fun installedCode(ctx: Context): Long =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.instanceFollowRedirects = true
        if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
        return c
    }

    /** Renvoie les infos de la nouvelle version, ou null si l'appli est à jour. */
    suspend fun check(ctx: Context): Info? = withContext(Dispatchers.IO) {
        val c = open(VERSION_URL)
        val text = try {
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
        val j = JSONObject(text)
        val info = Info(
            code = j.getLong("versionCode"),
            name = j.optString("versionName", ""),
            apkUrl = j.getString("apkUrl"),
            notes = j.optString("notes", "")
        )
        if (info.code > installedCode(ctx)) info else null
    }

    suspend fun download(ctx: Context, url: String, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val out = File(dir, "update.apk")
            val c = open(url)
            try {
                val total = c.contentLengthLong
                c.inputStream.use { input ->
                    out.outputStream().use { o ->
                        val buf = ByteArray(32 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            o.write(buf, 0, n)
                            done += n
                            if (total > 0) onProgress(done.toFloat() / total)
                        }
                    }
                }
            } finally {
                c.disconnect()
            }
            out
        }

    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    /** Ouvre l'écran Android « Installer des applis inconnues » pour cette appli. */
    fun askInstallPermission(ctx: Context) {
        ctx.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apk)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/** À appeler une fois dans Root : vérifie au lancement et propose la mise à jour. */
@Composable
fun UpdateChecker() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<Updater.Info?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        info = try {
            Updater.check(ctx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // pas de réseau : on ignore en silence
        }
    }

    val i = info ?: return
    AlertDialog(
        onDismissRequest = { if (progress == null) info = null },
        title = { Text("Mise à jour ${i.name} disponible") },
        text = {
            Column {
                Text(if (i.notes.isBlank()) "Une nouvelle version est prête." else i.notes)
                progress?.let { LinearProgressIndicator(progress = { it }) }
                error?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = progress == null,
                onClick = {
                    if (!Updater.canInstall(ctx)) {
                        error = "Autorise l'installation, puis reviens et appuie à nouveau."
                        Updater.askInstallPermission(ctx)
                        return@TextButton
                    }
                    error = null
                    progress = 0f
                    scope.launch {
                        try {
                            val f = Updater.download(ctx, i.apkUrl) { progress = it }
                            Updater.install(ctx, f)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = "Échec : ${e.message}"
                        } finally {
                            progress = null
                        }
                    }
                }
            ) { Text("Installer") }
        },
        dismissButton = {
            TextButton(enabled = progress == null, onClick = { info = null }) { Text("Plus tard") }
        }
    )
}
