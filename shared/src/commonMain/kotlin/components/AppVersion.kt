package components

import androidx.compose.runtime.Composable

/** The version of the installed app, e.g. "1.7.0", or null if the system does not tell. */
@Composable
expect fun rememberAppVersion(): String?
