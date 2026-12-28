import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import repository.GuideNode
import repository.TextSpan
import repository.findText
import repository.rangesOf

class GuideSearchTest {
    private fun text(vararg parts: String) = GuideNode.Paragraph(parts.map { TextSpan(it) })
    private fun trophy(name: String, description: String, vararg details: GuideNode) =
        GuideNode.TrophyGroup(name, description, "", "", "", "", false, "", details.toList())

    private val inTable = text("A silver Lantern")
    private val split = text("Light the lan", "tern at night")
    private val guide = listOf(
        GuideNode.TableOfContents(listOf(GuideNode.TocItem("Lantern Light", "", "", false, ""))),
        GuideNode.SectionHeader("Lanterns", ""),
        trophy("Lantern Light", "Find every lantern", text("Nothing here"), split),
        GuideNode.Table(listOf(listOf(GuideNode.TableCell(listOf(inTable)))), isInvisible = false)
    )

    @Test
    fun findsTitlesDescriptionsAndTextWhereTheListShowsThem() {
        assertEquals(listOf(1, 2, 3, 5, 6), guide.findText("lantern").map { it.item })
    }

    @Test
    fun knowsWhichParagraphHoldsTheText() {
        val matches = guide.findText("lantern")
        assertSame(split, matches[3].paragraph)
        assertSame(inTable, matches[4].paragraph)
        assertEquals(null, matches[0].paragraph)
    }

    @Test
    fun ignoresSpacesAroundTheText() = assertEquals(5, guide.findText(" LANTERN ").size)

    @Test
    fun findsNothingForLessThanTwoLetters() {
        assertTrue(guide.findText("l").isEmpty())
        assertTrue(guide.findText("  ").isEmpty())
        assertTrue(guide.findText("moon").isEmpty())
    }

    @Test
    fun marksEveryOccurrence() {
        assertEquals(listOf(0..2, 8..10), "Owl and owl".rangesOf("owl"))
        assertEquals(listOf(0..1, 2..3), "aaaa".rangesOf("aa"))
        assertTrue("Owl".rangesOf("").isEmpty())
    }

    @Test
    fun findsTwoLetters() = assertEquals(5, guide.findText("la").size)
}
