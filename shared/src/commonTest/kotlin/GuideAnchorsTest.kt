import kotlin.test.Test
import kotlin.test.assertEquals
import repository.GuideNode
import repository.GuideNode.GenericBox
import repository.GuideNode.GuideInfoBox
import repository.GuideNode.SectionHeader
import repository.GuideNode.TrophyGroup
import repository.anchorIndexes

class GuideAnchorsTest {
    private fun trophy(anchor: String, vararg details: GuideNode) =
        TrophyGroup(anchor, "", "", "Bronze", "", "", false, anchor, details.toList())

    @Test
    fun countsTitleDescriptionAndEveryDetailOfATrophy() {
        val text = GuideNode.Paragraph(emptyList())
        val nodes =
            listOf(SectionHeader("Tips", "tips"), trophy("a"), trophy("b", text, text), SectionHeader("End", "end"))
        assertEquals(mapOf("tips" to 0, "a" to 1, "b" to 3, "end" to 7), nodes.anchorIndexes())
    }

    @Test
    fun findsAnchorsInsideBoxesAndTrophies() {
        val nodes = listOf(
            GuideInfoBox(emptyList(), emptyList(), "overview"),
            GenericBox(listOf(SectionHeader("Inner", "inner"))),
            trophy("a", SectionHeader("Nested", "nested"))
        )
        assertEquals(mapOf("overview" to 0, "inner" to 1, "a" to 2, "nested" to 4), nodes.anchorIndexes())
    }

    @Test
    fun keepsTheFirstOfRepeatedAnchorsAndIgnoresEmptyOnes() {
        val nodes = listOf(SectionHeader("No link", ""), SectionHeader("One", "x"), SectionHeader("Two", "x"))
        assertEquals(mapOf("x" to 1), nodes.anchorIndexes())
    }

    @Test
    fun countsTheDetailsBeforeAnAnchorInATrophy() {
        val text = GuideNode.Paragraph(emptyList())
        assertEquals(
            mapOf("a" to 0, "nested" to 3),
            listOf(trophy("a", text, SectionHeader("", "nested"))).anchorIndexes()
        )
    }
}
