import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import components.AppTheme
import io.kamel.core.config.KamelConfig
import io.kamel.core.config.takeFrom
import io.kamel.image.config.LocalKamelConfig
import repository.savedGuides
import screens.LoginScreen
import screens.ProfileScreen

@Composable
fun App() {
    AppTheme {
        val defaultConfig = LocalKamelConfig.current
        val pictureConfig = remember(defaultConfig) {
            KamelConfig {
                takeFrom(defaultConfig)
                fetcher(SavedPictureFetcher(savedGuides)) // The library asks the last one first.
            }
        }
        val initialScreens = remember {
            if (Session.isStored) listOfNotNull(ProfileScreen(), ScreenRequest.pending) else listOf(LoginScreen())
        }
        Navigator(initialScreens) { navigator ->
            val request = ScreenRequest.pending
            LaunchedEffect(request) {
                if (request == null) return@LaunchedEffect
                if (Session.isStored && navigator.lastItem.key != request.key) {
                    navigator.popUntilRoot()
                    navigator.push(request)
                }
                ScreenRequest.pending = null
            }
            CompositionLocalProvider(LocalKamelConfig provides pictureConfig) { CurrentScreen() }
        }
    }
}
