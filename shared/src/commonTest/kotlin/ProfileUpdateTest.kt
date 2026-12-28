import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import repository.PageError

/** Updating the profile, the way the website does it. The answers have its shape, but the words are made up. */
class ProfileUpdateTest {
    private val frontPage = """<meta name="csrf-token" content="t0ken">
        <a class="dropdown-toggle" href="/farmer_1">farmer_1</a>"""

    private fun box(kind: String, title: String, text: String) =
        """<span id="update"><center><span class="$kind">$title</span><br />$text<br />
        <a href="#">Get cards</a> <bullet>•</bullet> <a href="/farmer_1">Go to profile</a></center></span>
        <script>window.clearInterval(x);</script>"""

    private val queued = box("success", "In Queue", "farmer_1 has been added to the queue")
    private val working =
        """<span id="update"><div class="loading"><img src="/x.svg" /></div><br>Counting Trophies</span>"""
    private val updated = box("success", "Updated", "farmer_1 has been updated")

    private fun json(html: String) =
        """{"success":true,"status":"x","html":"${html.replace("\"", "\\\"").replace("\n", "\\n")}"}"""

    private val requests = mutableListOf<HttpRequestData>()

    /** Answers the update with [first] and each question for its status with the next of [later]. */
    private fun site(first: String, vararg later: String, front: String = frontPage) = ProfileRepository(
        HttpClient(
            MockEngine { request ->
                requests += request
                val asked = requests.count { it.url.encodedPath == "/xhr/update/status" }
                when (request.url.encodedPath) {
                    "/" -> respond(front)
                    "/xhr/update" -> respond(first)
                    "/xhr/update/status" -> respond(json(later[minOf(asked, later.size) - 1]))
                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
        )
    )

    @Test
    fun waitsUntilTheSiteHasUpdatedTheProfile() = runTest {
        val seen = mutableListOf<String>()
        assertEquals(UpdateStatus.Done, site(queued, queued, working, updated).updateProfile { seen += it })
        assertEquals(listOf("In Queue", "In Queue", "Counting Trophies"), seen)
        assertEquals("farmer_1", requests.last().url.parameters["user"])
    }

    @Test
    fun asksForTheSignedInUserWithTheTokenOfThePage() = runTest {
        site(updated).updateProfile {}
        val update = requests.single { it.url.encodedPath == "/xhr/update" }
        assertEquals(HttpMethod.Post, update.method)
        assertEquals("t0ken", update.headers["X-CSRF-TOKEN"])
        assertEquals("psnId=farmer_1&g-recaptcha-response=", update.body.toByteArray().decodeToString())
    }

    @Test
    fun passesOnWhyTheSiteRefuses() = runTest {
        val refused = box("error", "Error", "Only once a minute<br />Try again in 12 seconds")
        assertEquals(
            UpdateStatus.Refused("Only once a minute. Try again in 12 seconds"),
            site(refused, updated).updateProfile {}
        )
        assertEquals(0, requests.count { it.url.encodedPath == "/xhr/update/status" })
    }

    @Test
    fun stopsAskingWhenTheQueueIsLong() = runTest {
        assertEquals(UpdateStatus.Waiting("In Queue"), site(queued, queued).updateProfile {})
        assertEquals(30, requests.count { it.url.encodedPath == "/xhr/update/status" })
    }

    @Test
    fun reportsAnswersItCannotRead() = runTest {
        assertFailsWith<PageError.Unreadable> { site("<p>hi</p>").updateProfile {} }
        assertFailsWith<PageError.Unreadable> {
            site(updated, front = """<a class="dropdown-toggle" href="/farmer_1">farmer_1</a>""").updateProfile {}
        }
    }

    @Test
    fun reportsAnExpiredSession() = runTest {
        assertFailsWith<PageError.SignedOut> {
            site(updated, front = """<a href="/login">Log In</a>""").updateProfile {}
        }
    }
}
