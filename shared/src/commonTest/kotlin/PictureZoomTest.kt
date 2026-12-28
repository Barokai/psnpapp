import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import components.PictureZoom
import components.fittedInto
import kotlin.test.Test
import kotlin.test.assertEquals

class PictureZoomTest {
    private val screen = Size(1000f, 2000f)

    /** As wide as the screen, with black above and below. */
    private val picture = Size(1000f, 500f)
    private val whole = PictureZoom()

    @Test
    fun aPictureFillsTheScreenWithoutLosingItsShape() {
        assertEquals(picture, Size(200f, 100f).fittedInto(screen))
        assertEquals(Size(500f, 2000f), Size(1000f, 4000f).fittedInto(screen))
    }

    @Test
    fun thePointBetweenTheFingersStaysThere() {
        val zoomed = whole.changedBy(2f, Offset(100f, 0f), Offset.Zero, picture, screen)
        assertEquals(PictureZoom(2f, Offset(-100f, 0f)), zoomed)
        assertEquals(
            PictureZoom(4f, Offset(-300f, 0f)),
            zoomed.changedBy(2f, Offset(100f, 0f), Offset.Zero, picture, screen)
        )
    }

    @Test
    fun aZoomedPictureMovesUpToItsEdges() {
        val zoomed = PictureZoom(2f)
        assertEquals(Offset(50f, 0f), zoomed.changedBy(1f, Offset.Zero, Offset(50f, 0f), picture, screen).offset)
        assertEquals(Offset(500f, 0f), zoomed.changedBy(1f, Offset.Zero, Offset(9000f, 0f), picture, screen).offset)
    }

    @Test
    fun aHighPictureMovesUpAndDownToItsEdges() {
        val high = Size(500f, 2000f)
        val down = PictureZoom(2f).changedBy(1f, Offset.Zero, Offset(0f, 9000f), high, screen)
        assertEquals(Offset(0f, 1000f), down.offset)
        assertEquals(Offset(0f, -1000f), down.changedBy(1f, Offset.Zero, Offset(0f, -9000f), high, screen).offset)
    }

    @Test
    fun aPictureLowerThanTheScreenStaysInTheMiddle() {
        assertEquals(0f, PictureZoom(2f).changedBy(1f, Offset.Zero, Offset(0f, 300f), picture, screen).offset.y)
    }

    @Test
    fun theWholePictureIsTheSmallestSizeAndBackInTheMiddle() {
        val zoomed = PictureZoom(2f, Offset(500f, 0f))
        assertEquals(whole, zoomed.changedBy(0.1f, Offset.Zero, Offset.Zero, picture, screen))
    }

    @Test
    fun zoomingEndsAtFiveTimesTheSize() {
        assertEquals(5f, whole.changedBy(100f, Offset.Zero, Offset.Zero, picture, screen).scale)
    }

    @Test
    fun aNarrowPictureCanBeZoomedUntilItIsTwiceAsWideAsTheScreen() {
        val strip = Size(100f, 2000f)
        assertEquals(20f, whole.changedBy(100f, Offset.Zero, Offset.Zero, strip, screen).scale)
    }

    @Test
    fun aDoubleTapZoomsInAndOutAgain() {
        val zoomed = whole.toggledAt(Offset(100f, 0f), picture, screen)
        assertEquals(PictureZoom(2.5f, Offset(-150f, 0f)), zoomed)
        assertEquals(whole, zoomed.toggledAt(Offset(100f, 0f), picture, screen))
    }
}
