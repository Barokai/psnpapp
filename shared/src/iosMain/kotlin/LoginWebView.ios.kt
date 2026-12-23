import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest

@Composable
actual fun LoginWebView(onCookiesReceived: (String) -> Unit) {
    var isDone by remember { mutableStateOf(false) }
    WebPage(
        load = { it.loadRequest(NSURLRequest(NSURL(string = LOGIN_URL))) },
        modifier = Modifier.fillMaxSize(),
        onLoaded = { page, url ->
            page.evaluateJavaScript(CONTINUE_LOGIN_SCRIPT, null)
            page.evaluateJavaScript("navigator.userAgent") { userAgent, _ ->
                (userAgent as? String)?.let { AppSettings.userAgent = it }
                WebCookies.read { cookies ->
                    if (!isDone && hasSignedIn(url, cookies)) {
                        isDone = true
                        onCookiesReceived(cookies)
                    }
                }
            }
        }
    )
}
