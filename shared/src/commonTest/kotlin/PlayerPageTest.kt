import components.playerPage
import kotlin.test.Test
import kotlin.test.assertContains

class PlayerPageTest {
    @Test
    fun playsTheVideoWithoutCookies() =
        assertContains(playerPage("owl_1"), "src=\"https://www.youtube-nocookie.com/embed/owl_1?autoplay=1&")

    @Test
    fun anOddVideoIdCannotLeaveTheAddress() = assertContains(playerPage("a\"><b"), "/embed/a%22%3E%3Cb?")
}
