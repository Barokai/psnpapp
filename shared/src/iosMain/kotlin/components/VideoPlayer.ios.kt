package components

import WebPage
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import platform.Foundation.NSURL
import platform.WebKit.WKAudiovisualMediaTypeNone

actual val canPlayVideos = true

@Composable
actual fun VideoPlayer(videoId: String, onOpenLink: (String) -> Unit, modifier: Modifier) {
    WebPage(
        load = { it.loadHTMLString(playerPage(videoId), NSURL(string = APP_ADDRESS)) },
        modifier = modifier,
        onLink = onOpenLink,
        // Without the page, nothing goes on playing.
        onRelease = { it.loadHTMLString("", null) },
        configure = {
            allowsInlineMediaPlayback = true
            // The tap on the preview picture was the wish to play.
            mediaTypesRequiringUserActionForPlayback = WKAudiovisualMediaTypeNone
        }
    )
}
