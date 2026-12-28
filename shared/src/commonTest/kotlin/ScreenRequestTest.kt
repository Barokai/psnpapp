import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNull
import screens.GameTrophiesScreen

class ScreenRequestTest {
    @AfterTest
    fun forget() {
        ScreenRequest.pending = null
    }

    @Test
    fun aLinkToAGameAsksForItsScreen() {
        ScreenRequest.openLink("https://psnprofiles.com/trophies/7-moon-farm/farmer_1")
        assertIs<GameTrophiesScreen>(ScreenRequest.pending)
    }

    @Test
    fun otherAddressesAskForNothing() {
        ScreenRequest.openLink("https://example.org/trophies/7-moon-farm")
        ScreenRequest.openGame("Moon Farm", "https://example.org/")
        assertNull(ScreenRequest.pending)
    }
}
