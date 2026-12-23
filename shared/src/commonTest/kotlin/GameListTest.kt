import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.test.runTest
import repository.PageError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Loading more games while scrolling. All HTML here is made up. */
class GameListTest {

    private fun game(name: String) = GameListRow(name, "PS5", "0%", "", "/trophies/$name/farmer_1", "", "", "")
    private fun page(vararg names: String, hasMore: Boolean) = GamesPage(names.map(::game), hasMore)
    private fun GameList.titles() = games.map { it.title }

    private val moreRow = """<tr><td><a class=\"title\" href=\"#\">Load more games</a></td></tr>"""
    private fun json(rows: String) = """{"success":true,"html":"$rows"}"""
    private fun row(name: String) = """<tr><td><a class=\"title\" href=\"/trophies/$name/farmer_1\">$name</a></td></tr>\n"""

    @Test
    fun readsAFurtherPage() {
        val page = ProfileRepository().parseMoreGames(json(row("moon-farm") + row("sun-farm") + moreRow))
        assertEquals(listOf("moon-farm", "sun-farm"), page.games.map { it.title })
        assertTrue(page.hasMore)
    }

    @Test
    fun theLastPageHasNoMoreRow() {
        assertFalse(ProfileRepository().parseMoreGames(json(row("moon-farm"))).hasMore)
        assertEquals(GamesPage(emptyList(), hasMore = false), ProfileRepository().parseMoreGames(json("")))
    }

    @Test
    fun anythingButAListOfGamesIsUnreadable() {
        for (answer in listOf("<title>Just a moment</title>", "[]", "{}", """{"html":null}""", """{"html":{}}""")) {
            assertFailsWith<PageError.Unreadable>(answer) { ProfileRepository().parseMoreGames(answer) }
        }
    }

    @Test
    fun asksForThePageOfThatProfile() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/farmer_1", request.url.encodedPath)
            assertEquals("1", request.url.parameters["ajax"])
            respond(json(row("game-on-page-${request.url.parameters["page"]}")))
        })
        val page = ProfileRepository(client).fetchMoreGames("/farmer_1", 3)
        assertEquals(listOf("game-on-page-3"), page.games.map { it.title })
    }

    @Test
    fun addsPageAfterPageUntilTheLast() = runTest {
        val pages = mapOf(2 to page("c", hasMore = true), 3 to page("d", hasMore = false))
        val list = GameList(page("a", "b", hasMore = true)) { pages.getValue(it) }

        list.loadNext()
        assertEquals(listOf("a", "b", "c"), list.titles())
        assertTrue(list.canLoadMore)

        list.loadNext()
        assertEquals(listOf("a", "b", "c", "d"), list.titles())
        assertFalse(list.canLoadMore)
    }

    @Test
    fun skipsGamesThatMovedToTheNextPage() = runTest {
        val list = GameList(page("a", "b", hasMore = true)) { page("b", "c", hasMore = true) }
        list.loadNext()
        assertEquals(listOf("a", "b", "c"), list.titles())
    }

    @Test
    fun stopsWhenAPageBringsNothingNew() = runTest {
        val list = GameList(page("a", hasMore = true)) { page("a", hasMore = true) }
        list.loadNext()
        assertFalse(list.canLoadMore)
    }

    @Test
    fun keepsTheGamesAfterAFailureAndRetriesTheSamePage() = runTest {
        val asked = mutableListOf<Int>()
        val list = GameList(page("a", hasMore = true)) {
            asked += it
            if (asked.size == 1) throw PageError.HttpStatus(429)
            page("b", hasMore = false)
        }

        list.loadNext()
        assertEquals(listOf("a"), list.titles())
        assertIs<PageError.HttpStatus>(list.error)
        assertFalse(list.canLoadMore, "waits for the user instead of asking again and again")

        list.retry()
        assertTrue(list.canLoadMore)
        list.loadNext()
        assertEquals(listOf("a", "b"), list.titles())
        assertNull(list.error)
        assertEquals(listOf(2, 2), asked)
    }
}
