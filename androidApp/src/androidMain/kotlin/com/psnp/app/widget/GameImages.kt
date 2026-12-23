package com.psnp.app.widget

import ProfileSnapshot
import SnapshotGame
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import loadImage

/** Widgets can only be given at most this many pixels per side, or Android refuses the update. */
private const val MAX_SIZE = 160

/** The pictures of the games in the widget, kept in the cache folder until other games take their place. */
internal object GameImages {
    private fun folder(context: Context) = File(context.cacheDir, "widget")

    private fun file(context: Context, game: SnapshotGame) =
        File(folder(context), game.imageUrl.hashCode().toUInt().toString(16))

    suspend fun load(context: Context, snapshot: ProfileSnapshot?) = coroutineScope {
        val games = snapshot?.games.orEmpty()
        val files = games.map { file(context, it) }.toSet()
        folder(context).mkdirs()
        folder(context).listFiles()?.filter { it !in files }?.forEach { it.delete() }
        games.filter { it.imageUrl.startsWith("https://") && !file(context, it).exists() }.map { game ->
            async {
                val bytes = loadImage(game.imageUrl) ?: return@async
                // A half-written file must not count as loaded.
                val part = File(context.cacheDir, "widget-${file(context, game).name}")
                part.writeBytes(bytes)
                part.renameTo(file(context, game))
            }
        }.awaitAll()
    }

    fun read(context: Context, game: SnapshotGame): Bitmap? {
        val path = file(context, game).path
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        val size = maxOf(options.outWidth, options.outHeight)
        if (size <= 0) return null
        var sample = 1
        while (size / sample > MAX_SIZE) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
