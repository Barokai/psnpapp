import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.headers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The site renews its cookies now and then, and expects to get the new ones back. */
class SessionCookiesTest {
    private var stored: String? = "remember=me; session=old"
    private val received = mutableListOf<String?>()

    private fun site(vararg newCookies: String) = HttpClient(
        MockEngine { request ->
            received += request.headers[HttpHeaders.Cookie]
            respond("", headers = headers { newCookies.forEach { append(HttpHeaders.SetCookie, it) } })
        }
    ).apply { keepCookies(read = { stored }, store = { stored = it }) }

    @Test
    fun sendsRenewedCookiesFromThenOn() = runTest {
        val client = site("session=new%3D; expires=Fri, 01 Jan 2100 00:00:00 GMT; path=/; httponly", "token=t")
        repeat(2) { client.get("https://psnprofiles.com/") }
        assertEquals(listOf<String?>("remember=me; session=old", "remember=me; session=new%3D; token=t"), received)
    }

    @Test
    fun dropsCookiesTheSiteDeletes() = runTest {
        site("session=x; Max-Age=0; path=/").get("https://psnprofiles.com/")
        assertEquals("remember=me", stored)
    }

    @Test
    fun ignoresCookiesOfOtherSites() = runTest {
        site("session=x").get("https://example.com/")
        assertEquals("remember=me; session=old", stored)
    }

    @Test
    fun staysSignedOut() = runTest {
        stored = null
        site("session=x").get("https://psnprofiles.com/")
        assertEquals(null, stored)
    }

    @Test
    fun dropsCookiesThatHaveExpired() = runTest {
        site("session=x; expires=Thu, 01 Jan 2015 00:00:00 GMT; path=/").get("https://psnprofiles.com/")
        assertEquals("remember=me", stored)
    }
}
