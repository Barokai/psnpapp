import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import repository.savedGuides

/** The whole app with a made-up website: it has the structure of the real one, but no content from there. */
class ScreensUiTest : UiTest() {
    private val menu = """<meta name="csrf-token" content="t">
        <a class="dropdown-toggle" href="/farmer_1"><img src="/a.png">farmer_1</a>"""
    private val moreGames = """<tr><td><a class="title" href="/more">Show more games</a></td></tr>"""

    private fun game(name: String, percent: Int = 25) =
        """<tr><td><picture class="game"><img src="/g.png"></picture></td>
        <td><a class="title" href="/trophies/${name.filter(Char::isDigit)}-farm/farmer_1">$name</a>
        <div class="small-info"><b>5</b> of <b>20</b> Trophies</div></td><td><span class="platform">PS5</span></td>
        <td><div class="progress-bar"><span>$percent%</span></div></td><td class="typo-bottom">2 days ago</td></tr>"""

    private fun profile(games: String) =
        """<ul class="profile-bar"><li class="total">900</li><li class="platinum">3</li>
        <li class="gold">41</li><li class="silver">52</li><li class="bronze">803</li></ul><table class="zebra">$games</table>"""

    private fun json(html: String) = """{"html":"${html.replace("\"", "\\\"").replace("\n", " ")}"}"""

    private fun trophy(name: String, type: String, isEarned: Boolean) =
        """<tr class="${if (isEarned) "completed" else ""}">
        <td><picture class="trophy"><img src="/t.png"></picture></td><td><a class="title">$name</a><br>About $name</td>
        <td><span class="typo-top-date"><nobr>1 Jan 2026</nobr></span></td><td><img title="$type" src="/x.png"></td></tr>"""

    private val gamePage = """<div class="game-image-holder"><picture class="game"><img src="/c.png"></picture></div>
        <div><span class="platform">PS4</span><span class="platform">PS5</span><ul><li class="platinum">1</li><li class="gold">2</li>
        <li class="silver">3</li><li class="bronze">14</li></ul><span class="small-info"><b>20</b> <b>1,230</b></span></div>
        <table class="box"><tr><td><img class="trophy" src="/a.png"><a class="title">farmer_1</a>
        <span class="small-info"><b>5</b> of <b>20</b></span><span class="game-rank-b">B</span>
        <div class="progress-bar"><span>25%</span></div></td></tr></table>
        <table class="zebra">${trophy(
        "Seeds",
        "Silver",
        true
    )}${trophy("Rain", "Bronze", false)}${trophy("Moon", "Gold", false)}</table>
        <a href="/guide/1-farm"><h3>Farm Guide</h3></a>"""

    private fun section(number: Int, title: String, text: String) =
        """<div id="SectionContainer$number"><div id="$number-x">
        <div class="title"><h3>$title</h3></div><div class="box">$text</div></div></div>"""

    private val guidePage = "<title>Farm Guide • PSNProfiles.com</title>" +
        """<ul id="TOCWrapper"><li class="earned"><a class="icon-sprite gold" href="#2-x">Go to 2</a></li>
        <li><a href="#7-x">Go to 7</a></li></ul>""" +
        section(1, "Start", """Plant an owl. <a href="/guide/2-night">Night guide</a>""") +
        (2..9).joinToString("") { section(it, "Part $it", "Text $it<br>".repeat(9)) }

    @Before
    fun signIn() {
        AppSettings.sessionCookies = "a=b"
        Site.isOnline = true
        Site.pages = mapOf(
            "/" to menu,
            "/farmer_1" to profile((1..20).joinToString("") { game("Farm $it") } + moreGames),
            "/trophies/1-farm/farmer_1" to gamePage,
            "/guide/1-farm" to guidePage,
            "/guide/2-night" to "<title>Night Guide</title>" + section(1, "Dark", "Look for bats")
        )
    }

    @After
    fun signOut() {
        Session.signOut()
        AppSettings.hideEarnedTrophies = false
        savedGuides.isEnabled = true
        ScreenRequest.pending = null
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()
    private fun press(description: String) = compose.onNodeWithContentDescription(description).performClick()
    private fun list() = compose.onAllNodes(hasScrollToIndexAction()).onLast()
    private fun isGone(text: String) = compose.onNodeWithText(text).assertDoesNotExist()

    private fun openApp() {
        show { App() }
        waitFor("Farm 1")
    }

    private fun openGame() {
        openApp()
        click("Farm 1")
        waitFor("View Trophy Guide")
    }

    private fun openGuide() {
        openGame()
        click("View Trophy Guide")
        waitFor("Plant an owl. Night guide")
    }

    @Test
    fun theProfileShowsNumbersAndGames() {
        openApp()
        listOf("farmer_1", "Total: 900", "Plat: 3", "Farm 1").forEach(::isShown)
        assertEquals("farmer_1", lastProfile.snapshot?.psnId)
    }

    @Test
    fun moreGamesFollowAtTheEndOfTheList() {
        val more = json(game("Farm 21"))
        Site.pages += (2..3).associate { "/farmer_1?${GameFilter().query(it)}" to more }
        openApp()
        list().performScrollToNode(hasText("Farm 20"))
        compose.waitUntil(10_000) { runCatching { list().performScrollToNode(hasText("Farm 21")) }.isSuccess }
        press("Scroll to top")
        compose.waitUntil(10_000) { runCatching { isShown("Farm 1") }.isSuccess }
    }

    @Test
    fun aFailedPageOfGamesCanBeTriedAgain() {
        openApp()
        list().performScrollToNode(hasText("Farm 20"))
        waitFor("Try again")
        Site.pages += "/farmer_1?${GameFilter().query(2)}" to json(game("Farm 21"))
        click("Try again")
        compose.waitUntil(10_000) { runCatching { list().performScrollToNode(hasText("Farm 21")) }.isSuccess }
        isGone("Try again")
    }

    @Test
    fun theSearchFindsGamesAndCloses() {
        Site.pages += "/farmer_1" to profile(game("Farm 1") + game("Barn 2"))
        openApp()
        press("Search")
        compose.onNode(hasSetTextAction()).performTextInput("barn")
        isGone("Farm 1")
        isShown("Barn 2")
        press("Close search")
        isShown("Farm 1")
    }

    @Test
    fun aSearchWithoutResultLeadsBackToAllGames() {
        Site.pages += "/farmer_1" to profile(game("Farm 1"))
        openApp()
        press("Search")
        compose.onNode(hasSetTextAction()).performTextInput("moon")
        isShown("No games found.")
        click("Show all games")
        isShown("Farm 1")
    }

    @Test
    fun aFilterLoadsItsOwnGames() {
        val filter = GameFilter(completion = CompletionFilter.COMPLETE)
        Site.pages += "/farmer_1?${filter.query(1)}" to json(game("Done 7", percent = 100))
        openApp()
        click("Completion")
        click("100%")
        waitFor("Done 7")
        isGone("Farm 1")
    }

    @Test
    fun withoutAConnectionTheLastGamesAreShown() {
        savedProfile.store(
            ProfileRepository().parseProfile(profile(game("Old 5")), SignedInUser("farmer_1", "/farmer_1", null)),
            ProfileRepository().parseProfile(
                profile(game("Old 5")),
                SignedInUser("farmer_1", "/farmer_1", null)
            ).games.games,
            isComplete = false
        )
        Site.isOnline = false
        show { App() }
        waitFor("Old 5")
        isShown("Offline copy, loaded just now")
        compose.onNode(hasText("Some of your games are missing here.", substring = true)).assertIsDisplayed()
        Site.isOnline = true
        click("Try again")
        waitFor("Farm 1")
        isGone("Offline copy, loaded just now")
    }

    @Test
    fun withoutAConnectionOrCopyTheGuidesOnTheDeviceAreLeft() {
        Site.isOnline = false
        show { App() }
        waitFor("Could not reach PSNProfiles. Check your connection.")
        Site.isOnline = true
        click("Try again")
        waitFor("Farm 1")
    }

    @Test
    fun anExpiredSessionLeadsToTheLogin() {
        Site.pages += "/" to """<a href="/login">Log In</a>"""
        show { App() }
        waitFor("Sign in again")
        click("Sign in again")
        isGone("Sign in again")
        assertFalse(Session.isStored)
    }

    @Test
    fun anUpdateLoadsTheProfileAgain() {
        openApp()
        Site.pages += mapOf(
            "/xhr/update" to """<span id="update"><span class="success">Updated</span></span>""",
            "/farmer_1" to profile(game("New 9"))
        )
        press("Update Profile")
        waitFor("New 9")
    }

    @Test
    fun aRefusedUpdateSaysWhy() {
        openApp()
        Site.pages +=
            "/xhr/update" to
            """<span id="update"><center><span class="error">Error</span><br>Too soon</center></span>"""
        press("Update Profile")
        waitFor("Too soon")
        click("OK")
        isGone("Too soon")
        Site.isOnline = false
        press("Update Profile")
        waitFor("Could not reach PSNProfiles. Check your connection.")
    }

    @Test
    fun aGameShowsItsNumbersAndTrophies() {
        openGame()
        listOf(
            "PS4",
            "PS5",
            "20 Trophies • 1230 Points",
            "5 of 20 Trophies",
            "B",
            "RANK",
            "25%",
            "14"
        ).forEach(::isShown)
        listOf("Seeds", "EARNED", "1 Jan 2026", "Rain", "About Rain").forEach(::isShown)
    }

    @Test
    fun earnedTrophiesCanBeHidden() {
        openGame()
        compose.onNode(isToggleable()).performClick()
        isGone("Seeds")
        isShown("Rain")
    }

    @Test
    fun aGameWithSeveralGuidesShowsTheirNames() {
        Site.pages += "/trophies/1-farm/farmer_1" to gamePage + """<a href="/guide/2-night"><h3>Night Guide</h3></a>"""
        openApp()
        click("Farm 1")
        waitFor("Night Guide")
        isShown("Farm Guide")
        click("Night Guide")
        waitFor("Look for bats")
    }

    @Test
    fun aGameThatCannotBeLoadedSaysWhy() {
        openApp()
        click("Farm 2")
        waitFor("PSNProfiles does not have this page.")
        press("Back")
        isShown("Farm 2")
    }

    @Test
    fun aTrophyWithoutASectionInTheGuideSaysSo() {
        openGame()
        click("Rain")
        waitFor("This guide has no section for “Rain”.")
    }

    @Test
    fun linksLeadToOtherGuidesAndBack() {
        openGuide()
        compose.onNodeWithText("Plant an owl. Night guide").performFirstLinkClick()
        waitFor("Look for bats")
        press("Back")
        waitFor("Plant an owl. Night guide")
    }

    @Test
    fun aGuideCanBeSearched() {
        openGuide()
        press("Search")
        isShown("Type at least two letters")
        compose.onNode(hasSetTextAction()).performTextInput("part 7")
        waitFor("1 of 1")
        isShown("Part 7")
        press("Close search")
        isShown("Hide earned trophies")
    }

    @Test
    fun theTableOfContentsLeadsToASection() {
        openGuide()
        press("Table of Contents")
        isShown("Go to 2")
        click("Go to 7")
        isGone("Go to 2")
        isShown("Part 7")
        isGone("Plant an owl. Night guide")
    }

    @Test
    fun aGuideOpensWhereReadingStopped() {
        openGuide()
        list().performScrollToNode(hasText("Part 6"))
        compose.waitUntil(10_000) { repository.guidePlaces["https://psnprofiles.com/guide/1-farm"] != null }
        press("Back")
        waitFor("View Trophy Guide")
        click("View Trophy Guide")
        waitFor(hasContentDescription("Scroll to top"))
        isGone("Plant an owl. Night guide")
        press("Scroll to top")
        waitFor("Plant an owl. Night guide")
    }

    @Test
    fun aGuideIsAlsoThereWithoutAConnection() {
        openGuide()
        press("Back")
        press("Back")
        Site.isOnline = false
        press("Guides on this device")
        click("Farm Guide")
        waitFor("Offline copy, loaded just now")
        isShown("Plant an owl. Night guide")
    }

    @Test
    fun withoutSavedGuidesTheListExplainsItself() {
        openApp()
        press("Guides on this device")
        isShown("The guides you open are kept here.")
    }

    @Test
    fun aLinkFromAnotherAppOpensItsPage() {
        openApp()
        compose.runOnIdle { ScreenRequest.openLink("https://psnprofiles.com/guide/2-night") }
        waitFor("Look for bats")
    }

    @Test
    fun settingsAreKept() {
        openApp()
        press("Settings")
        val (hide, save) = compose.onAllNodes(isToggleable()).run { onFirst() to onLast() }
        hide.assertIsOff().performClick()
        save.assertIsOn().performClick()
        hide.assertIsOn()
        assertTrue(AppSettings.hideEarnedTrophies)
        assertFalse(savedGuides.isEnabled)
        click("Dark")
        assertEquals(components.ThemeChoice.DARK, AppSettings.theme)
        click("System")
        press("Back")
        compose.onNode(hasContentDescription("Guides on this device")).assertDoesNotExist()
    }

    @Test
    fun theAppTellsAboutItself() {
        openApp()
        press("Settings")
        click("About this app")
        compose.onNodeWithText("github.com/Barokai/psnpapp").performScrollTo().performClick()
        val opened = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW to "https://github.com/Barokai/psnpapp", opened.action to opened.dataString)
        press("Back")
        isShown("Settings")
    }

    @Test
    fun loggingOutForgetsEverything() {
        openApp()
        press("Settings")
        compose.onNodeWithText("Log out").performScrollTo().performClick()
        isGone("Settings")
        assertFalse(Session.isStored)
        assertNull(lastProfile.snapshot)
        assertNull(savedProfile.load())
    }
}
