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
data class SavedGuide(
    val url: String,
    val title: String,
    val earnedTrophyNames: List<String>,
    val savedAt: Long,
    /** Also keeps the pictures, and the guide itself until the user removes it. */
    val hasPictures: Boolean = false,
    /** Missing in what older versions saved. */
    val openTrophyNames: List<String> = emptyList()
) {
    /** Whether each trophy of the game is earned; empty if the guide was not opened from a game. */
    val trophies: Map<String, Boolean>
        get() = openTrophyNames.associateWith { false } + earnedTrophyNames.associateWith { true }
}

/** [savedAt] is the time of the copy, or null for a guide that was just loaded. */
class OpenedGuide(val nodes: List<GuideNode>, val savedAt: Long?)

/**
 * Keeps the text of the guides opened last on the device, for reading without a connection, and all of the guides that
 * the user has chosen, with pictures. The pages are files in [directory]; the list of them is in [settings].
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
        trophies: Map<String, Boolean>,
        client: HttpClient = NetworkClient.client
    ): OpenedGuide {
        val url = guideUrl.substringBefore("#")
        return try {
            loadPage(client, url) { html ->
                val nodes = GuideRepository.readGuide(html)
                if (isEnabled) {
                    val (earned, open) = trophies.keys.partition { trophies[it] == true }
                    save(SavedGuide(url, nodes.shortTitle(), earned, now(), openTrophyNames = open), html)
                }
                OpenedGuide(nodes, savedAt = null)
            }
        } catch (e: PageError) {
            withContext(Dispatchers.Default) { read(url) } ?: throw e
        }
    }

    /** Known from opening the guide through its game; a link does not tell them. */
    fun trophies(guideUrl: String): Map<String, Boolean> = find(guideUrl)?.trophies.orEmpty()

    fun isKept(guideUrl: String): Boolean = find(guideUrl)?.hasPictures == true

    /**
     * Keeps a guide on the device with all pictures in [nodes], and returns how many of them could not be loaded.
     * Loads only what is missing. [onProgress] is not called if that is nothing.
     */
    suspend fun keepPictures(
        guideUrl: String,
        nodes: List<GuideNode>,
        client: HttpClient = pictureClient,
        onProgress: (done: Int, total: Int) -> Unit
    ): Int = withContext(Dispatchers.Default) {
        val guide = find(guideUrl) ?: return@withContext 0
        change(guide.copy(hasPictures = true))
        pictures(guide).load(nodes.pictureUrls(), client, onProgress)
    }

    /** How many of the pictures in [nodes] are not on the device yet. */
    suspend fun missingPictures(guideUrl: String, nodes: List<GuideNode>): Int = withContext(Dispatchers.Default) {
        val saved = find(guideUrl)?.let(::pictures)
        nodes.pictureUrls().count { saved?.has(it) != true }
    }

    /** The guide stays on the device as long as it is one of the last. */
    fun removePictures(guideUrl: String) {
        val guide = find(guideUrl) ?: return
        change(guide.copy(hasPictures = false))
        pictures(guide).delete()
        guides = guides.withoutOldOnes()
        deleteFilesExcept(guides)
    }

    /** Removes the guide from the device, with its pictures. */
    fun remove(guideUrl: String) {
        val guide = find(guideUrl) ?: return
        pictures(guide).delete()
        guides = guides - guide
        deleteFilesExcept(guides)
    }

    /** How many bytes the guide takes on the device, with its pictures. */
    fun size(guideUrl: String): Long {
        val guide = find(guideUrl) ?: return 0
        return (SystemFileSystem.metadataOrNull(file(guide.url))?.size ?: 0) + pictures(guide).size()
    }

    fun hasPicture(url: String): Boolean = guides.any { it.hasPictures && pictures(it).has(url) }

    fun picture(url: String): ByteArray? =
        guides.filter { it.hasPictures }.firstNotNullOfOrNull { pictures(it).read(url) }

    fun clear() {
        try {
            if (SystemFileSystem.exists(picturesDirectory)) {
                SystemFileSystem.list(picturesDirectory).forEach { SavedPictures(it).delete() }
                SystemFileSystem.delete(picturesDirectory)
            }
        } catch (_: IOException) {
            // A picture is still being written; the next time tries again.
        }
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
        val kept = guide.copy(hasPictures = isKept(guide.url))
        guides = (listOf(kept) + guides.filter { it.url != guide.url }).withoutOldOnes()
        deleteFilesExcept(guides)
    }

    private fun List<SavedGuide>.withoutOldOnes(): List<SavedGuide> {
        val last = filter { !it.hasPictures }.take(limit)
        return filter { it.hasPictures || it in last }
    }

    private fun find(guideUrl: String) = guides.find { it.url == guideUrl.substringBefore("#") }

    private fun change(guide: SavedGuide) {
        guides = guides.map { if (it.url == guide.url) guide else it }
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

    private val picturesDirectory = Path("$directory-pictures")

    private fun pictures(guide: SavedGuide) = SavedPictures(Path(picturesDirectory, file(guide.url).name))

    private fun file(url: String) = Path(directory, url.substringAfter("://").replace(Regex("[^A-Za-z0-9]+"), "-"))

    companion object {
        const val MAX_GUIDES = 5
        private const val KEY = "saved_guides"
    }
}

/** Without the session, because guides show pictures of other sites too. */
private val pictureClient by lazy { HttpClient() }

val savedGuides by lazy { SavedGuides(AppSettings.settings, Path(filesPath, "guides")) }

/** Without the name of the website. */
private fun List<GuideNode>.shortTitle() =
    filterIsInstance<GuideNode.GuideTitle>().firstOrNull()?.title.orEmpty().substringBefore(" • ").trim()
