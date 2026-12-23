package components

import androidx.compose.runtime.Composable

/** Returns a check whether loading much may cost the user money at that moment, as with mobile data. */
@Composable
expect fun rememberIsMetered(): () -> Boolean
