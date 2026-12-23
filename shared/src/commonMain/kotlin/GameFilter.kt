import io.ktor.http.ParametersBuilder
import io.ktor.http.formUrlEncode

/** One choice in a filter menu; [value] is what the site calls it. */
interface FilterOption {
    val label: String
    val value: String
}

enum class PlatformFilter(override val label: String, override val value: String) : FilterOption {
    ALL("All", "all"),
    PS5("PlayStation 5", "ps5"),
    PS4("PlayStation 4", "ps4"),
    PS3("PlayStation 3", "ps3"),
    VITA("PlayStation Vita", "vita"),
    VR("PlayStation VR", "psvr")
}

enum class CompletionFilter(override val label: String, override val value: String) : FilterOption {
    ALL("All", "all"),
    COMPLETE("100%", "complete"),
    INCOMPLETE("Not 100%", "incomplete"),
    NEITHER("Not 100% or platinum", "very-incomplete"),
    PLATINUM("Platinum", "platinum"),
    PLATINUM_ONLY("Platinum, not 100%", "platinum-only")
}

enum class GameOrder(override val label: String, override val value: String) : FilterOption {
    LAST_PLAYED("Last played", "last-played"),
    LAST_TROPHY("Last trophy", "last-trophy"),
    ALPHABETICAL("Alphabetical", "a-z"),
    PERCENT("Percent", "percent")
}

/** The same choice among games on the device, or null if they do not tell: when the last trophies were earned. */
fun List<GameListRow>.filteredBy(filter: GameFilter): List<GameListRow>? {
    val chosen = filter { filter.platform.matches(it) && filter.completion.matches(it) }
    return when (filter.order) {
        GameOrder.LAST_PLAYED -> chosen
        GameOrder.LAST_TROPHY -> null
        GameOrder.ALPHABETICAL -> chosen.sortedBy { it.title.lowercase() }
        GameOrder.PERCENT -> chosen.sortedByDescending { it.percent }
    }
}

private fun PlatformFilter.matches(game: GameListRow): Boolean {
    val name = if (this == PlatformFilter.VR) "VR" else value
    return this == PlatformFilter.ALL || game.platform.split(' ').any { it.equals(name, ignoreCase = true) }
}

private fun CompletionFilter.matches(game: GameListRow): Boolean {
    val isComplete = game.percent == 100
    return when (this) {
        CompletionFilter.ALL -> true
        CompletionFilter.COMPLETE -> isComplete
        CompletionFilter.INCOMPLETE -> !isComplete
        CompletionFilter.NEITHER -> !isComplete && !game.hasPlatinum
        CompletionFilter.PLATINUM -> game.hasPlatinum
        CompletionFilter.PLATINUM_ONLY -> game.hasPlatinum && !isComplete
    }
}

private val GameListRow.percent: Int get() = progress.removeSuffix("%").toIntOrNull() ?: 0

/** Which games the list shows, and in which order. The default is what the profile page starts with. */
data class GameFilter(
    val platform: PlatformFilter = PlatformFilter.ALL,
    val completion: CompletionFilter = CompletionFilter.ALL,
    val order: GameOrder = GameOrder.LAST_PLAYED
) {
    /** The query of the site's own request for a page of this list. */
    fun query(page: Int): String = ParametersBuilder().apply {
        append("ajax", "1")
        append("completion", completion.value)
        append("order", order.value)
        append("pf", platform.value)
        append("page", "$page")
    }.build().formUrlEncode()
}
