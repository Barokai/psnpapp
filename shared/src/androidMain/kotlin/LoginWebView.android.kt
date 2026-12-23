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

                        view.evaluateJavascript(
                            """
                        (function() {
                            var buttons = document.querySelectorAll('button, a, input[type="submit"], input[type="button"], div.button');
                            var targetBtn = null;
                            for (var i = 0; i < buttons.length; i++) {
                                var text = (buttons[i].innerText || buttons[i].value || '').trim();
                                if (text.toLowerCase().includes('continue as ')) {
                                    targetBtn = buttons[i];
                                    break;
                                }
                            }
                            
                            if (targetBtn) {
                                targetBtn.style.transition = "all 0.3s ease";
                                targetBtn.style.backgroundColor = "#ff9800"; // Visual indicator
                                var countdown = 3;
                                function updateText() {
                                    if (countdown > 0) {
                                        var newStr = "Auto Login in " + countdown + "...";
                                        if (targetBtn.tagName.toLowerCase() === 'input') {
                                            targetBtn.value = newStr;
                                        } else {
                                            targetBtn.innerText = newStr;
                                        }
                                        countdown--;
                                        setTimeout(updateText, 1000);
                                    } else {
                                        targetBtn.click();
                                    }
                                }
                                updateText();
                            }
                        })();
                            """.trimIndent(),
                            null
                        )

                        val cookies = CookieManager.getInstance().getCookie(url)
                        // A cookie on /login itself proves nothing: it can be left over from an expired session,
                        // and Cloudflare shows its check there. A successful login leads to another page.
                        val hasLeftLogin = !url.startsWith("https://psnprofiles.com/login")
                        if (hasLeftLogin && cookies != null && cookies.contains("psnprofiles_session")) {
                            onCookiesReceived(cookies)
                        }
                    }
                }
                loadUrl("https://psnprofiles.com/login")
            }
        }
    )
}
