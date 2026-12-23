import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SiteLinkTest {
    @Test
    fun opensGuides() {
        val guide = "https://psnprofiles.com/guide/12-moon-farm-guide"
        for (link in listOf(guide, "http://psnprofiles.com/guide/12-moon-farm-guide", "$guide?from=chat", "$guide/")) {
            assertEquals(SiteLink.Guide(guide), siteLink(link))
        }
        assertEquals(
            SiteLink.Guide("$guide#5-seeds"),
            siteLink("https://www.psnprofiles.com/guide/12-moon-farm-guide#5-seeds")
        )
    }

    @Test
    fun opensGamesWithATitleFromTheAddress() {
        assertEquals(
            SiteLink.Game("Moon Farm 2", "/trophies/7-moon-farm-2/Some_One"),
            siteLink("https://psnprofiles.com/trophies/7-moon-farm-2/Some_One?order=date")
        )
        assertEquals(
            SiteLink.Game("Moon Farm", "/trophies/7-moon-farm"),
            siteLink("https://psnprofiles.com/trophies/7-moon-farm")
        )
    }

    @Test
    fun leavesOtherAddressesAlone() {
        for (link in listOf(
            "https://psnprofiles.com/guides",
            "https://psnprofiles.com/login",
            "https://psnprofiles.com.example.org/guide/12-moon-farm-guide",
            "https://example.org/guide/12-moon-farm-guide",
            "https://example.org/?https://psnprofiles.com/guide/12-moon-farm-guide",
            "javascript:alert(1)"
        )) {
            assertNull(siteLink(link), link)
        }
    }
}
