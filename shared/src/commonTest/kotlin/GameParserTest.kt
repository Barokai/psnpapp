import kotlin.test.Test
import kotlin.test.assertEquals
import repository.GameDetails
import repository.GameRepository.parseGame
import repository.GuideRef
import repository.TrophyRow

/** All HTML here is made up: it copies the site's structure, not its content. */
class GameParserTest {

    @Test
    fun readsEarnedAndUnearnedTrophies() {
        val page = parseGame(
            """<table class="zebra">
                <tr><th>Trophies</th></tr>
                <tr class="completed">
                    <td><picture class="trophy"><img src="/t/1.png"></picture></td><td><a class="title">Seeds</a><br>Buy a seed</td>
                    <td><span class="typo-top-date"><nobr>1 Jan 2026</nobr></span></td>
                    <td><img title="Silver" src="/silver.png"></td></tr>
                <tr>
                    <td><img class="trophy" src="https://cdn.example/2.png"></td><td><a class="title">Rain</a><br>Get wet</td>
                    <td><span class="typo-top-date"><nobr>ignored</nobr></span></td></tr>
            </table>"""
        )

        assertEquals(
            listOf(
                TrophyRow("Seeds", "Buy a seed", true, "1 Jan 2026", "https://psnprofiles.com/t/1.png", "Silver"),
                TrophyRow("Rain", "Get wet", false, null, "https://cdn.example/2.png", "Unknown")
            ),
            page.trophies
        )
    }

    @Test
    fun listsEveryGuideOnceWithItsTitle() {
        fun box(href: String, title: String) =
            """<div class="guide-page-info"><a href="$href"><h3><span>$title</span></h3>Written by farmer_1 <b>7 Ratings</b></a></div>"""

        assertEquals(
            listOf(
                GuideRef("Moon Farm Trophy Guide", "https://psnprofiles.com/guide/1-moon-farm"),
                GuideRef("Night Harvest", "https://psnprofiles.com/guide/2-night-harvest")
            ),
            parseGame(
                """<ul class="navigation"><li><a href="/trophies/1">Trophies</a></li><li><a href="/guide/1-moon-farm">Trophy Guide</a></li></ul>
                ${box(
                    "https://psnprofiles.com/guide/1-moon-farm",
                    "Moon Farm Trophy Guide"
                )}${box("/guide/2-night-harvest", "Night Harvest")}
                <a href="/guides/new">Write a guide</a>"""
            ).guides
        )
    }

    @Test
    fun aGuideWithoutABoxUsesTheTextOfItsLink() {
        assertEquals(
            listOf(GuideRef("Trophy Guide", "https://psnprofiles.com/guide/1-moon-farm")),
            parseGame("""<a href="/guide/1-moon-farm">Trophy Guide</a>""").guides
        )
        assertEquals(emptyList(), parseGame("""<a href="/trophies/1">x</a>""").guides)
    }

    @Test
    fun readsProgressAndGameStats() {
        val details = parseGame(
            """<div class="game-image-holder"><picture class="game"><img src="/g/cover.png"></picture></div>
            <div><span class="platform">PS4</span><span class="platform">PS5</span>
                <ul><li class="platinum">1</li><li class="gold">2</li><li class="silver">3</li><li class="bronze">14</li></ul>
                <span class="small-info"><b>20</b> Trophies <b>1,230</b> Points</span></div>
            <table class="box"><tr><td><img class="trophy" src="/a/me.png"><a class="title">farmer_1</a>
                <span class="small-info"><b>5</b> of <b>20</b></span>
                <span class="game-rank B">B</span><div class="progress-bar"><span>25%</span></div></td></tr></table>"""
        ).details

        assertEquals(
            GameDetails(
                avatarUrl = "https://psnprofiles.com/a/me.png", username = "farmer_1",
                earnedCount = 5, totalCount = 20, rank = "B", progressPercent = 25,
                coverImageUrl = "https://psnprofiles.com/g/cover.png", platforms = listOf("PS4", "PS5"),
                platCount = 1, goldCount = 2, silverCount = 3, bronzeCount = 14,
                totalTrophies = 20, totalPoints = 1230
            ),
            details
        )
    }

    @Test
    fun aPageWithoutProgressAndStatsHasNone() {
        val nothing = GameDetails(null, null, 0, 0, null, 0, null, emptyList(), 0, 0, 0, 0, 0, 0)
        assertEquals(nothing, parseGame("<p>hi</p>").details)
        assertEquals(
            nothing.copy(rank = ""),
            parseGame(
                """<table class="box"><tr><td><span class="small-info"><b>?</b></span></td></tr></table>"""
            ).details
        )
    }

    @Test
    fun readsNumbersFromAThousandOn() {
        val details = parseGame(
            """<table class="box"><tr><td><span class="small-info"><b>75</b> of <b>1,590</b></span></td></tr></table>"""
        ).details
        assertEquals(75 to 1590, details.earnedCount to details.totalCount)
    }
}
