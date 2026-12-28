import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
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
        assertNull(saved.open(farm, mapOf("First Seed" to true), site).savedAt)
        time = 5000L
        val copy = SavedGuides(settings, directory, { time }).open("$farm#1-start", emptyMap(), offline)
        assertEquals(1000L, copy.savedAt)
        assertEquals("Start", copy.header())
    }

    @Test
    fun opensTheSavedCopyIfTheSiteRefuses() = runTest {
        saved.open(farm, emptyMap(), site)
        status = HttpStatusCode.Forbidden
        assertEquals(1000L, saved.open(farm, emptyMap(), site).savedAt)
    }

    @Test
    fun reportsTheErrorWithoutACopy() = runTest {
        assertFailsWith<PageError.Offline> { saved.open(farm, emptyMap(), offline) }
        saved.open(farm, emptyMap(), site)
        SystemFileSystem.list(directory).forEach { SystemFileSystem.delete(it) }
        assertFailsWith<PageError.Offline> { saved.open(farm, emptyMap(), offline) }
    }

    @Test
    fun listsTheGuidesOpenedLastFirstAndDropsOlderOnes() = runTest {
        for (name in listOf(
            "a",
            "b",
            "a",
            "c"
        )) {
            saved.open("https://psnprofiles.com/guide/$name", mapOf(name to true), site)
        }
        assertEquals(listOf("Guide c", "Guide a"), saved.guides.map { it.title })
        assertEquals(2, files().size)
    }

    @Test
    fun remembersWhatIsEarnedInTheGame() = runTest {
        val trophies = mapOf("First Seed" to true, "Rain" to false)
        saved.open(farm, trophies, site)
        val restarted = SavedGuides(settings, directory, { time })
        assertEquals(trophies, restarted.trophies("$farm#1-start"))
        assertEquals(emptyMap(), restarted.trophies("https://psnprofiles.com/guide/other"))
    }

    @Test
    fun readsTheListOfAnOlderVersion() {
        val old = """[{"url":"$farm","title":"Moon Farm","earnedTrophyNames":["First Seed"],"savedAt":1000}]"""
        settings.putString("saved_guides", old)
        assertEquals(mapOf("First Seed" to true), saved.trophies(farm))
    }

    @Test
    fun keepsNothingWhenTurnedOff() = runTest {
        saved.open(farm, emptyMap(), site)
        saved.isEnabled = false
        assertTrue(saved.guides.isEmpty() && files().isEmpty())
        saved.open(farm, emptyMap(), site)
        assertTrue(saved.guides.isEmpty() && files().isEmpty())
    }

    @Test
    fun showsTheGuideEvenIfItCannotBeSaved() = runTest {
        val blocked = Path(directory, "file")
        SystemFileSystem.createDirectories(directory)
        SystemFileSystem.sink(blocked).close()
        val guides = SavedGuides(settings, blocked, { time })
        assertEquals("Start", guides.open(farm, emptyMap(), site).header())
        assertTrue(guides.guides.isEmpty())
        SystemFileSystem.delete(blocked)
    }

    private val pictures = listOf("https://a.example/one.png", "https://b.example/two.png?size=a b")
    private val nodes = pictures.map { GuideNode.ImageNode(it) }
    private val requested = MutableStateFlow(emptyList<String>()) // Pictures are loaded in parallel.
    private var broken = ""
    private val pictureSite = HttpClient(
        MockEngine { request ->
            val name = request.url.encodedPath.substringAfterLast("/")
            requested.update { it + name }
            respond("bytes of $name", if (name == broken) HttpStatusCode.NotFound else HttpStatusCode.OK)
        }
    )

    private fun picture(url: String) = saved.picture(url)?.decodeToString()

    @Test
    fun keepsThePicturesOfAGuide() = runTest {
        saved.open(farm, emptyMap(), site)
        val progress = mutableListOf<Int>()
        assertEquals(0, saved.keepPictures(farm, nodes, pictureSite) { done, _ -> progress += done })
        assertEquals(listOf(0, 1, 2), progress)
        assertEquals(listOf<String?>("bytes of one.png", "bytes of two.png"), pictures.map(::picture))
        assertTrue(pictures.all { saved.hasPicture(Url(it).toString()) })
        assertNull(picture("https://a.example/other.png"))
        assertFalse(saved.hasPicture("https://a.example/other.png"))
        assertTrue(saved.isKept(farm))
    }

    @Test
    fun loadsOnlyWhatIsMissing() = runTest {
        saved.open(farm, emptyMap(), site)
        broken = "one.png"
        assertEquals(1, saved.keepPictures(farm, nodes, pictureSite) { _, _ -> })
        assertNull(picture(pictures[0]))
        broken = ""
        requested.value = emptyList()
        assertEquals(0, saved.keepPictures(farm, nodes, pictureSite) { _, _ -> })
        assertEquals(listOf("one.png"), requested.value)
    }

    @Test
    fun countsThePicturesThatAreMissing() = runTest {
        saved.open(farm, emptyMap(), site)
        assertEquals(2, saved.missingPictures(farm, nodes))
        broken = "one.png"
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        assertEquals(1, saved.missingPictures(farm, nodes))
    }

    @Test
    fun knowsHowMuchSpaceAGuideTakes() = runTest {
        saved.open(farm, emptyMap(), site)
        val text = saved.size(farm)
        assertTrue(text > 0)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        assertEquals(text + 2 * "bytes of one.png".length, saved.size(farm))
        assertEquals(0, saved.size("https://psnprofiles.com/guide/other"))
    }

    @Test
    fun removesAGuideWithItsPictures() = runTest {
        saved.open(farm, emptyMap(), site)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        saved.open("https://psnprofiles.com/guide/a", emptyMap(), site)
        saved.remove(farm)
        assertEquals(listOf("Guide a"), saved.guides.map { it.title })
        assertNull(picture(pictures[0]))
        assertEquals(0, saved.size(farm))
    }

    @Test
    fun neverDropsAKeptGuide() = runTest {
        saved.open(farm, emptyMap(), site)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        for (name in listOf("a", "b", "c")) saved.open("https://psnprofiles.com/guide/$name", emptyMap(), site)
        assertEquals(listOf("Guide c", "Guide b", "Guide 1-moon-farm"), saved.guides.map { it.title })
        saved.open(farm, emptyMap(), site)
        assertTrue(saved.isKept(farm))
        assertEquals("bytes of one.png", picture(pictures[0]))
    }

    @Test
    fun removesThePicturesOfAGuideThatIsNoLongerKept() = runTest {
        saved.open(farm, emptyMap(), site)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        saved.removePictures(farm)
        assertNull(picture(pictures[0]))
        assertEquals(listOf(false), saved.guides.map { it.hasPictures })
    }

    @Test
    fun removesPicturesTheGuideNoLongerShows() = runTest {
        saved.open(farm, emptyMap(), site)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        saved.keepPictures(farm, nodes.take(1), pictureSite) { _, _ -> }
        assertEquals(listOf<String?>("bytes of one.png", null), pictures.map(::picture))
    }

    @Test
    fun turningItOffRemovesPicturesToo() = runTest {
        saved.open(farm, emptyMap(), site)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        saved.isEnabled = false
        assertNull(picture(pictures[0]))
        assertTrue(!SystemFileSystem.exists(Path("$directory-pictures")))
    }

    @Test
    fun removedPicturesTakeNoSpace() = runTest {
        saved.open(farm, emptyMap(), site)
        val text = saved.size(farm)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        saved.removePictures(farm)
        assertEquals(text, saved.size(farm))

        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        saved.remove(farm)
        assertTrue(files().isEmpty())
        saved.open(farm, emptyMap(), site)
        assertEquals(text, saved.size(farm))
    }

    @Test
    fun anOldGuideGoesWithItsPictures() = runTest {
        saved.open(farm, emptyMap(), site)
        saved.keepPictures(farm, nodes, pictureSite) { _, _ -> }
        for (name in listOf("a", "b")) saved.open("https://psnprofiles.com/guide/$name", emptyMap(), site)
        saved.removePictures(farm)
        assertEquals(listOf("Guide b", "Guide a"), saved.guides.map { it.title })
        assertEquals(2, files().size)
    }
}
