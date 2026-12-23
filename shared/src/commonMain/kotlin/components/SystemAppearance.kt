package components

import androidx.compose.runtime.Composable

/** Lets the app draw behind the system bars, whose icons then fit the app's colours. */
@Composable
expect fun SystemAppearance(isDark: Boolean)
