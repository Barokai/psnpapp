import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView

class WebAppInterface(private val onFinished: () -> Unit) {
    @android.webkit.JavascriptInterface
    fun success() {
        onFinished()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun UpdateProfileWebView(onFinished: () -> Unit) {
    AndroidView(factory = { context ->
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true

            // Register bridge to receive AJAX update success messages
            addJavascriptInterface(
                WebAppInterface {
                    post { onFinished() }
                },
                "AndroidBridge"
            )

            // Sync current in-memory Ktor cookies to CookieManager, though usually they already exist from LoginWebView
            AppSettings.sessionCookies?.let {
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                // Split multi-cookies if necessary, but typically the standard setCookie is domain-based natively.
                cookieManager.setCookie("https://psnprofiles.com", it)
            }

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)

                    view.evaluateJavascript(UPDATE_SCRIPT, null)

                    if (hasLeftUpdate(url)) {
                        onFinished()
                    }
                }
            }
            loadUrl(UPDATE_URL)
        }
    })
}
