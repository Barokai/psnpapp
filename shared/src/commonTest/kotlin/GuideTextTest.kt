import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import components.guideText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import repository.TextSpan

class GuideTextTest {
    private val opened = mutableListOf<String>()

    private fun text(vararg spans: TextSpan, searched: String = "") =
        guideText(spans.toList(), searched, linkColor = Color.Blue, matchColor = Color.Yellow, opened::add)

    @Test
    fun keepsTheStyleOfEachPart() {
        val text = text(TextSpan("Owl "), TextSpan("bold ", isBold = true), TextSpan("slanted", isItalic = true))
        assertEquals("Owl bold slanted", text.text)
        val styles = text.spanStyles.associate { text.text.substring(it.start, it.end) to it.item }
        assertEquals(SpanStyle(fontWeight = FontWeight.Bold), styles["bold "])
        assertEquals(SpanStyle(fontStyle = FontStyle.Italic), styles["slanted"])
    }

    @Test
    fun onlyLinksCanBeTappedAndLookLikeIt() {
        val text = text(TextSpan("See "), TextSpan("the farm", link = "#farm"), TextSpan("."))
        val link = text.getLinkAnnotations(0, text.length).single()
        assertEquals("the farm", text.text.substring(link.start, link.end))
        val style = text.spanStyles.single { it.item.textDecoration == TextDecoration.Underline }
        assertEquals(link.start..link.end, style.start..style.end)
        assertEquals(Color.Blue, style.item.color)
        val target = link.item as LinkAnnotation.Clickable
        target.linkInteractionListener?.onClick(target)
        assertEquals(listOf("#farm"), opened)
    }

    @Test
    fun aLinkToNowhereCannotBeTapped() {
        val text = text(TextSpan("the farm", link = ""))
        assertTrue(text.getLinkAnnotations(0, text.length).isEmpty())
    }

    @Test
    fun marksWhatWasSearchedForAlsoAcrossParts() {
        val text = text(TextSpan("Two ow"), TextSpan("ls and an owl", isBold = true), searched = "owl")
        val marks = text.spanStyles.filter { it.item.background == Color.Yellow }
        assertEquals(listOf(4 to 7, 16 to 19), marks.map { it.start to it.end })
    }
}
