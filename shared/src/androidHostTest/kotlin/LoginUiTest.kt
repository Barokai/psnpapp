import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import kotlin.test.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** Signing in with a web view that does not load anything: the tests tell it which page is open. */
class LoginUiTest : UiTest() {
    private val received = mutableListOf<String>()
    private lateinit var page: WebView

    private fun View.webView(): WebView? = this as? WebView ?: (this as? ViewGroup)?.let { group ->
        (0 until group.childCount).firstNotNullOfOrNull { group.getChildAt(it).webView() }
    }

    @Before
    fun openLogin() {
        show { LoginWebView(received::add) }
        page = compose.runOnIdle { compose.activity.window.decorView.webView()!! }
    }

    @After
    fun forgetCookies() = clearWebCookies()

    private fun finish(url: String) = compose.runOnIdle {
        val client = shadowOf(page).webViewClient
        client.onPageStarted(page, url, null)
        client.onPageCommitVisible(page, url)
        client.onPageFinished(page, url)
    }

    @Test
    fun startsAtTheLoginPage() = assertEquals(LOGIN_URL, shadowOf(page).lastLoadedUrl)

    @Test
    fun aSessionOnAnotherPageMeansSignedIn() {
        CookieManager.getInstance().setCookie("https://psnprofiles.com", "psnprofiles_session=abc")
        finish(LOGIN_URL)
        assertEquals(emptyList(), received)
        assertEquals(View.VISIBLE, page.visibility)
        finish("https://psnprofiles.com/")
        assertEquals(listOf("psnprofiles_session=abc"), received)
        assertEquals(View.INVISIBLE, page.visibility)
    }

    @Test
    fun withoutASessionTheLoginGoesOn() {
        finish("https://psnprofiles.com/")
        assertEquals(emptyList(), received)
    }
}
