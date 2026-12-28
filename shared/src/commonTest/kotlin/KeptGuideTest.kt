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
    private var broken = emptySet<String>()
    private val site = HttpClient(
        MockEngine { request ->
            if (request.url.encodedPath.startsWith("/guide")) {
                respond("""<div id="SectionContainer1"><div id="1-a"><div class="title"><h3>A</h3></div></div></div>""")
            } else {
                respond(
                    "picture",
                    if (request.url.encodedPath in
                        broken
                    ) {
                        HttpStatusCode.NotFound
                    } else {
                        HttpStatusCode.OK
                    }
                )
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
        assertTrue(kept.isKept)
        kept.loadPictures(guideWith(30), isMetered = { true }, site)
        assertNull(kept.message)
        assertEquals(0, saved.missingPictures(url, guideWith(30).nodes))
        assertTrue(KeptGuide(url, saved).isKept)
    }

    @Test
    fun tellsHowManyPicturesAreMissing() = runTest {
        val kept = openedGuide()
        kept.keep()
        broken = setOf("/0.png", "/1.png")
        kept.loadPictures(guideWith(3), isMetered = { false }, site)
        assertEquals("2 pictures could not be loaded. Open the guide again to retry.", kept.message)
        broken = setOf("/0.png")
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
    fun tellsHowFarTheDownloadIs() = runTest {
        val kept = openedGuide()
        var message: String? = null
        val watched = HttpClient(
            MockEngine {
                message = kept.message
                respond("picture")
            }
        )
        kept.loadPictures(guideWith(1), isMetered = { false }, watched)
        assertEquals("Keeping this guide with its pictures… (0 of 1)", message)
    }

    @Test
    fun nothingWaitsAfterTheGuideWasRemoved() = runTest {
        val kept = openedGuide()
        kept.loadPictures(guideWith(30), isMetered = { true }, site)
        kept.remove()
        assertEquals(0, kept.waitingPictures)
    }

    @Test
    fun forgetsEverythingWhenRemoved() = runTest {
        val kept = openedGuide()
        kept.keep()
        broken = setOf("/0.png")
        kept.loadPictures(guideWith(3), isMetered = { false }, site)
        kept.remove()
        assertFalse(kept.isKept)
        assertFalse(kept.isWanted)
        assertNull(kept.message)
        assertEquals(3, saved.missingPictures(url, guideWith(3).nodes))
    }
}
