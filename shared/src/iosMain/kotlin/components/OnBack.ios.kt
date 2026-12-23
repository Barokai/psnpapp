package components

import androidx.compose.runtime.Composable

/** iOS has no system-wide back button; the screens have their own buttons. */
@Composable
actual fun OnBack(enabled: Boolean, action: () -> Unit) = Unit
