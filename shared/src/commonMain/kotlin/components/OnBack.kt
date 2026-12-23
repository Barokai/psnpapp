package components

import androidx.compose.runtime.Composable

/** Handles the system's back button or gesture while [enabled]. */
@Composable
expect fun OnBack(enabled: Boolean, action: () -> Unit)
