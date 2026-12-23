import kotlin.time.Clock
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ProfileCopy(val profile: ProfileOverview, val savedAt: Long)

/** The game list as last loaded, in [file], for looking at it without a connection. */
class SavedProfile(private val file: Path, private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }) {
    /** [games] are the ones loaded so far. Unless that [isComplete], those from earlier are kept behind them. */
    fun store(profile: ProfileOverview, games: List<GameListRow>, isComplete: Boolean) {
        val earlier = if (isComplete) null else load()?.profile?.takeIf { it.psnId == profile.psnId }
        val loaded = games.mapTo(mutableSetOf()) { it.gameIdUrl }
        val all = games + earlier?.games?.games.orEmpty().filter { it.gameIdUrl !in loaded }
        write(ProfileCopy(profile.copy(games = GamesPage(all, hasMore = false)), now()))
    }

    fun load(): ProfileCopy? = try {
        if (SystemFileSystem.exists(file)) {
            Json.decodeFromString<ProfileCopy>(SystemFileSystem.source(file).buffered().use { it.readString() })
        } else {
            null
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) { // written by another version
        null
    }

    fun clear() {
        try {
            SystemFileSystem.delete(file, mustExist = false)
        } catch (_: IOException) {
            // The next profile replaces it.
        }
    }

    /** Replaces the file only when the new one is complete. If that fails, the old copy stays. */
    private fun write(copy: ProfileCopy) {
        try {
            file.parent?.let { SystemFileSystem.createDirectories(it) }
            val unfinished = Path("$file.part")
            SystemFileSystem.sink(unfinished).buffered().use { it.writeString(Json.encodeToString(copy)) }
            SystemFileSystem.atomicMove(unfinished, file)
        } catch (_: IOException) {
            // No space left, for example.
        }
    }
}

val savedProfile by lazy { SavedProfile(Path(filesPath, "profile.json")) }
