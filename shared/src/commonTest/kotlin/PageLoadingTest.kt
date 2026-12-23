import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import repository.GameRepository
import repository.GuideRepository
import repository.PageError

/** What a screen gets when a page cannot be shown. All HTML here is made up. */
class PageLoadingTest {

    private fun site(vararg pages: Pair<String, String>, status: HttpStatusCode = HttpStatusCode.OK) =
        HttpClient(MockEngine { request -> respond(pages.toMap()[request.url.encodedPath] ?: "", status) })

    private val offline = HttpClient(MockEngine { throw IllegalStateException("no route to host") })

    @Test
    fun loadsTheProfileOfTheSignedInUser() = runTest {
        val client = site(
            "/" to """<a class="dropdown-toggle" href="/farmer_1">farmer_1</a>""",
            "/farmer_1" to """<ul class="profile-bar"><li class="level">42</li></ul>"""
        )
        val profile = ProfileRepository(client).fetchProfileOverview()
        assertEquals("farmer_1", profile.psnId)
        assertEquals(listOf("Level: 42"), profile.barStats)
    }

    @Test
    fun reportsAnExpiredSession() = runTest {
        val client = site("/" to """<a class="signin button" href="/login">Log In</a>""")
        assertFailsWith<PageError.SignedOut> { ProfileRepository(client).fetchProfileOverview() }
    }

    @Test
    fun anUnknownFrontPageIsNotAnExpiredSession() = runTest {
        val client = site("/" to "<p>Down for maintenance</p>")
        assertFailsWith<PageError.Unreadable> { ProfileRepository(client).fetchProfileOverview() }
    }

    @Test
    fun reportsTheHttpStatus() = runTest {
        val blocked = site("/guide/1" to "<title>Just a moment</title>", status = HttpStatusCode.Forbidden)
        val error = assertFailsWith<PageError.HttpStatus> {
            GuideRepository.fetchGuide("https://psnprofiles.com/guide/1", blocked)
        }
        assertEquals(403, error.code)
    }

    @Test
    fun reportsAFailedConnection() = runTest {
        assertFailsWith<PageError.Offline> { GameRepository.fetchGame("/trophies/1", offline) }
    }

    @Test
    fun reportsPagesWithoutTheExpectedContent() = runTest {
        val client = site("/trophies/1" to "<p>hi</p>", "/guide/1" to "<title>hi</title>")
        assertFailsWith<PageError.Unreadable> { GameRepository.fetchGame("/trophies/1", client) }
        assertFailsWith<PageError.Unreadable> {
            GuideRepository.fetchGuide("https://psnprofiles.com/guide/1", client)
        }
    }
}
