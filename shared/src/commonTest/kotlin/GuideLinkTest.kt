import kotlin.test.Test
import kotlin.test.assertEquals
import repository.GuideLink
import repository.resolveGuideLink

class GuideLinkTest {
    private val guide = "https://psnprofiles.com/guide/12-moon-farm-guide"

    private fun resolve(link: String) = resolveGuideLink(link, guide)

    @Test
    fun linksIntoTheOpenGuideScroll() {
        assertEquals(GuideLink.Section("5-seeds"), resolve("5-seeds"))
        assertEquals(GuideLink.Section("5-seeds"), resolve("#5-seeds"))
        assertEquals(GuideLink.Section("5-seeds"), resolve("$guide#5-seeds"))
        assertEquals(GuideLink.Section("5-seeds"), resolve("https://psnprofiles.com/guide/12-old-name#5-seeds"))
    }

    @Test
    fun otherGuidesOpenAsGuides() {
        for (url in listOf(
            "https://psnprofiles.com/guide/123-other-guide",
            "https://psnprofiles.com/guide/123-other-guide#1-overview"
        )) {
            assertEquals(GuideLink.Guide(url), resolve(url))
        }
    }

    @Test
    fun otherLinksOpenAsPages() {
        for (url in listOf(
            "https://psnprofiles.com/trophy/7-moon-farm/1-seeds",
            "https://video.example/watch?v=1#t=30",
            "https://video.example/guide/12-moon-farm",
            "https://psnprofiles.com/guides/popular"
        )) {
            assertEquals(GuideLink.Page(url), resolve(url))
        }
    }
}
