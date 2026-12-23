import components.asksBeforeLoading
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LargeDownloadTest {
    @Test
    fun asksOnMobileDataIfThereAreManyPictures() {
        assertTrue(asksBeforeLoading(pictures = 143, isMetered = true))
        assertTrue(asksBeforeLoading(pictures = 20, isMetered = true))
    }

    @Test
    fun doesNotAskForAFewPictures() = assertFalse(asksBeforeLoading(pictures = 19, isMetered = true))

    @Test
    fun doesNotAskOnWifi() = assertFalse(asksBeforeLoading(pictures = 143, isMetered = false))
}
