import androidx.compose.ui.graphics.Color
import components.hexColor
import kotlin.test.Test
import kotlin.test.assertEquals

class HexColorTest {
    @Test
    fun readsCssHexColors() {
        assertEquals(Color(0xFF11AAFF), hexColor("#11aaff"))
        assertEquals(Color(0xFF11AAFF), hexColor("#1af"))
    }

    @Test
    fun fallsBackForAnythingElse() {
        for (css in listOf("red", "rgb(1, 2, 3)", "", "#12345", "-1a")) assertEquals(Color.Gray, hexColor(css))
    }
}
