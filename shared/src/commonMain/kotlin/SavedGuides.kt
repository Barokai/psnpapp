package repository

import AppSettings
import NetworkClient
import com.russhwolf.settings.Settings
import filesPath
import io.ktor.client.HttpClient
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SavedGuide(val url: String, val title: String, val earnedTrophyNames: List<String>, val savedAt: Long)

/** [savedAt] is the time of the copy, or null for a guide that was just loaded. */
class OpenedGuide(val nodes: List<GuideNode>, val savedAt: Long?)

/**
 * Keeps the text of the guides opened last on the device, for reading without a connection.
 * The pages are files in [directory]; the list of them is in [settings].
 */
class SavedGuides(
    private val settings: Settings,
    private val directory: Path,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val limit: Int = MAX_GUIDES
) {
    /** Turning it off also deletes what was kept. */
    var isEnabled: Boolean
        get() = settings.getBoolean("save_guides", true)
        set(value) {
            settings.putBoolean("save_guides", value)
            if (!value) clear()
        }

    /** The guide opened last comes first. */
    var guides: List<SavedGuide>
        get() = try {
            settings.getStringOrNull(KEY)?.let { Json.decodeFromString(it) } ?: emptyList()
        } catch (_: IllegalArgumentException) { // written by another version
            emptyList()
        }
        private set(value) = settings.putString(KEY, Json.encodeToString(value))

    /** Loads the guide, or its copy if that fails. Throws [PageError] if there is no copy either. */
    suspend fun open(
        guideUrl: String,
        earnedTrophyNames: List<String>,
        client: HttpClient = NetworkClient.client
    ): OpenedGuide {
        val url = guideUrl.substringBefore("#")
        return try {
            loadPage(client, url) { html ->
                val nodes = GuideRepository.readGuide(html)
                if (isEnabled) save(SavedGuide(url, nodes.shortTitle(), earnedTrophyNames, now()), html)
                OpenedGuide(nodes, savedAt = null)
            }
        } catch (e: PageError) {
            withContext(Dispatchers.Default) { read(url) } ?: throw e
        }
    }

    fun clear() {
        settings.remove(KEY)
        deleteFilesExcept(emptyList())
    }

    /** A guide is only listed once its file is complete. If that fails, the guide is just not kept. */
    private fun save(guide: SavedGuide, html: String) {
        try {
            SystemFileSystem.createDirectories(directory)
            val unfinished = Path(directory, "unfinished")
            SystemFileSystem.sink(unfinished).buffered().use { it.writeString(html) }
            SystemFileSystem.atomicMove(unfinished, file(guide.url))
        } catch (_: IOException) {
            return
        }
        guides = (listOf(guide) + guides.filter { it.url != guide.url }).take(limit)
        deleteFilesExcept(guides)
    }

    private fun read(url: String): OpenedGuide? {
        val guide = guides.find { it.url == url } ?: return null
        return try {
            val html = SystemFileSystem.source(file(url)).buffered().use { it.readString() }
            OpenedGuide(GuideRepository.readGuide(html), guide.savedAt)
        } catch (_: IOException) {
            null
        } catch (_: PageError.Unreadable) {
            null
        }
    }

    private fun deleteFilesExcept(kept: List<SavedGuide>) {
        val keptFiles = kept.map { file(it.url).name }
        try {
            if (!SystemFileSystem.exists(directory)) return
            SystemFileSystem.list(directory).filter { it.name !in keptFiles }.forEach { SystemFileSystem.delete(it) }
        } catch (_: IOException) {
            // The next guide that is saved tries again.
        }
    }

    private fun file(url: String) = Path(directory, url.substringAfter("://").replace(Regex("[^A-Za-z0-9]+"), "-"))

    companion object {
        const val MAX_GUIDES = 5
        private const val KEY = "saved_guides"
    }
}

val savedGuides by lazy { SavedGuides(AppSettings.settings, Path(filesPath, "guides")) }

/** Without the name of the website. */
private fun List<GuideNode>.shortTitle() =
    filterIsInstance<GuideNode.GuideTitle>().firstOrNull()?.title.orEmpty().substringBefore(" • ").trim()
