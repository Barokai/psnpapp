package components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

actual val canPlayVideos = false

@Composable
actual fun VideoPlayer(videoId: String, onOpenLink: (String) -> Unit, modifier: Modifier) {
}
