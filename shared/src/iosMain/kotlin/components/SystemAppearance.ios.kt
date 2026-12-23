package components

import androidx.compose.runtime.Composable

/** iOS always draws the app behind the system bars. */
@Composable
actual fun SystemAppearance(isDark: Boolean) = Unit
