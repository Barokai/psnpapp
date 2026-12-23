import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.darwin.NSObject

/** The name that [UPDATE_SCRIPT] calls. */
private const val HANDLER = "updated"

@Composable
actual fun UpdateProfileWebView(onFinished: () -> Unit) {
    val handler = remember { UpdateHandler(onFinished) }
    WebPage(
        load = { page ->
            WebCookies.restore(AppSettings.sessionCookies.orEmpty()) {
                page.loadRequest(NSURLRequest(NSURL(string = UPDATE_URL)))
            }
        },
        modifier = Modifier.fillMaxSize(),
        onLoaded = { page, url ->
            page.evaluateJavaScript(UPDATE_SCRIPT, null)
            if (hasLeftUpdate(url)) handler.finish()
        },
        onRelease = { it.configuration.userContentController.removeScriptMessageHandlerForName(HANDLER) },
        configure = { userContentController.addScriptMessageHandler(handler, HANDLER) }
    )
}

/** Finishes only once, although the page reports the update again and again. */
private class UpdateHandler(private val onFinished: () -> Unit) :
    NSObject(),
    WKScriptMessageHandlerProtocol {
    private var isFinished = false

    override fun userContentController(
        userContentController: WKUserContentController,
        didReceiveScriptMessage: WKScriptMessage
    ) = finish()

    fun finish() {
        if (isFinished) return
        isFinished = true
        onFinished()
    }
}
