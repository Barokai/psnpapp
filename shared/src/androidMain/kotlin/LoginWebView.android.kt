import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun LoginWebView(onCookiesReceived: (String) -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#1a1a1a"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                AppSettings.userAgent = settings.userAgentString

                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        if (url.trimEnd('/') == "https://psnprofiles.com" || url == "https://psnprofiles.com/") {
                            // After success, it redirects to the front page
                            view.visibility = android.view.View.INVISIBLE
                        }
                    }

                    override fun onPageCommitVisible(view: WebView, url: String) {
                        super.onPageCommitVisible(view, url)
                        // Pages without a background of their own (Cloudflare's check) expect white, like in a browser.
                        view.setBackgroundColor(android.graphics.Color.WHITE)
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        super.onPageFinished(view, url)

                        view.evaluateJavascript(CONTINUE_LOGIN_SCRIPT, null)

                        val cookies = CookieManager.getInstance().getCookie(url)
                        if (cookies != null && hasSignedIn(url, cookies)) {
                            onCookiesReceived(cookies)
                        }
                    }
                }
                loadUrl(LOGIN_URL)
            }
        }
    )
}
