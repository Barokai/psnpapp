import com.russhwolf.settings.MapSettings
import components.KeptGuide
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory
import repository.GuideNode
import repository.OpenedGuide
import repository.SavedGuides

/** Keeping a guide with its pictures. All content here is made up. */
class KeptGuideTest {
    private val url = "https://psnprofiles.com/guide/1-moon-farm"
    private val saved = SavedGuides(MapSettings(), Path(SystemTemporaryDirectory, "kept-guide-${Random.nextLong()}"))
    private var broken = 0
    private val site = HttpClient(
        MockEngine { request ->
            if (request.url.encodedPath.startsWith("/guide")) {
                respond("""<div id="SectionContainer1"><div id="1-a"><div class="title"><h3>A</h3></div></div></div>""")
            } else {
                respond("picture", if (broken-- > 0) HttpStatusCode.NotFound else HttpStatusCode.OK)
            }
        }
    )

    private fun guideWith(pictures: Int) =
        OpenedGuide(List(pictures) { GuideNode.ImageNode("https://example.com/$it.png") }, savedAt = null)

    private suspend fun openedGuide() = KeptGuide(url, saved).also { saved.open(url, emptyMap(), site) }

    @AfterTest
    fun cleanUp() = saved.clear()

    @Test
    fun keepsAllPictures() = runTest {
        val kept = openedGuide()
        kept.keep()
        kept.loadPictures(guideWith(30), isMetered = { true }, site)
        assertNull(kept.message)
        assertEquals(0, saved.missingPictures(url, guideWith(30).nodes))
        assertTrue(KeptGuide(url, saved).isKept)
    }

    @Test
    fun tellsHowManyPicturesAreMissing() = runTest {
        val kept = openedGuide()
        kept.keep()
        broken = 2
        kept.loadPictures(guideWith(3), isMetered = { false }, site)
        assertEquals("2 pictures could not be loaded. Open the guide again to retry.", kept.message)
        broken = 1
        kept.loadPictures(guideWith(3), isMetered = { false }, site)
        assertEquals("One picture could not be loaded. Open the guide again to retry.", kept.message)
    }

    @Test
    fun manyPicturesWaitOnMobileDataUntilTheUserWantsThem() = runTest {
        val kept = openedGuide()
        kept.loadPictures(guideWith(30), isMetered = { true }, site)
        assertEquals(30, kept.waitingPictures)
        assertEquals(30, saved.missingPictures(url, guideWith(30).nodes))
        kept.keep()
        kept.loadPictures(guideWith(30), isMetered = { true }, site)
        assertEquals(0, kept.waitingPictures)
        assertEquals(0, saved.missingPictures(url, guideWith(30).nodes))
    }

    @Test
    fun forgetsEverythingWhenRemoved() = runTest {
        val kept = openedGuide()
        kept.keep()
        broken = 1
        kept.loadPictures(guideWith(3), isMetered = { false }, site)
        kept.remove()
        assertFalse(kept.isKept)
        assertFalse(kept.isWanted)
        assertNull(kept.message)
        assertEquals(3, saved.missingPictures(url, guideWith(3).nodes))
    }
}
