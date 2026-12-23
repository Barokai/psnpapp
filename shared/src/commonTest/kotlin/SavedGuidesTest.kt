import com.russhwolf.settings.MapSettings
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
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import repository.GuideNode
import repository.OpenedGuide
import repository.PageError
import repository.SavedGuides

/** Guides that can be read without a connection. All HTML here is made up. */
class SavedGuidesTest {
    private val farm = "https://psnprofiles.com/guide/1-moon-farm"
    private val settings = MapSettings()
    private val directory = Path(SystemTemporaryDirectory, "saved-guides-${Random.nextLong()}")
    private var time = 1000L
    private val saved = SavedGuides(settings, directory, { time }, limit = 2)

    private var status = HttpStatusCode.OK
    private val site = HttpClient(
        MockEngine { request ->
            val name = request.url.encodedPath.substringAfterLast("/")
            val section = """<div id="1-start"><div class="title"><h3>Start</h3></div></div>"""
            val content = """<div id="SectionContainer1">$section</div>"""
            respond("<title>Guide $name • PSNProfiles.com</title>$content", status)
        }
    )
    private val offline = HttpClient(MockEngine { throw IllegalStateException("no route to host") })

    private fun files() =
        if (SystemFileSystem.exists(directory)) SystemFileSystem.list(directory).map { it.name } else emptyList()

    private fun OpenedGuide.header() = nodes.filterIsInstance<GuideNode.SectionHeader>().single().title

    @AfterTest
    fun removeFiles() {
        saved.clear()
        SystemFileSystem.delete(directory, mustExist = false)
    }

    @Test
    fun opensTheSavedCopyWithoutAConnection() = runTest {
        assertNull(saved.open(farm, listOf("First Seed"), site).savedAt)
        time = 5000L
        val copy = SavedGuides(settings, directory, { time }).open("$farm#1-start", emptyList(), offline)
        assertEquals(1000L, copy.savedAt)
        assertEquals("Start", copy.header())
    }

    @Test
    fun opensTheSavedCopyIfTheSiteRefuses() = runTest {
        saved.open(farm, emptyList(), site)
        status = HttpStatusCode.Forbidden
        assertEquals(1000L, saved.open(farm, emptyList(), site).savedAt)
    }

    @Test
    fun reportsTheErrorWithoutACopy() = runTest {
        assertFailsWith<PageError.Offline> { saved.open(farm, emptyList(), offline) }
        saved.open(farm, emptyList(), site)
        SystemFileSystem.list(directory).forEach { SystemFileSystem.delete(it) }
        assertFailsWith<PageError.Offline> { saved.open(farm, emptyList(), offline) }
    }

    @Test
    fun listsTheGuidesOpenedLastFirstAndDropsOlderOnes() = runTest {
        for (name in listOf("a", "b", "a", "c")) saved.open("https://psnprofiles.com/guide/$name", listOf(name), site)
        assertEquals(listOf("Guide c", "Guide a"), saved.guides.map { it.title })
        assertEquals(listOf("c"), saved.guides.first().earnedTrophyNames)
        assertEquals(2, files().size)
    }

    @Test
    fun keepsNothingWhenTurnedOff() = runTest {
        saved.open(farm, emptyList(), site)
        saved.isEnabled = false
        assertTrue(saved.guides.isEmpty() && files().isEmpty())
        saved.open(farm, emptyList(), site)
        assertTrue(saved.guides.isEmpty() && files().isEmpty())
    }

    @Test
    fun showsTheGuideEvenIfItCannotBeSaved() = runTest {
        val blocked = Path(directory, "file")
        SystemFileSystem.createDirectories(directory)
        SystemFileSystem.sink(blocked).close()
        val guides = SavedGuides(settings, blocked, { time })
        assertEquals("Start", guides.open(farm, emptyList(), site).header())
        assertTrue(guides.guides.isEmpty())
        SystemFileSystem.delete(blocked)
    }
}
