package components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** False where videos can only be opened in YouTube. */
expect val canPlayVideos: Boolean

/** Plays a YouTube video right away. [onOpenLink] gets the links inside of the player. */
@Composable
expect fun VideoPlayer(videoId: String, onOpenLink: (String) -> Unit, modifier: Modifier)
