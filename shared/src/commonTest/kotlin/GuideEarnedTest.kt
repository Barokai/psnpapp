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
import repository.TrophyRow
import repository.anchorIndexes
import repository.earnedByName
import repository.markEarned
import repository.withoutEarned

class GuideEarnedTest {

    private fun trophy(name: String, earned: Boolean = false) =
        TrophyGroup(name, "", "", "Bronze", "", "", earned, "", emptyList())
    private fun toc(name: String, earned: Boolean = false) = TocItem(name, "", "Bronze", earned, "")
    private fun step(name: String, earned: Boolean = false) = RoadmapTrophy(name, "", "Bronze", "", earned)
    private fun entry(name: String, earned: Boolean = false) = CategoryTrophy(name, "", "Bronze", earned)

    private fun earned(vararg names: String) = names.associateWith { true }

    /** Every place where a guide lists [names]; the page marks them all as earned or none. */
    private fun guide(names: List<String>, onPage: Boolean) = listOf(
        TableOfContents(names.map { toc(it, onPage) }),
        GuideInfoBox(emptyList(), listOf(CategoryGroup("Collectable", "", names.map { entry(it, onPage) })), ""),
        GenericBox(listOf(RoadmapGrid(names.map { step(it, onPage) })))
    ) + names.map { trophy(it, onPage) }

    @Test
    fun theOpenedGameDecidesIfThePageMarksAnotherVersionOfIt() {
        val nodes = guide(listOf("Seeds", "Rain"), onPage = true).markEarned(mapOf("Seeds" to true, "Rain" to false))
        assertEquals(guide(listOf("Rain"), onPage = false), nodes.withoutEarned())
    }

    @Test
    fun trophiesInTheOverviewLeadToASectionThatIsShown() {
        // Like the site: the overview has no marks, but the sections have those of another version.
        val overview = CategoryGroup("Collectable", "", listOf(CategoryTrophy("Rain", "2-rain", "Bronze", false)))
        val section = TrophyGroup("Rain", "", "", "Bronze", "", "", true, "2-rain", emptyList())
        val shown = listOf(GuideInfoBox(emptyList(), listOf(overview), "1-overview"), section)
            .markEarned(mapOf("Rain" to false)).withoutEarned()
        val anchor = (shown.first() as GuideInfoBox).categories.single().trophies.single().anchor
        assertEquals(1, shown.anchorIndexes()[anchor])
    }

    @Test
    fun keepsTheMarksOfThePageForTrophiesTheGameDoesNotHave() {
        val nodes = listOf(trophy("Seeds", true), trophy("Rain", true))
        assertEquals(listOf(trophy("Seeds"), trophy("Rain", true)), nodes.markEarned(mapOf("Seeds" to false)))
    }

    @Test
    fun aNameThatAppearsTwiceIsEarnedOnlyIfBothAre() {
        fun row(name: String, earned: Boolean) = TrophyRow(name, "", earned, null, "", "Bronze")
        val rows = listOf(row("Seeds", true), row("Seeds", false), row("Rain", true), row("Rain", true))
        assertEquals(mapOf("Seeds" to false, "Rain" to true), rows.earnedByName())
    }

    @Test
    fun marksTrophiesByTheirExactName() {
        val names = earned("Daredevil of the Barn", "Half", "Seeds")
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
            nodes.markEarned(earned("Seeds"))
        )
    }

    @Test
    fun keepsTheMarksOfThePage() {
        assertEquals(listOf<GuideNode>(trophy("Seeds", true)), listOf(trophy("Seeds", true)).markEarned(emptyMap()))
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
