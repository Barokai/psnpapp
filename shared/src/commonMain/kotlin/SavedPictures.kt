package repository

import deleteFile
import deleteFilesIn
import filesIn
import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import loadImage
import readFile
import replaceFile

/** How many pictures are loaded at the same time, so as not to flood the sites. */
private const val PARALLEL_LOADS = 4

/** The pictures of one guide, as files in [directory]. */
internal class SavedPictures(private val directory: Path) {
    fun has(url: String): Boolean = SystemFileSystem.exists(file(url))

    fun read(url: String): ByteArray? = readFile(file(url)) { it.readByteArray() }

    /**
     * Makes [directory] hold exactly the pictures at [urls] and returns how many could not be loaded.
     * [onProgress] gets the number of pictures that are done, but only if some are missing at first.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun load(urls: List<String>, client: HttpClient, onProgress: (done: Int, total: Int) -> Unit): Int {
        deleteFilesIn(directory, except = urls.mapTo(mutableSetOf()) { file(it).name })
        val missing = urls.filterNot(::has)
        if (missing.isEmpty()) return 0
        var done = urls.size - missing.size
        var failed = 0
        onProgress(done, urls.size)
        missing.asFlow().flatMapMerge(PARALLEL_LOADS) { flow { emit(save(it, client)) } }.collect { isSaved ->
            if (!isSaved) failed++
            onProgress(++done, urls.size)
        }
        return failed
    }

    fun delete() {
        deleteFilesIn(directory)
        deleteFile(directory)
    }

    /** How many bytes all pictures take. */
    fun size(): Long = filesIn(directory).sumOf { SystemFileSystem.metadataOrNull(it)?.size ?: 0 }

    private suspend fun save(url: String, client: HttpClient): Boolean {
        val bytes = loadImage(url, client) ?: return false
        return replaceFile(file(url)) { it.write(bytes) }
    }

    /** Written the way the image library has the address, and with a hash, because long names are cut. */
    private fun file(url: String): Path {
        val address = Url(url).toString()
        val name = address.substringAfter("://").replace(Regex("[^A-Za-z0-9]+"), "-").takeLast(80)
        return Path(directory, "$name-${address.hashCode().toUInt().toString(16)}")
    }
}
