import kotlinx.io.files.Path
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** One value kept in the file at [path]. What cannot be read counts as not there. */
class JsonFile<T : Any>(private val path: Path, private val serializer: KSerializer<T>) {
    fun load(): T? = try {
        readFile(path) { it.readString() }?.let { Json.decodeFromString(serializer, it) }
    } catch (_: IllegalArgumentException) { // written by another version
        null
    }

    fun store(value: T) {
        replaceFile(path) { it.writeString(Json.encodeToString(serializer, value)) }
    }

    fun clear() = deleteFile(path)
}
