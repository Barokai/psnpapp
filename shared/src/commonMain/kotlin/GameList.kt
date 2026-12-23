import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import repository.PageError

/** The games of a profile, growing page by page. [fetch] loads the page with the given number; [first] is page 1. */
class GameList(first: GamesPage, private val fetch: suspend (Int) -> GamesPage) {
    var games by mutableStateOf(first.games)
        private set
    var hasMore by mutableStateOf(first.hasMore)
        private set

    /** Why the next page could not be loaded. Nothing more is loaded until [retry]. */
    var error by mutableStateOf<PageError?>(null)
        private set
    private var loadedPages = 1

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
