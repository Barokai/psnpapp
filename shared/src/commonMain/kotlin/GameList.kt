import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import repository.PageError

/**
 * The games whose title contains every word of [search]. The app searches by itself because the site's search
 * leaves out games and ignores further pages.
 */
fun List<GameListRow>.matching(search: String): List<GameListRow> {
    val words = search.split(' ').filter { it.isNotEmpty() }
    return if (words.isEmpty()) this else filter { game -> words.all { game.title.contains(it, ignoreCase = true) } }
}

/**
 * The games of a profile, growing page by page. [fetch] loads the page with the given number.
 * [first] is page 1; without it the list starts empty and [loadNext] loads that page too.
 */
class GameList(first: GamesPage? = null, private val fetch: suspend (Int) -> GamesPage) {
    var games by mutableStateOf(first?.games.orEmpty())
        private set
    var hasMore by mutableStateOf(first?.hasMore ?: true)
        private set

    /** Why the next page could not be loaded. Nothing more is loaded until [retry]. */
    var error by mutableStateOf<PageError?>(null)
        private set
    private var loadedPages = if (first == null) 0 else 1

    val canLoadMore: Boolean get() = hasMore && error == null

    suspend fun loadNext() {
        try {
            val next = fetch(loadedPages + 1)
            // Playing a game moves it to the top of the list, which pushes others onto the next page.
            val known = games.mapTo(mutableSetOf()) { it.gameIdUrl }
            val added = next.games.filter { known.add(it.gameIdUrl) }
            loadedPages++
            games = games + added
            hasMore = next.hasMore && added.isNotEmpty()
        } catch (e: PageError) {
            error = e
        }
    }

    fun retry() {
        error = null
    }
}
