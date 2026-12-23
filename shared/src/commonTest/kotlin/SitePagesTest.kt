import components.playerPage
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SitePagesTest {
    private val session = "theme=dark; psnprofiles_session=abc"

    @Test
    fun aLoginHasSucceededOnlyOnAnotherPageWithASession() {
        assertTrue(hasSignedIn("https://psnprofiles.com/", session))
        assertFalse(hasSignedIn("https://psnprofiles.com/login?error=1", session))
        assertFalse(hasSignedIn("https://psnprofiles.com/", "theme=dark"))
    }

    @Test
    fun theUpdateIsOverWhenTheProfileOpens() {
        assertTrue(hasLeftUpdate("https://psnprofiles.com/farmer_1"))
        assertFalse(hasLeftUpdate(UPDATE_URL))
        assertFalse(hasLeftUpdate("https://psnprofiles.com/"))
    }

    @Test
    fun theVideoCannotAddToThePlayerPage() {
        assertFalse("<script>" in playerPage("\"><script>"))
    }
}
