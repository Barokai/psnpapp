import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestPipeline
import io.ktor.client.request.header
import io.ktor.client.statement.HttpReceivePipeline
import io.ktor.client.statement.request
import io.ktor.http.Cookie
import io.ktor.http.HttpHeaders
import io.ktor.http.setCookie
import io.ktor.util.date.GMTDate

object NetworkClient {
    val client: HttpClient by lazy {
        HttpClient().apply {
            keepCookies(read = { AppSettings.sessionCookies }, store = { AppSettings.sessionCookies = it })
            requestPipeline.intercept(HttpRequestPipeline.State) {
                AppSettings.userAgent?.let { ua ->
                    context.header(HttpHeaders.UserAgent, ua)
                }
            }
        }
    }
}

/**
 * Sends the stored cookies and stores the ones that the site renews, like a browser. Otherwise the site starts another
 * session with every page and refuses forms, because their token belongs to the session of the page before.
 */
internal fun HttpClient.keepCookies(read: () -> String?, store: (String) -> Unit) {
    requestPipeline.intercept(HttpRequestPipeline.State) {
        read()?.let { context.header(HttpHeaders.Cookie, it) }
    }
    receivePipeline.intercept(HttpReceivePipeline.State) { response ->
        // Nothing is stored after signing out, even if a page was still loading.
        val stored = read()
        if (stored != null && response.request.url.host == "psnprofiles.com") {
            val renewed = response.setCookie()
            if (renewed.isNotEmpty()) store(stored.withCookies(renewed))
        }
    }
}

/** This request header after the site has set, replaced or deleted some of its cookies. */
private fun String.withCookies(changes: List<Cookie>): String {
    val cookies = split("; ").filter { "=" in it }.associateTo(LinkedHashMap()) {
        it.substringBefore("=") to it.substringAfter("=")
    }
    for (cookie in changes) {
        val isDeleted = cookie.maxAge?.let { it <= 0 } ?: cookie.expires?.let { it < GMTDate() } ?: false
        if (isDeleted) cookies.remove(cookie.name) else cookies[cookie.name] = cookie.value
    }
    return cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
}
