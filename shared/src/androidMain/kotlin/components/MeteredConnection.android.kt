package components

import android.net.ConnectivityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberIsMetered(): () -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        { context.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered }
    }
}
