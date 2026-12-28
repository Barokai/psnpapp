import androidx.compose.foundation.layout.Column
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.russhwolf.settings.MapSettings
import components.AppTheme
import components.GameFilterBar
import components.KeepGuideButton
import components.KeepGuideNotice
import components.KeptGuide
import components.PageErrorMessage
import components.SavedGuideList
import components.ThemeChoice
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory
import org.junit.After
import org.junit.Test
import repository.GuideNode
import repository.OpenedGuide
import repository.PageError
import repository.SavedGuides

/** All content here is made up. */
class ComponentsUiTest : UiTest() {
    private val url = "https://psnprofiles.com/guide/1-moon-farm"
    private val saved = SavedGuides(MapSettings(), Path(SystemTemporaryDirectory, "ui-test-${Random.nextLong()}"))
    private val site = HttpClient(
        MockEngine {
            val section = """<div id="1-a"><div class="title"><h3>A</h3></div></div>"""
            respond("""<title>Moon Farm • PSNProfiles.com</title><div id="SectionContainer1">$section</div>""")
        }
    )

    private fun pictures(count: Int) = List(count) { GuideNode.ImageNode("https://example.com/$it.png") }
    private fun click(text: String) = compose.onNodeWithText(text).performClick()
    private fun isShown(text: String) = compose.onNodeWithText(text).assertIsDisplayed()

    @After
    fun cleanUp() = saved.clear()

    @Test
    fun aGuideIsKeptAndRemovedWithTheSameButton() {
        val guide = KeptGuide(url, saved)
        show { KeepGuideButton(guide, pictures(3)) }
        compose.onNodeWithContentDescription("Keep on this device with pictures").performClick()
        assertTrue(guide.isKept)
        compose.onNodeWithContentDescription("Kept on this device").performClick()
        click("Remove from this device")
        assertFalse(guide.isKept)
        compose.onNodeWithText("Remove from this device").assertDoesNotExist()
    }

    @Test
    fun aLargeDownloadOnMobileDataNeedsAYes() {
        val guide = KeptGuide(url, saved)
        show { KeepGuideButton(guide, pictures(30)) }
        val button = compose.onNodeWithContentDescription("Keep on this device with pictures")
        button.performClick()
        isShown("Load 30 pictures?")
        click("Cancel")
        assertFalse(guide.isKept)
        button.performClick()
        click("Load now")
        assertTrue(guide.isKept)
        compose.onNodeWithText("Load 30 pictures?").assertDoesNotExist()
    }

    @Test
    fun picturesThatWaitCanBeLoadedNow() {
        val guide = KeptGuide(url, saved)
        runBlocking { guide.loadPictures(OpenedGuide(pictures(30), null), isMetered = { true }, site) }
        show { KeepGuideNotice(guide) }
        isShown("30 pictures are missing. They wait because you seem to be on mobile data.")
        click("Load now")
        assertTrue(guide.isWanted)
    }

    @Test
    fun guidesOnTheDeviceCanBeRemoved() {
        runBlocking { saved.open(url, emptyMap(), site) }
        show { SavedGuideList(saved) }
        listOf("Guides on this device", "Moon Farm", "Loaded just now", "1 KB").forEach(::isShown)
        compose.onNodeWithContentDescription("Remove Moon Farm").performClick()
        click("Remove from this device")
        compose.onNodeWithText("Guides on this device").assertDoesNotExist()
        assertEquals(emptyList(), saved.guides)
    }

    @Test
    fun anErrorOffersTheWayOut() {
        var retries = 0
        show {
            Column {
                PageErrorMessage(PageError.Offline(Exception())) { retries++ }
                PageErrorMessage(PageError.SignedOut()) { retries++ }
            }
        }
        click("Try again")
        assertEquals(1, retries)
        isShown("Sign in again")
    }

    @Test
    fun aFilterShowsWhatWasChosen() {
        var filter by mutableStateOf(GameFilter())
        show { GameFilterBar(filter) { filter = it } }
        val choice = CompletionFilter.entries.last()
        click("Completion")
        click(choice.label)
        assertEquals(GameFilter(completion = choice), filter)
        compose.onNodeWithText("Completion").assertDoesNotExist()
        isShown(choice.label)
        val order = GameOrder.entries.last()
        click(GameOrder.LAST_PLAYED.label)
        click(order.label)
        val platform = PlatformFilter.entries.last()
        click("Platform")
        click(platform.label)
        assertEquals(GameFilter(platform = platform, completion = choice, order = order), filter)
    }

    @Test
    fun theChosenThemeAppliesAtOnce() {
        show { AppTheme { Text(if (MaterialTheme.colors.isLight) "light" else "dark") } }
        try {
            for ((choice, name) in listOf(ThemeChoice.DARK to "dark", ThemeChoice.LIGHT to "light")) {
                AppSettings.theme = choice
                isShown(name)
            }
        } finally {
            AppSettings.theme = ThemeChoice.SYSTEM
        }
        isShown("light")
    }
}
