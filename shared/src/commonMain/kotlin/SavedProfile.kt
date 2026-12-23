import kotlin.time.Clock
import kotlinx.io.files.Path
import kotlinx.serialization.Serializable

@Serializable
data class ProfileCopy(val profile: ProfileOverview, val savedAt: Long)

/** The game list as last loaded, in a file at [path], for looking at it without a connection. */
class SavedProfile(path: Path, private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }) {
    private val file = JsonFile(path, ProfileCopy.serializer())

    /** [games] are the ones loaded so far. Unless that [isComplete], those from earlier are kept behind them. */
    fun store(profile: ProfileOverview, games: List<GameListRow>, isComplete: Boolean) {
        val earlier = if (isComplete) null else load()?.profile?.takeIf { it.psnId == profile.psnId }
        val loaded = games.mapTo(mutableSetOf()) { it.gameIdUrl }
        val all = games + earlier?.games?.games.orEmpty().filter { it.gameIdUrl !in loaded }
        val gamesAreMissing = !isComplete && earlier?.games?.hasMore != false
        file.store(ProfileCopy(profile.copy(games = GamesPage(all, hasMore = gamesAreMissing)), now()))
    }

    fun load(): ProfileCopy? = file.load()

    fun clear() = file.clear()
}

val savedProfile by lazy { SavedProfile(Path(filesPath, "profile.json")) }
