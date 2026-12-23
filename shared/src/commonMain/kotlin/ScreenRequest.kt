import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cafe.adriel.voyager.core.screen.Screen
import repository.savedGuides
import screens.GameTrophiesScreen
import screens.GuideScreen

private val gamePage = Regex("""/trophies/[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)?""")

/** Whether [href] is the site-relative address of a game. Other apps could send anything else. */
fun isGamePage(href: String): Boolean = gamePage.matches(href)

/** The screen that a widget or a link in another app asked for. */
object ScreenRequest {
    internal var pending by mutableStateOf<Screen?>(null)

    fun openGame(title: String, href: String) {
        if (isGamePage(href)) pending = GameTrophiesScreen(title, href)
    }

    fun openLink(link: String) {
        when (val target = siteLink(link)) {
            is SiteLink.Game -> openGame(target.title, target.href)
            is SiteLink.Guide -> pending = GuideScreen(target.url, savedGuides.earnedTrophyNames(target.url))
            null -> Unit
        }
    }
}
