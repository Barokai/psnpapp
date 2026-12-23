import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import components.AppTheme
import screens.LoginScreen
import screens.ProfileScreen

@Composable
fun App() {
    AppTheme {
        val initialScreens = remember {
            if (Session.isStored) listOfNotNull(ProfileScreen(), GameRequest.pending) else listOf(LoginScreen())
        }
        Navigator(initialScreens) { navigator ->
            val request = GameRequest.pending
            LaunchedEffect(request) {
                if (request == null) return@LaunchedEffect
                if (Session.isStored && navigator.lastItem.key != request.key) {
                    navigator.popUntilRoot()
                    navigator.push(request)
                }
                GameRequest.pending = null
            }
            CurrentScreen()
        }
    }
}

expect fun getPlatformName(): String
