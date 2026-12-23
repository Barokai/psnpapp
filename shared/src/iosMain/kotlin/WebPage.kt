import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKNavigationTypeLinkActivated
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject

/**
 * Shows a web page, which [load] starts. [onLoaded] is called after every page with its address.
 * If there is an [onLink], it gets the links that are tapped, instead of the web view.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
fun WebPage(
    load: (WKWebView) -> Unit,
    modifier: Modifier = Modifier,
    onLoaded: (WKWebView, String) -> Unit = { _, _ -> },
    onLink: ((String) -> Unit)? = null,
    onRelease: (WKWebView) -> Unit = {},
    configure: WKWebViewConfiguration.() -> Unit = {}
) {
    // The web view itself does not keep its delegate.
    val delegate = remember { PageDelegate(onLoaded, onLink) }
    UIKitView(
        factory = {
            WKWebView(CGRectZero.readValue(), WKWebViewConfiguration().apply(configure)).apply {
                navigationDelegate = delegate
                load(this)
            }
        },
        modifier = modifier,
        onRelease = {
            it.navigationDelegate = null
            it.stopLoading()
            onRelease(it)
        }
    )
}

private class PageDelegate(private val onLoaded: (WKWebView, String) -> Unit, private val onLink: ((String) -> Unit)?) :
    NSObject(),
    WKNavigationDelegateProtocol {
    override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
        onLoaded(webView, webView.URL?.absoluteString ?: return)
    }

    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit
    ) {
        val frame = decidePolicyForNavigationAction.targetFrame
        val isLink = decidePolicyForNavigationAction.navigationType == WKNavigationTypeLinkActivated
        val address = decidePolicyForNavigationAction.request.URL?.absoluteString
        // Without a frame, the page wants to open a new window.
        val opensPage = frame == null || (frame.mainFrame && isLink)
        if (onLink != null && opensPage && address != null) {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            onLink(address)
        } else {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
        }
    }
}
