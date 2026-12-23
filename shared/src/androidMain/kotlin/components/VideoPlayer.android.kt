package components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** YouTube refuses to play without the address of the page or app around the player. */
private const val APP_ADDRESS = "https://com.psnp.app"

actual val canPlayVideos = true

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun VideoPlayer(videoId: String, onOpenLink: (String) -> Unit, modifier: Modifier) {
    AndroidView(
        factory = { context ->
            PausingWebView(context).apply {
                setBackgroundColor(Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // The tap on the preview picture was the wish to play.
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        if (request.isForMainFrame) onOpenLink(request.url.toString())
                        return request.isForMainFrame
                    }
                }
                loadDataWithBaseURL(APP_ADDRESS, playerPage(videoId), "text/html", "UTF-8", null)
            }
        },
        onRelease = WebView::destroy,
        modifier = modifier
    )
}

private fun playerPage(videoId: String): String {
    val url = "https://www.youtube-nocookie.com/embed/${Uri.encode(videoId)}?autoplay=1&playsinline=1"
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width"></head>
        <body style="margin:0;background:#000"><iframe src="$url" allow="autoplay; encrypted-media"
        referrerpolicy="strict-origin-when-cross-origin"
        style="position:fixed;width:100%;height:100%;border:0"></iframe></body></html>"""
}

/** Stops the sound when the app is left. */
private class PausingWebView(context: Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == View.VISIBLE) onResume() else onPause()
    }
}
