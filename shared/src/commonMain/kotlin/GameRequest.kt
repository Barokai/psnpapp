import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import screens.GameTrophiesScreen

private val gamePage = Regex("""/trophies/[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)?""")

/** Whether [href] is the site-relative address of a game. Other apps could send anything else. */
fun isGamePage(href: String): Boolean = gamePage.matches(href)

/** The game a widget asked the app to open. */
object GameRequest {
    internal var pending by mutableStateOf<GameTrophiesScreen?>(null)

    fun open(title: String, href: String) {
        if (isGamePage(href)) pending = GameTrophiesScreen(title, href)
    }
}
