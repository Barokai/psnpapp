import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** One value kept in the file at [path]. What cannot be read counts as not there. */
class JsonFile<T : Any>(private val path: Path, private val serializer: KSerializer<T>) {
    fun load(): T? = try {
        if (SystemFileSystem.exists(path)) {
            Json.decodeFromString(serializer, SystemFileSystem.source(path).buffered().use { it.readString() })
        } else {
            null
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) { // written by another version
        null
    }

    /** Replaces the file only when the new one is complete. If that fails, the old one stays. */
    fun store(value: T) {
        try {
            path.parent?.let { SystemFileSystem.createDirectories(it) }
            val unfinished = Path("$path.part")
            SystemFileSystem.sink(unfinished).buffered().use { it.writeString(Json.encodeToString(serializer, value)) }
            SystemFileSystem.atomicMove(unfinished, path)
        } catch (_: IOException) {
            // No space left, for example.
        }
    }

    fun clear() {
        try {
            SystemFileSystem.delete(path, mustExist = false)
        } catch (_: IOException) {
            // The next value replaces it.
        }
    }
}
