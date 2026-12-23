import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import repository.GuideNode
import repository.trophyIndex

class TrophyIndexTest {
    private fun trophy(name: String, anchor: String, details: Int = 0) = GuideNode.TrophyGroup(
        name, "", "", "", "", "", false, anchor, List(details) { GuideNode.SectionHeader("", "") }
    )

    private val guide = listOf(
        GuideNode.TableOfContents(listOf(GuideNode.TocItem("Rain Dance", "rain-dance", "Gold", false, ""))),
        trophy("First Harvest", "first", details = 3),
        trophy("Night Owl", "owl"),
        GuideNode.SectionHeader("All about rain", "rain-dance")
    )

    @Test
    fun findsTheTrophyInTheList() {
        assertEquals(1, guide.trophyIndex("First Harvest"))
        assertEquals(6, guide.trophyIndex("Night Owl")) // The first trophy takes 2 + 3 items.
    }

    @Test
    fun ignoresCaseAndSpaces() = assertEquals(6, guide.trophyIndex(" night owl"))

    @Test
    fun findsTheSectionThatTheContentsLinkForTheTrophy() = assertEquals(8, guide.trophyIndex("Rain Dance"))

    @Test
    fun findsNothingForATrophyTheGuideDoesNotHave() = assertNull(guide.trophyIndex("Moon Walk"))
}
