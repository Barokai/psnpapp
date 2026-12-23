package repository

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.Url
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

/** How many pictures are loaded at the same time, so as not to flood the sites. */
private const val PARALLEL_LOADS = 4

/** The pictures of one guide, as files in [directory]. */
internal class SavedPictures(private val directory: Path) {
    fun has(url: String): Boolean = SystemFileSystem.exists(file(url))

    fun read(url: String): ByteArray? {
        val file = file(url)
        return try {
            if (SystemFileSystem.exists(file)) {
                SystemFileSystem.source(file).buffered().use {
                    it.readByteArray()
                }
            } else {
                null
            }
        } catch (_: IOException) {
            null
        }
    }

    /**
     * Makes [directory] hold exactly the pictures at [urls] and returns how many could not be loaded.
     * [onProgress] gets the number of pictures that are done, but only if some are missing at first.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun load(urls: List<String>, client: HttpClient, onProgress: (done: Int, total: Int) -> Unit): Int {
        deleteExcept(urls.map { file(it).name })
        val missing = urls.filter { !SystemFileSystem.exists(file(it)) }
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
        deleteExcept(emptyList())
        try {
            SystemFileSystem.delete(directory, mustExist = false)
        } catch (_: IOException) {
            // What is left is deleted when the guide is kept again, or with all others.
        }
    }

    /** How many bytes all pictures take. */
    fun size(): Long = try {
        if (SystemFileSystem.exists(directory)) {
            SystemFileSystem.list(directory).sumOf { SystemFileSystem.metadataOrNull(it)?.size ?: 0 }
        } else {
            0
        }
    } catch (_: IOException) { // removed at the same time
        0
    }

    private suspend fun save(url: String, client: HttpClient): Boolean = try {
        val response = client.get(url)
        val bytes = response.bodyAsBytes()
        if (response.status.isSuccess() && bytes.isNotEmpty()) {
            SystemFileSystem.createDirectories(directory)
            val unfinished = Path(directory, file(url).name + ".part")
            SystemFileSystem.sink(unfinished).buffered().use { it.write(bytes) }
            SystemFileSystem.atomicMove(unfinished, file(url))
            true
        } else {
            false
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) { // no connection, or no space left
        false
    }

    private fun deleteExcept(names: List<String>) {
        val kept = names.toSet()
        try {
            if (!SystemFileSystem.exists(directory)) return
            SystemFileSystem.list(directory).filter { it.name !in kept }.forEach { SystemFileSystem.delete(it) }
        } catch (_: IOException) {
            // The next time tries again.
        }
    }

    /** Written the way the image library has the address, and with a hash, because long names are cut. */
    private fun file(url: String): Path {
        val address = Url(url).toString()
        val name = address.substringAfter("://").replace(Regex("[^A-Za-z0-9]+"), "-").takeLast(80)
        return Path(directory, "$name-${address.hashCode().toUInt().toString(16)}")
    }
}
