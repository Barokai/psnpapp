import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Filtering the saved game list on the device. All games here are made up. */
class OfflineFilterTest {
    private fun game(title: String, platform: String, progress: Int, hasPlatinum: Boolean = false) =
        GameListRow(title, platform, "$progress%", "", "/trophies/$title/me", "", "", "", hasPlatinum)

    private val games = listOf(
        game("night Train", "PS5", 9),
        game("Moon Farm", "PS4 VR", 100, hasPlatinum = true),
        game("Paper Boats", "PS4 PS3 Vita", 80, hasPlatinum = true),
        game("Lantern Hill", "PS5 PC", 100)
    )

    private fun titles(filter: GameFilter) = games.filteredBy(filter)?.map { it.title }
    private fun titles(platform: PlatformFilter) = titles(GameFilter(platform))
    private fun titles(completion: CompletionFilter) = titles(GameFilter(completion = completion))

    @Test
    fun findsTheGamesOfAPlatform() {
        assertEquals(listOf("night Train", "Lantern Hill"), titles(PlatformFilter.PS5))
        assertEquals(listOf("Moon Farm", "Paper Boats"), titles(PlatformFilter.PS4))
        assertEquals(listOf("Paper Boats"), titles(PlatformFilter.PS3))
        assertEquals(listOf("Paper Boats"), titles(PlatformFilter.VITA))
        assertEquals(listOf("Moon Farm"), titles(PlatformFilter.VR))
    }

    @Test
    fun findsGamesByCompletion() {
        assertEquals(listOf("Moon Farm", "Lantern Hill"), titles(CompletionFilter.COMPLETE))
        assertEquals(listOf("night Train", "Paper Boats"), titles(CompletionFilter.INCOMPLETE))
        assertEquals(listOf("night Train"), titles(CompletionFilter.NEITHER))
        assertEquals(listOf("Moon Farm", "Paper Boats"), titles(CompletionFilter.PLATINUM))
        assertEquals(listOf("Paper Boats"), titles(CompletionFilter.PLATINUM_ONLY))
    }

    @Test
    fun combinesFilters() {
        assertEquals(listOf("Paper Boats"), titles(GameFilter(PlatformFilter.PS4, CompletionFilter.PLATINUM_ONLY)))
    }

    @Test
    fun ordersTheGames() {
        assertEquals(games, games.filteredBy(GameFilter()))
        assertEquals(
            listOf("Lantern Hill", "Moon Farm", "night Train", "Paper Boats"),
            titles(GameFilter(order = GameOrder.ALPHABETICAL))
        )
        assertEquals(
            listOf("Moon Farm", "Lantern Hill", "Paper Boats", "night Train"),
            titles(GameFilter(order = GameOrder.PERCENT))
        )
    }

    @Test
    fun doesNotKnowTheOrderOfTheLastTrophies() {
        assertNull(titles(GameFilter(order = GameOrder.LAST_TROPHY)))
    }
}
