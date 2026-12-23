import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import repository.PageError
import repository.SavedGames

/** Trophy lists that can be read without a connection. All HTML here is made up. */
class SavedGamesTest {
    private val farm = "/trophies/1-moon-farm/me"
    private val train = "/trophies/2-night-train/me"
    private val boats = "/trophies/3-paper-boats/me"
    private val directory = Path(SystemTemporaryDirectory, "saved-games-${Random.nextLong()}")
    private var time = 1000L
    private val saved = SavedGames(directory, { time }, limit = 2)

    private var status = HttpStatusCode.OK
    private val site = HttpClient(
        MockEngine { request ->
            val row = """<tr class="completed"><td><a class="title">${request.url.encodedPath}</a> Plant it</td></tr>"""
            respond("""<table class="zebra">$row</table><a href="/guide/1-farm">Guide</a>""", status)
        }
    )
    private val offline = HttpClient(MockEngine { throw IllegalStateException("no route to host") })

    @AfterTest
    fun cleanUp() {
        saved.clear()
        SystemFileSystem.delete(directory, mustExist = false)
    }

    @Test
    fun showsTheCopyWithoutAConnection() = runTest {
        val loaded = saved.open(farm, site)
        assertNull(loaded.savedAt)
        time = 5000L
        val copy = SavedGames(directory, { time }).open(farm, offline)
        assertEquals(1000L, copy.savedAt)
        assertEquals(loaded.page, copy.page)
        assertEquals(farm, copy.page.trophies.single().name)
    }

    @Test
    fun showsTheCopyIfTheSiteRefuses() = runTest {
        saved.open(farm, site)
        status = HttpStatusCode.TooManyRequests
        assertEquals(1000L, saved.open(farm, site).savedAt)
    }

    @Test
    fun saysWhatWentWrongWithoutACopy() = runTest {
        saved.open(farm, site)
        assertFailsWith<PageError.Offline> { saved.open(train, offline) }
    }

    @Test
    fun keepsTheGamesOpenedLast() = runTest {
        for (game in listOf(farm, train, farm, boats)) {
            time++
            saved.open(game, site)
        }
        saved.open(farm, offline)
        saved.open(boats, offline)
        assertFailsWith<PageError.Offline> { saved.open(train, offline) }
    }

    @Test
    fun forgetsEverythingWhenCleared() = runTest {
        saved.open(farm, site)
        saved.clear()
        assertFailsWith<PageError.Offline> { saved.open(farm, offline) }
    }
}
