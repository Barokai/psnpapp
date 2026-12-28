import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.unit.dp
import components.StaticGuideNodes
import components.renderGuideNodes
import kotlin.test.assertEquals
import org.junit.Test
import repository.GuideNode
import repository.TextSpan

/** How a parsed guide looks and what taps on it do. All content here is made up. */
class GuideUiTest : UiTest() {
    private val opened = mutableListOf<String>()
    private val pictures = mutableListOf<Pair<List<String>, Int>>()

    private fun text(text: String) = GuideNode.Paragraph(listOf(TextSpan(text)))
    private fun picture(name: String) = GuideNode.ImageNode("https://example.com/$name.png")
    private fun row(vararg texts: String) = texts.map { GuideNode.TableCell(listOf(text(it))) }
    private fun trophy(name: String, isEarned: Boolean, vararg details: GuideNode) = GuideNode.TrophyGroup(
        name, "Find an owl", "https://example.com/icon.png", "Gold", "12.5%", "Rare", isEarned, name, details.toList()
    )

    private fun showNodes(vararg nodes: GuideNode, width: Int = 400) = show {
        Box(Modifier.width(width.dp).verticalScroll(rememberScrollState())) {
            StaticGuideNodes(nodes.toList(), opened::add, opened::add)
        }
    }

    private fun showGuide(vararg nodes: GuideNode) = show {
        LazyColumn { renderGuideNodes(nodes.toList(), opened::add) { urls, index -> pictures += urls to index } }
    }

    private fun isShown(text: String) = compose.onNodeWithText(text).assertIsDisplayed()

    private fun clickPicture(index: Int) = compose.onAllNodesWithContentDescription("Guide Image")[index].performClick()

    @Test
    fun linksInTheTextCanBeTapped() {
        showNodes(GuideNode.Paragraph(listOf(TextSpan("See "), TextSpan("the farm", link = "#farm"))))
        isShown("See the farm")
        compose.onNodeWithText("See the farm").performFirstLinkClick()
        assertEquals(listOf("#farm"), opened)
    }

    @Test
    fun anEmptyParagraphTakesNoRoom() {
        showNodes(GuideNode.Paragraph(emptyList()), text("Owl"))
        assertEquals(0f, compose.onNodeWithText("Owl").fetchSemanticsNode().positionInRoot.y)
    }

    @Test
    fun aButtonWithoutItsPictureShowsItsName() {
        val icon = { name: String, url: String -> TextSpan(name, iconUrl = "https://example.com/$url.svg.png") }
        showNodes(GuideNode.Paragraph(listOf(icon("Cross", "x"), icon("Square", "broken"))))
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Cross").fetchSemanticsNodes().any() }
        compose.waitUntil(10_000) { runCatching { isShown("Sq") }.isSuccess }
    }

    @Test
    fun picturesCanBeTapped() {
        showNodes(picture("barn"))
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Guide Image").fetchSemanticsNodes().any()
        }
        clickPicture(0)
        assertEquals(listOf("https://example.com/barn.png"), opened)
    }

    @Test
    fun saysThatAPictureIsMissing() {
        showNodes(picture("broken"))
        compose.waitUntil(10_000) { runCatching { isShown("No image") }.isSuccess }
    }

    @Test
    fun aVideoPlaysInTheGuideAndCanBeOpenedInYouTube() {
        showNodes(GuideNode.YouTubeNode("owl"))
        compose.onNodeWithContentDescription("Play Video").performClick()
        assertEquals(emptyList(), opened)
        compose.onNodeWithText("Open in YouTube").performClick()
        assertEquals(listOf("https://www.youtube.com/watch?v=owl"), opened)
        compose.onNodeWithContentDescription("Play Video").assertIsDisplayed()
    }

    @Test
    fun aVideoWithoutRoomForThePlayerOpensInYouTube() {
        showNodes(GuideNode.YouTubeNode("owl"), width = 200)
        compose.onNodeWithContentDescription("Play Video").performClick()
        assertEquals(listOf("https://www.youtube.com/watch?v=owl"), opened)
    }

    @Test
    fun aTableThatFitsDoesNotScroll() {
        showNodes(GuideNode.Table(listOf(row("Owl", "Barn"), row("Fox", "Field")), isInvisible = false))
        listOf("Owl", "Barn", "Fox", "Field").forEach(::isShown)
        compose.onNodeWithText("Swipe to see more columns").assertDoesNotExist()
    }

    @Test
    fun aWideTableScrollsWithArrows() {
        val long = "A long text about owls that live in the barn next to the moon farm. "
        showNodes(
            GuideNode.Table(
                listOf(
                    List(5) {
                        text(long + it)
                    }.map { GuideNode.TableCell(listOf(it)) }
                ),
                isInvisible = false
            )
        )
        isShown("Swipe to see more columns")
        compose.onNodeWithContentDescription("Scroll table left").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Scroll table right").performClick()
        compose.onNodeWithContentDescription("Scroll table left").assertIsEnabled()
    }

    @Test
    fun aTableCanHoldEverythingAGuideHas() {
        val inner = GuideNode.Table(listOf(row("Inside")), isInvisible = true)
        val icon = GuideNode.Paragraph(
            listOf(TextSpan("Cross", iconUrl = "https://example.com/x.png")),
            isHeader = true
        )
        val cells = listOf(inner, icon, picture("barn"), GuideNode.YouTubeNode("owl"), GuideNode.TagNode("New", "#1af"))
        showNodes(
            GuideNode.Table(listOf(cells.map { GuideNode.TableCell(listOf(it), isIconOnly = true) }), false),
            GuideNode.Table(listOf(row("Joined")), isInvisible = true, joinsPrevious = true)
        )
        isShown("Inside")
        isShown("Joined")
    }

    @Test
    fun cardsLeadToTheirTrophyOrGuide() {
        showNodes(
            GuideNode.RoadmapGrid(
                listOf("Platinum", "Silver", "Bronze").mapIndexed { index, type ->
                    GuideNode.RoadmapTrophy("Owl $type", "Find it", type, "#$type", isEarned = index == 0)
                }
            ),
            GuideNode.LinkedGuide("Fox guide", "All foxes", "https://example.com/fox"),
            GuideNode.LinkedGuide("Bat guide", "", "https://example.com/bat")
        )
        listOf("Owl Platinum", "Owl Bronze", "Fox guide", "Bat guide").forEach {
            compose.onNodeWithText(it).performClick()
        }
        isShown("All foxes")
        assertEquals(listOf("#Platinum", "#Bronze", "https://example.com/fox", "https://example.com/bat"), opened)
    }

    @Test
    fun theOverviewLeadsToTheTrophies() {
        val trophies = listOf("Platinum", "Gold", "Silver", "Bronze").map {
            GuideNode.CategoryTrophy("Owl $it", if (it == "Bronze") "" else "#$it", it, isEarned = it == "Gold")
        }
        val stats = listOf(GuideNode.StatTag("3/10", "Difficulty", "#1af"))
        showGuide(
            GuideNode.SectionHeader("Overview", "overview"),
            GuideNode.GuideInfoBox(stats, listOf(GuideNode.CategoryGroup("Missable", "red", trophies)), "info")
        )
        listOf("Overview", "3/10", "DIFFICULTY", "MISSABLE").forEach(::isShown)
        trophies.forEach { compose.onNodeWithText(it.name).performClick() }
        assertEquals(listOf("#Platinum", "#Gold", "#Silver"), opened)
    }

    @Test
    fun aTrophyShowsAllItsParts() {
        showGuide(trophy("Owl", false, text("Look up"), text("Look down")), trophy("Fox", true))
        listOf("Owl", "Look up", "Look down", "Fox").forEach(::isShown)
        assertEquals(2, compose.onAllNodesWithContentDescription("Trophy Image").fetchSemanticsNodes().size)
    }

    @Test
    fun aTappedPictureOpensWithTheOthersNextToIt() {
        showGuide(trophy("Owl", false, picture("a"), picture("b")), GuideNode.GenericBox(listOf(picture("c"))))
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Guide Image").fetchSemanticsNodes().size == 3
        }
        clickPicture(1)
        clickPicture(2)
        compose.onNodeWithContentDescription("Trophy Image").performClick()
        val (a, b, c) = listOf("a", "b", "c").map { "https://example.com/$it.png" }
        assertEquals(listOf(listOf(a, b) to 1, listOf(c) to 0, listOf("https://example.com/icon.png") to 0), pictures)
    }
}
