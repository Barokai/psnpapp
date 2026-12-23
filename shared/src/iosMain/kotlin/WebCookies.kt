import platform.Foundation.NSDate
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieDomain
import platform.Foundation.NSHTTPCookieName
import platform.Foundation.NSHTTPCookiePath
import platform.Foundation.NSHTTPCookieSecure
import platform.Foundation.NSHTTPCookieValue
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

    /** Adds what is missing from [header], because some cookies only last until the app is closed. */
    fun restore(header: String, onDone: () -> Unit) = readAll { cookies ->
        val names = cookies.map { it.name }
        val missing = header.split("; ").filter { "=" in it && it.substringBefore("=") !in names }.mapNotNull(::cookie)
        fun setFrom(index: Int) {
            if (index == missing.size) onDone() else store.setCookie(missing[index]) { setFrom(index + 1) }
        }
        setFrom(0)
    }

    private fun cookie(pair: String) = NSHTTPCookie.cookieWithProperties(
        mapOf(
            NSHTTPCookieName to pair.substringBefore("="),
            NSHTTPCookieValue to pair.substringAfter("="),
            NSHTTPCookieDomain to SITE,
            NSHTTPCookiePath to "/",
            NSHTTPCookieSecure to "TRUE"
        )
    )

    private fun readAll(onResult: (List<NSHTTPCookie>) -> Unit) = store.getAllCookies { cookies ->
        onResult(cookies.orEmpty().filterIsInstance<NSHTTPCookie>().filter { it.domain.removePrefix(".") == SITE })
    }
}

actual fun clearWebCookies() = WKWebsiteDataStore.defaultDataStore()
    .removeDataOfTypes(setOf(WKWebsiteDataTypeCookies), NSDate.distantPast) {}
