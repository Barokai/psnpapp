import kotlin.test.Test
import kotlin.test.assertEquals
import repository.GuideNode
import repository.TextSpan
import repository.pictureUrls

class PictureUrlsTest {
    private fun picture(name: String) = GuideNode.ImageNode("https://example.com/$name.png")

    @Test
    fun findsEveryPictureThatAGuideShowsOnce() {
        val cell = GuideNode.TableCell(
            listOf(
                picture("cell"),
                GuideNode.Table(listOf(listOf(GuideNode.TableCell(listOf(picture("inner"))))), false)
            )
        )
        val nodes = listOf(
            picture("top"),
            GuideNode.Paragraph(listOf(TextSpan("Dig", iconUrl = "https://example.com/button.png"), TextSpan("now"))),
            GuideNode.GenericBox(listOf(picture("box"), picture("top"))),
            GuideNode.Table(listOf(listOf(cell)), isInvisible = false),
            GuideNode.TrophyGroup(
                "", "", "https://example.com/trophy.png", "", "", "", false, "",
                listOf(
                    GuideNode.YouTubeNode("abc")
                )
            )
        )
        assertEquals(
            listOf("top.png", "button.png", "box.png", "cell.png", "inner.png", "trophy.png", "0.jpg"),
            nodes.pictureUrls().map { it.substringAfterLast("/") }
        )
    }
}
