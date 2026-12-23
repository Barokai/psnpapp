package components

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/** Behind light navigation icons on Android 7, which has no dark ones. */
private val scrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

@Composable
actual fun SystemAppearance(isDark: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity
    LaunchedEffect(activity, isDark) {
        activity?.enableEdgeToEdge(
            // The app bar behind it is dark in both themes.
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = if (isDark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, scrim)
            }
        )
    }
}
