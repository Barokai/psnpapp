package repository

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Why a PSNProfiles page could not be shown. */
sealed class PageError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Offline(cause: Throwable) : PageError("Request failed", cause)
    class HttpStatus(val code: Int) : PageError("HTTP $code")
    class SignedOut : PageError("Signed out")

    /** The page loaded, but does not contain what the app looks for. */
    class Unreadable : PageError("Unexpected page content")
}

/** Loads [url] and runs [parse] on its HTML, off the main thread. Throws [PageError]. */
suspend fun <T> loadPage(client: HttpClient, url: String, parse: (String) -> T): T = loadPage(client, url, {}, parse)

/** The same for a [request] with a method, headers or content of its own. */
suspend fun <T> loadPage(
    client: HttpClient,
    url: String,
    request: HttpRequestBuilder.() -> Unit,
    parse: (String) -> T
): T = withContext(Dispatchers.Default) {
    val (status, html) = try {
        val response = client.request(url, request)
        response.status to response.bodyAsText()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw PageError.Offline(e)
    }
    if (!status.isSuccess()) throw PageError.HttpStatus(status.value)
    parse(html)
}
