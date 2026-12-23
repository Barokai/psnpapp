package components

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** YouTube refuses to play without the address of the page or app around the player. */
private const val APP_ADDRESS = "https://com.psnp.app"

actual val canPlayVideos = true

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun VideoPlayer(videoId: String, onOpenLink: (String) -> Unit, modifier: Modifier) {
    var fullscreen by remember { mutableStateOf<Fullscreen?>(null) }
    AndroidView(
        factory = { context ->
            PausingWebView(context).apply {
                setBackgroundColor(Color.Black.toArgb())
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // The tap on the preview picture was the wish to play.
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                        fullscreen = Fullscreen(view, callback::onCustomViewHidden)
                    }

                    override fun onHideCustomView() {
                        fullscreen = null
                    }
                }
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
    fullscreen?.let { FullscreenVideo(it) }
}

private class Fullscreen(val video: View, val close: () -> Unit)

@Composable
private fun FullscreenVideo(fullscreen: Fullscreen) {
    Dialog(
        onDismissRequest = fullscreen.close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        AndroidView(
            factory = { fullscreen.video },
            modifier = Modifier.fillMaxSize().background(Color.Black)
        )
    }
}

private fun playerPage(videoId: String): String {
    val url = "https://www.youtube-nocookie.com/embed/${Uri.encode(videoId)}?autoplay=1&playsinline=1"
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width"></head>
        <body style="margin:0;background:#000"><iframe src="$url" allow="autoplay; encrypted-media; fullscreen" allowfullscreen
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
