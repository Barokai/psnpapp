import platform.Foundation.NSDate
import platform.Foundation.NSHTTPCookie
import platform.Foundation.distantPast
import platform.WebKit.WKWebsiteDataStore
import platform.WebKit.WKWebsiteDataTypeCookies

private const val SITE = "psnprofiles.com"

/** The cookies of PSNProfiles in the web views of the app, which outlive a single view. */
object WebCookies {
    private val store get() = WKWebsiteDataStore.defaultDataStore().httpCookieStore

    /** Gives them in the form of a request header. */
    fun read(onResult: (String) -> Unit) = readAll { cookies ->
        onResult(cookies.joinToString("; ") { "${it.name}=${it.value}" })
    }

    private fun readAll(onResult: (List<NSHTTPCookie>) -> Unit) = store.getAllCookies { cookies ->
        onResult(cookies.orEmpty().filterIsInstance<NSHTTPCookie>().filter { it.domain.removePrefix(".") == SITE })
    }
}

actual fun clearWebCookies() = WKWebsiteDataStore.defaultDataStore()
    .removeDataOfTypes(setOf(WKWebsiteDataTypeCookies), NSDate.distantPast) {}
