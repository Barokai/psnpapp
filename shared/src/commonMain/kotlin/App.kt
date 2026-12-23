import androidx.compose.runtime.Composable
import cafe.adriel.voyager.navigator.Navigator
import components.AppTheme
import screens.LoginScreen
import screens.ProfileScreen

@Composable
fun App() {
    AppTheme {
        val initialScreen = if (Session.isStored) ProfileScreen() else LoginScreen()
        Navigator(initialScreen)
    }
}

expect fun getPlatformName(): String
