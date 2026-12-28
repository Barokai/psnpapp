import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** All HTML here is made up: it copies the site's structure, not its content. */
class ProfileParserTest {

    private val farmer = SignedInUser("farmer_1", "/farmer_1", "https://cdn.example/me.png")

    @Test
    fun findsTheSignedInUser() {
        assertEquals(
            SignedInUser("farmer_1", "/farmer_1", "https://psnprofiles.com/a/me.png"),
            ProfileRepository().parseSignedInUser(
                """<a class="dropdown-toggle" href="/farmer_1"><img src="/a/me.png"> farmer_1 </a>"""
            )
        )
    }

    @Test
    fun readsStatsAndGames() {
        val profile = ProfileRepository().parseProfile(
            """<ul class="profile-bar"><li class="level">42</li><li class="platinum">3</li><li class="gold"></li><li>Austria</li></ul>
            <table class="zebra">
                <tr><td><picture class="game"><img src="/g/1.png"></picture></td>
                    <td><a class="title" href="/trophies/1-moon-farm/farmer_1">Moon Farm</a>
                        <div class="small-info"><b>5</b> of <b>20</b> Trophies</div></td>
                    <td><span class="platform">PS4</span><span class="platform">PS5</span></td>
                    <td><div class="progress-bar"><span>25%</span></div></td>
                    <td class="typo-bottom">2 days ago</td></tr>
                <tr><td><a class="title" href="/more">Show more games</a></td></tr>
            </table>""",
            farmer
        )

        assertEquals("farmer_1", profile.psnId)
        assertEquals("https://cdn.example/me.png", profile.avatarUrl)
        assertEquals(listOf("Level: 42", "Plat: 3", "Austria"), profile.barStats)
        assertEquals(
            listOf(
                GameListRow(
                    title = "Moon Farm",
                    platform = "PS4 PS5",
                    progress = "25%",
                    lastPlayed = "2 days ago",
                    gameIdUrl = "/trophies/1-moon-farm/farmer_1",
                    imageUrl = "https://psnprofiles.com/g/1.png",
                    earnedTrophies = "5",
                    totalTrophies = "20",
                    hasPlatinum = false
                )
            ),
            profile.games.games
        )
        assertTrue(profile.games.hasMore)
        assertEquals("/farmer_1", profile.profileUrl)
    }

    @Test
    fun knowsWhichGamesHaveThePlatinum() {
        fun row(marks: String, name: String) = """<tr class="$marks"><td><a class="title" href="/$name">$name</a>
            <img class="icon-sprite platinum-18"><span class="platinum">18.83%</span></td></tr>"""
        val rows = row("platinum", "earned") + row("completed", "without") + row("", "open")
        val games = ProfileRepository().parseProfile("""<table class="zebra">$rows</table>""", farmer).games.games
        assertEquals(listOf("earned"), games.filter { it.hasPlatinum }.map { it.title })
    }

    @Test
    fun namesEveryStatThatHasAValue() {
        val stats = ProfileRepository().parseProfile(
            """<ul class="profile-bar"><li class="platinum">1</li><li class="gold">2</li><li class="silver">3</li>
            <li class="bronze">4</li><li class="total">10</li><li class="level">5</li><li class="plus"></li>
            <li class="silver"></li><li class="total"> </li><li></li></ul>""",
            farmer
        ).barStats
        assertEquals(listOf("Plat: 1", "Gold: 2", "Silver: 3", "Bronze: 4", "Total: 10", "Level: 5", "PS+"), stats)
    }

    @Test
    fun aGameCanLackEverythingButItsTitle() {
        val games = ProfileRepository().parseProfile(
            """<table class="zebra"><tr><th>Games</th></tr><tr><td><a class="title" href="/trophies/1-moon">Moon</a>
            <div class="small-info">No trophies</div></td></tr></table>""",
            farmer
        ).games
        assertEquals(
            GamesPage(listOf(GameListRow("Moon", "", "0%", "", "/trophies/1-moon", "", "", "", false)), false),
            games
        )
    }
}
