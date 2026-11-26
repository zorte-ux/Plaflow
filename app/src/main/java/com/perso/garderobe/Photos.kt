package com.perso.garderobe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/** Photos des vêtements : copiées (et réduites) dans le stockage interne de l'appli. */
object PhotoStore {

    private fun file(ctx: Context, id: String): File =
        File(File(ctx.filesDir, "photos"), "$id.jpg")

    fun delete(ctx: Context, id: String) {
        try {
            file(ctx, id).delete()
        } catch (e: Exception) {
            // rien à faire
        }
    }

    fun load(ctx: Context, id: String): ImageBitmap? {
        return try {
            val f = file(ctx, id)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        } catch (e: Exception) {
            null
        }
    }

    /** Copie la photo choisie, corrige son orientation et la réduit à 800 px max. */
    fun save(ctx: Context, id: String, uri: Uri): Boolean {
        return try {
            val resolver = ctx.contentResolver

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp: Bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return false

            val orientation = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (e: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            val rotation = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (rotation != 0f) {
                val m = Matrix()
                m.postRotate(rotation)
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }

            val longest = max(bmp.width, bmp.height)
            if (longest > 800) {
                val scale = 800f / longest
                bmp = Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).roundToInt(),
                    (bmp.height * scale).roundToInt(),
                    true
                )
            }

            val out = file(ctx, id)
            out.parentFile?.mkdirs()
            FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            true
        } catch (e: Exception) {
            false
        }
    }
}
