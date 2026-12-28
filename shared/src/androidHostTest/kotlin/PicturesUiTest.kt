import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import components.FullscreenPictures
import kotlin.test.assertEquals
import org.junit.Test

class PicturesUiTest : UiTest() {
    private val hint = "Pinch or double-tap to zoom, tap to close"
    private var closed = 0

    private fun showPictures(vararg names: String, start: Int = 0) {
        show { FullscreenPictures(names.map { "https://example.com/$it.png" }, start) { closed++ } }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Fullscreen View").fetchSemanticsNodes().any()
        }
    }

    private fun isShown(text: String) = compose.onNodeWithText(text).assertIsDisplayed()

    @Test
    fun arrowsLeadToTheOtherPictures() {
        showPictures("a", "b", "c", start = 1)
        isShown("2 of 3")
        compose.onNodeWithContentDescription("Next picture").performClick()
        isShown("3 of 3")
        compose.onNodeWithContentDescription("Next picture").assertDoesNotExist()
        repeat(2) { compose.onNodeWithContentDescription("Previous picture").performClick() }
        isShown("1 of 3")
        compose.onNodeWithContentDescription("Previous picture").assertDoesNotExist()
    }

    @Test
    fun aSinglePictureHasNoArrows() {
        showPictures("a")
        compose.onNodeWithText("1 of 1").assertDoesNotExist()
        compose.onNodeWithContentDescription("Next picture").assertDoesNotExist()
    }

    @Test
    fun aTapCloses() {
        showPictures("a")
        compose.onRoot().performClick()
        compose.waitUntil(10_000) { closed == 1 }
    }

    @Test
    fun aDoubleTapZoomsInAndOut() {
        showPictures("a")
        compose.onRoot().performTouchInput { doubleClick() }
        compose.onNodeWithText(hint).assertDoesNotExist()
        compose.onRoot().performTouchInput { doubleClick() }
        isShown(hint)
        assertEquals(0, closed)
    }

    @Test
    fun aSwipeShowsTheNextPictureUnlessThisOneIsZoomed() {
        showPictures("a", "b", "c")
        compose.onRoot().performTouchInput { swipeLeft() }
        isShown("2 of 3")
        compose.onRoot().performTouchInput {
            pinch(
                center - Offset(20f, 0f),
                center - Offset(90f, 0f),
                center + Offset(20f, 0f),
                center + Offset(90f, 0f)
            )
        }
        compose.onNodeWithText(hint).assertDoesNotExist()
        compose.onRoot().performTouchInput { swipeLeft() }
        isShown("2 of 3")
    }

    @Test
    fun aMissingPictureSaysSo() {
        show { FullscreenPictures(listOf("https://example.com/broken.png"), 0) {} }
        compose.waitUntil(10_000) { runCatching { isShown("Failed to load full image") }.isSuccess }
    }
}
