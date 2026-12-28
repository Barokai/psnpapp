import com.fleeksoft.ksoup.Ksoup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import repository.GuideNode
import repository.GuideNode.Paragraph
import repository.GuideNode.Table
import repository.GuideNode.TableCell
import repository.parseContent

class GuideTableTest {
    private fun parse(html: String): List<GuideNode> = parseContent(Ksoup.parse(html).body())

    private fun GuideNode.text() = (this as Paragraph).spans.joinToString("") { it.text }

    private fun TableCell.text() = content.joinToString("") { it.text() }

    /** The text of each cell in the only table of [html]. */
    private fun texts(html: String) = (parse(html).single() as Table).rows.map { row -> row.map { it.text() } }

    @Test
    fun aRowspanEndsAfterItsRows() {
        assertEquals(
            listOf(listOf("Day 1", "Crow"), listOf("", "Snail"), listOf("Day 2", "Mole")),
            texts(
                """<table><tr><td rowspan="2">Day 1</td><td>Crow</td></tr><tr><td>Snail</td></tr>
                <tr><td>Day 2</td><td>Mole</td></tr></table>"""
            )
        )
    }

    @Test
    fun rowspansNextToEachOtherAndAtTheEndLeaveGaps() {
        assertEquals(
            listOf(listOf("Day 1", "Farm", "Crow", "Rare"), listOf("", "", "Snail", "")),
            texts(
                """<table><tr><td rowspan="2">Day 1</td><td rowspan="2">Farm</td><td>Crow</td><td rowspan="2">Rare</td>
                </tr><tr><td>Snail</td></tr></table>"""
            )
        )
    }

    @Test
    fun aSpanningCellDoesNotKeepSpacerColumns() {
        assertEquals(
            listOf(listOf("Animals"), listOf("Crow")),
            texts("""<table><tr><td colspan="2">Animals</td></tr><tr><td></td><td>Crow</td></tr></table>""")
        )
    }

    @Test
    fun aSpanningCellKeepsOneColumnIfAllOfItsOwnAreEmpty() {
        val table = parse(
            """<table><tr><td>Day</td><td colspan="2">Animals</td><td>Crow</td></tr>
            <tr><td>1</td><td></td><td></td><td>Mole</td></tr></table>"""
        ).single() as Table
        assertEquals(
            listOf(listOf("Day", "Animals", "Crow"), listOf("1", "", "Mole")),
            table.rows.map { row -> row.map { it.text() } }
        )
        assertTrue(table.rows.flatten().all { it.colSpan == 1 })
    }

    @Test
    fun anEmptySpanningCellIsASpacer() {
        assertEquals(
            listOf(listOf("Crow")),
            texts("""<table><tr><td colspan="2"> </td><td>Crow</td></tr></table>""")
        )
    }

    @Test
    fun keepsACellThatHoldsATable() {
        val table = parse(
            "<table><tr><td><table><tr><td>Crow</td></tr></table></td><td>Mole</td></tr></table>"
        ).single() as Table
        val inner = table.rows.single().first().content.single() as Table
        assertEquals("Crow", inner.rows.single().single().text())
    }

    @Test
    fun headingsAboveTheColumnsComeBeforeTheTable() {
        val nodes = parse(
            """<table><tr><td colspan="2"><h2>Animals</h2></td></tr><tr><td>Crow</td><td>Mole</td></tr></table>"""
        )
        assertEquals("Animals", nodes.first().text())
        assertEquals(listOf(listOf("Crow", "Mole")), (nodes.last() as Table).rows.map { row -> row.map { it.text() } })
        assertEquals(2, nodes.size)
    }

    @Test
    fun aHeadingAboveNothingStays() {
        val nodes =
            parse("""<table><tr><td colspan="2"><h2>Animals</h2></td></tr><tr><td></td><td></td></tr></table>""")
        assertEquals("Animals", nodes.single().text())
    }

    @Test
    fun aHeadingInTheOnlyColumnIsPartOfTheTable() {
        assertEquals(
            listOf(listOf("Animals"), listOf("Crow")),
            texts("<table><tr><td><h2>Animals</h2></td></tr><tr><td>Crow</td></tr></table>")
        )
    }

    @Test
    fun knowsTablesWithoutLines() {
        assertTrue((parse("""<table class="invisible"><tr><td>Crow</td></tr></table>""").single() as Table).isInvisible)
    }
}
