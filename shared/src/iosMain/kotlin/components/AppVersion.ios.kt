package components

import androidx.compose.runtime.Composable
import platform.Foundation.NSBundle

@Composable
actual fun rememberAppVersion(): String? =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
