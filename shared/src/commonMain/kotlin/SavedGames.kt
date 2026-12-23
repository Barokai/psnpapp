package repository

import JsonFile
import NetworkClient
import filesPath
import io.ktor.client.HttpClient
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.Serializable

/** [savedAt] is the time of the copy, or null for a game that was just loaded. */
class OpenedGame(val page: GamePage, val savedAt: Long?)

@Serializable
private data class GameCopy(val page: GamePage, val savedAt: Long)

/** Keeps the trophies of the games opened last in [directory], for looking at them without a connection. */
class SavedGames(
    private val directory: Path,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val limit: Int = MAX_GAMES
) {
    /** Loads the game, or its copy if that fails. Throws [PageError] if there is no copy either. */
    suspend fun open(gameHref: String, client: HttpClient = NetworkClient.client): OpenedGame {
        val page = try {
            GameRepository.fetchGame(gameHref, client)
        } catch (e: PageError) {
            val copy = withContext(Dispatchers.Default) { file(gameHref).load() } ?: throw e
            return OpenedGame(copy.page, copy.savedAt)
        }
        withContext(Dispatchers.Default) {
            file(gameHref).store(GameCopy(page, now()))
            removeOldOnes()
        }
        return OpenedGame(page, savedAt = null)
    }

    fun clear() = files().forEach { it.clear() }

    /** Reads the copies only if there are too many. One that cannot be read goes first. */
    private fun removeOldOnes() {
        val files = files()
        if (files.size <= limit) return
        files.sortedByDescending { it.load()?.savedAt ?: 0 }.drop(limit).forEach { it.clear() }
    }

    private fun files(): List<JsonFile<GameCopy>> = try {
        if (SystemFileSystem.exists(directory)) SystemFileSystem.list(directory).map(::jsonFile) else emptyList()
    } catch (_: IOException) {
        emptyList()
    }

    private fun file(gameHref: String) =
        jsonFile(Path(directory, gameHref.trim('/').replace(Regex("[^A-Za-z0-9_-]+"), ".")))

    private fun jsonFile(path: Path) = JsonFile(path, GameCopy.serializer())

    private companion object {
        const val MAX_GAMES = 50
    }
}

val savedGames by lazy { SavedGames(Path(filesPath, "games")) }
