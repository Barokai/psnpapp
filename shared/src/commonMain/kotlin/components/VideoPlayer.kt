package components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.ktor.http.encodeURLParameter

/** False where videos can only be opened in YouTube. */
expect val canPlayVideos: Boolean

/** Plays a YouTube video right away. [onOpenLink] gets the links inside of the player. */
@Composable
expect fun VideoPlayer(videoId: String, onOpenLink: (String) -> Unit, modifier: Modifier)

/** YouTube refuses to play without the address of the page or app around the player. */
internal const val APP_ADDRESS = "https://com.psnp.app"

internal fun playerPage(videoId: String): String {
    // rel=0: suggestions only from the same channel, YouTube cannot turn them off. iv_load_policy=3: no annotations.
    val options = "autoplay=1&playsinline=1&rel=0&iv_load_policy=3"
    val url = "https://www.youtube-nocookie.com/embed/${videoId.encodeURLParameter()}?$options"
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width"></head>
        <body style="margin:0;background:#000"><iframe src="$url" allow="autoplay; encrypted-media; fullscreen" allowfullscreen
        referrerpolicy="strict-origin-when-cross-origin"
        style="position:fixed;width:100%;height:100%;border:0"></iframe></body></html>"""
}
