import android.webkit.CookieManager

actual fun clearWebCookies() {
    CookieManager.getInstance().run {
        removeAllCookies(null)
        flush()
    }
}
