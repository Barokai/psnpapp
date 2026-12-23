import kotlin.test.Test
import kotlin.test.assertEquals
import repository.GuideNode
import repository.GuideNode.CategoryGroup
import repository.GuideNode.CategoryTrophy
import repository.GuideNode.GenericBox
import repository.GuideNode.GuideInfoBox
import repository.GuideNode.GuideTitle
import repository.GuideNode.RoadmapGrid
import repository.GuideNode.RoadmapTrophy
import repository.GuideNode.TableOfContents
import repository.GuideNode.TocItem
import repository.GuideNode.TrophyGroup
import repository.markEarned
import repository.withoutEarned

class GuideEarnedTest {

    private fun trophy(name: String, earned: Boolean = false) =
        TrophyGroup(name, "", "", "Bronze", "", "", earned, "", emptyList())
    private fun toc(name: String, earned: Boolean = false) = TocItem(name, "", "Bronze", earned, "")
    private fun step(name: String, earned: Boolean = false) = RoadmapTrophy(name, "", "Bronze", "", earned)
    private fun entry(name: String, earned: Boolean = false) = CategoryTrophy(name, "", "Bronze", earned)

    @Test
    fun marksTrophiesByTheirExactName() {
        val names = listOf("Daredevil of the Barn", "Half", "Seeds")
        val nodes = listOf(trophy("Daredevil"), trophy("Half-Ripe"), trophy(""), trophy("Seeds"))
        assertEquals(listOf(false, false, false, true), nodes.markEarned(names).map { (it as TrophyGroup).isEarned })
    }

    @Test
    fun marksEveryPlaceATrophyIsListed() {
        val nodes = listOf(
            TableOfContents(listOf(toc("Seeds"), toc("Rain"))),
            GuideInfoBox(emptyList(), listOf(CategoryGroup("Missable", "", listOf(entry("Seeds"), entry("Rain")))), ""),
            GenericBox(listOf(RoadmapGrid(listOf(step("Seeds"), step("Rain")))))
        )
        assertEquals(
            listOf(
                TableOfContents(listOf(toc("Seeds", true), toc("Rain"))),
                GuideInfoBox(
                    emptyList(),
                    listOf(CategoryGroup("Missable", "", listOf(entry("Seeds", true), entry("Rain")))),
                    ""
                ),
                GenericBox(listOf(RoadmapGrid(listOf(step("Seeds", true), step("Rain")))))
            ),
            nodes.markEarned(listOf("Seeds"))
        )
    }

    @Test
    fun keepsTheMarksOfThePage() {
        assertEquals(listOf<GuideNode>(trophy("Seeds", true)), listOf(trophy("Seeds", true)).markEarned(emptyList()))
    }

    @Test
    fun hidesEarnedTrophiesAndListsThatBecomeEmpty() {
        val nodes = listOf(
            GuideTitle("Moon Farm"),
            TableOfContents(listOf(toc("Seeds", true), toc("Rain"))),
            RoadmapGrid(listOf(step("Seeds", true))),
            GuideInfoBox(emptyList(), listOf(CategoryGroup("Missable", "", listOf(entry("Seeds", true)))), "1"),
            GenericBox(listOf(RoadmapGrid(listOf(step("Seeds", true))))),
            trophy("Seeds", true),
            trophy("Rain")
        )
        assertEquals(
            listOf(
                GuideTitle("Moon Farm"),
                TableOfContents(listOf(toc("Rain"))),
                GuideInfoBox(emptyList(), emptyList(), "1"),
                trophy("Rain")
            ),
            nodes.withoutEarned()
        )
    }
}
