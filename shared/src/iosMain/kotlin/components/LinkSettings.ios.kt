package components

import androidx.compose.runtime.Composable

/** Only the owner of a website can let its links open in an app. */
@Composable
actual fun rememberLinkSettings(): (() -> Unit)? = null
