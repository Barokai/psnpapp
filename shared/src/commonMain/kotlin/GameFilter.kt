import io.ktor.http.ParametersBuilder
import io.ktor.http.formUrlEncode

/** One choice in a filter menu; [value] is what the site calls it. */
interface FilterOption {
    val label: String
    val value: String
}

enum class PlatformFilter(override val label: String, override val value: String) : FilterOption {
    ALL("All platforms", "all"),
    PS5("PlayStation 5", "ps5"),
    PS4("PlayStation 4", "ps4"),
    PS3("PlayStation 3", "ps3"),
    VITA("PlayStation Vita", "vita"),
    VR("PlayStation VR", "psvr"),
}

enum class CompletionFilter(override val label: String, override val value: String) : FilterOption {
    ALL("Any completion", "all"),
    COMPLETE("100%", "complete"),
    INCOMPLETE("Not 100%", "incomplete"),
    NEITHER("Not 100% or platinum", "very-incomplete"),
    PLATINUM("Platinum", "platinum"),
    PLATINUM_ONLY("Platinum, not 100%", "platinum-only"),
}

enum class GameOrder(override val label: String, override val value: String) : FilterOption {
    LAST_PLAYED("Last played", "last-played"),
    LAST_TROPHY("Last trophy", "last-trophy"),
    ALPHABETICAL("Alphabetical", "a-z"),
    PERCENT("Percent", "percent"),
}

/** Which games the list shows, and in which order. The default is what the profile page starts with. */
data class GameFilter(
    val platform: PlatformFilter = PlatformFilter.ALL,
    val completion: CompletionFilter = CompletionFilter.ALL,
    val order: GameOrder = GameOrder.LAST_PLAYED,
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
