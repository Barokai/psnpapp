package components

import androidx.compose.runtime.Composable

/** Opens the page of the system where the user allows links to open in this app, or null if there is none. */
@Composable
expect fun rememberLinkSettings(): (() -> Unit)?
