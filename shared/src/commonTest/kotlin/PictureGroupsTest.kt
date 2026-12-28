import kotlin.test.Test
import kotlin.test.assertEquals
import repository.GuideNode
import repository.pictureGroups

class PictureGroupsTest {
    private fun picture(name: String) = GuideNode.ImageNode("https://example.com/$name")
    private fun section(name: String) = GuideNode.SectionHeader(name, name)
    private fun box(vararg names: String) = GuideNode.GenericBox(names.map(::picture))
    private fun trophy(vararg names: String) =
        GuideNode.TrophyGroup("", "", "https://example.com/icon", "", "", "", false, "", names.map(::picture))

    private fun groups(vararg nodes: GuideNode) =
        nodes.toList().pictureGroups().map { group -> group.joinToString("") { it.substringAfterLast("/") } }

    @Test
    fun picturesOfASectionBelongTogether() {
        assertEquals(
            listOf("abc", "abc", "abc", "d", "d"),
            groups(section("1"), box("a", "b"), picture("c"), section("2"), box("d"))
        )
    }

    @Test
    fun eachTrophyHasItsOwnPicturesWithoutItsIcon() {
        assertEquals(
            listOf("a", "a", "bc", "d", "e"),
            groups(section("1"), box("a"), trophy("b", "c"), trophy("d"), box("e"))
        )
    }

    @Test
    fun picturesInTablesCountInTheOrderTheyAreShown() {
        val inner = GuideNode.Table(listOf(listOf(GuideNode.TableCell(listOf(picture("b"))))), isInvisible = true)
        val row = listOf(GuideNode.TableCell(listOf(picture("a"), inner)), GuideNode.TableCell(listOf(picture("c"))))
        assertEquals(listOf("abcd", "abcd"), groups(GuideNode.Table(listOf(row), isInvisible = false), picture("d")))
    }

    @Test
    fun aRepeatedPictureCountsOnceAndIconsOfTheSiteDoNotCount() {
        val icon = GuideNode.ImageNode("https://psnprofiles.com/lib/img/icons/40-gold.png")
        assertEquals(listOf("ab", "ab", "ab"), groups(box("a", "b"), icon, picture("a")))
    }

    @Test
    fun picturesBeforeATrophyStayInTheirSection() {
        assertEquals(listOf("ab", "ab", "ab", "c"), groups(section("1"), box("a"), picture("b"), trophy("c")))
    }
}
