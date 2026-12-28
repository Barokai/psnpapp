import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** What the home screen widgets show. All HTML here is made up. */
class LastProfileTest {

    private val settings = MapSettings()
    private var time = 1000L
    private var isSignedIn = true
    private var changes = 0
    private val last = LastProfile(settings, { isSignedIn }, { time }).apply { onChange = { changes++ } }

    private val frontPage = """<a class="dropdown-toggle" href="/farmer_1">farmer_1</a>"""
    private val profilePage =
        """<ul class="profile-bar"><li class="total">1,310</li><li class="platinum">3</li><li>Austria</li></ul>
        <table class="zebra"><tr><td><img src="/g/1.png"></td>
            <td><a class="title" href="/trophies/1-moon-farm/farmer_1">Moon Farm</a>
                <div class="small-info"><b>5</b> of <b>20</b> Trophies</div></td>
            <td><span class="platform">PS5</span></td>
            <td><div class="progress-bar"><span>25%</span></div></td></tr></table>"""

    private fun site(front: String = frontPage, status: HttpStatusCode = HttpStatusCode.OK) = ProfileRepository(
        HttpClient(MockEngine { respond(if (it.url.encodedPath == "/farmer_1") profilePage else front, status) })
    )

    private val moonFarm = ProfileSnapshot(
        psnId = "farmer_1",
        trophies = mapOf("Total" to "1,310", "Plat" to "3"),
        games = listOf(
            SnapshotGame(
                title = "Moon Farm",
                platform = "PS5",
                percent = 25,
                earned = "5",
                total = "20",
                href = "/trophies/1-moon-farm/farmer_1",
                imageUrl = "https://psnprofiles.com/g/1.png"
            )
        ),
        updatedAt = 1000L
    )

    @Test
    fun aRefreshIsStillThereAfterARestart() = runTest {
        last.refresh(site())
        assertEquals(moonFarm, LastProfile(settings, { true }, { 0 }).snapshot)
        assertNull(last.problem)
    }

    @Test
    fun aFailedRefreshKeepsTheLastData() = runTest {
        last.refresh(site())
        time = 2000L
        last.refresh(site(status = HttpStatusCode.TooManyRequests))
        assertEquals(moonFarm, last.snapshot)
        assertEquals(RefreshProblem.FAILED, last.problem)

        last.refresh(site())
        assertEquals(2000L, last.snapshot?.updatedAt)
        assertNull(last.problem)
    }

    @Test
    fun isOldAfterTwoHoursOrWithoutData() = runTest {
        assertTrue(last.isOld)
        last.refresh(site())
        assertFalse(last.isOld)
        time += 2 * 60 * 60 * 1000L - 1
        assertFalse(last.isOld)
        time++
        assertTrue(last.isOld)
        time = 0L // The clock was set back.
        assertTrue(last.isOld)
    }

    @Test
    fun anAutomaticRefreshFailsQuietly() = runTest {
        val broken = site(status = HttpStatusCode.TooManyRequests)
        last.refresh(broken, isAutomatic = true)
        assertEquals(RefreshProblem.FAILED, last.problem, "without data there is nothing else to show")

        last.refresh(site(), isAutomatic = true)
        last.refresh(broken, isAutomatic = true)
        assertEquals(moonFarm, last.snapshot)
        assertNull(last.problem)

        last.refresh(site(front = """<a href="/login">Log In</a>"""), isAutomatic = true)
        assertEquals(RefreshProblem.SIGNED_OUT, last.problem)
    }

    @Test
    fun anExpiredSessionKeepsTheLastData() = runTest {
        last.refresh(site())
        last.refresh(site(front = """<a href="/login">Log In</a>"""))
        assertEquals(moonFarm, last.snapshot)
        assertEquals(RefreshProblem.SIGNED_OUT, last.problem)
    }

    @Test
    fun loadsNothingWhileSignedOut() = runTest {
        isSignedIn = false
        last.refresh(ProfileRepository(HttpClient(MockEngine { error("must not be called") })))
        assertEquals(RefreshProblem.SIGNED_OUT, last.problem)
    }

    @Test
    fun aSignOutDuringARefreshWins() = runTest {
        val repository = ProfileRepository(
            HttpClient(
                MockEngine {
                    isSignedIn = false
                    respond(if (it.url.encodedPath == "/farmer_1") profilePage else frontPage)
                }
            )
        )
        last.refresh(repository)
        assertNull(last.snapshot)
        assertEquals(RefreshProblem.SIGNED_OUT, last.problem)
    }

    @Test
    fun theAppStoresItsProfileAndSigningOutClearsIt() = runTest {
        last.store(site().fetchProfileOverview())
        assertEquals(moonFarm, last.snapshot)
        last.clear()
        assertNull(last.snapshot)
        assertEquals(2, changes)
    }

    @Test
    fun ignoresStoredDataItCannotRead() {
        settings.putString("last_profile", """{"old":"format"}""")
        assertNull(last.snapshot)
    }

    @Test
    fun opensOnlyTrophyPages() {
        assertTrue(isGamePage("/trophies/1-moon-farm/farmer_1"))
        assertTrue(isGamePage("/trophies/1-moon-farm"))
        assertFalse(isGamePage("@example.com/trophies/1"))
        assertFalse(isGamePage(".example.com/trophies/1"))
        assertFalse(isGamePage("/trophies/../logout"))
        assertFalse(isGamePage("/logout"))
    }

    @Test
    fun signingOutForgetsTheProblem() = runTest {
        last.refresh(site(status = HttpStatusCode.TooManyRequests))
        last.clear()
        assertNull(last.problem)
    }
}
