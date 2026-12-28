import kotlinx.io.IOException
import kotlinx.io.Sink
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

// Files the app keeps are copies of what the website has, so a failure never stops it: there is just no copy.

/** What [read] gets from the file at [path], or null if there is none or it cannot be read. */
internal fun <T> readFile(path: Path, read: (Source) -> T): T? = try {
    if (SystemFileSystem.exists(path)) SystemFileSystem.source(path).buffered().use(read) else null
} catch (_: IOException) {
    null
}

/** Replaces the file at [path] only when the new one is complete. If that fails, the old one stays. */
internal fun replaceFile(path: Path, write: (Sink) -> Unit): Boolean = try {
    path.parent?.let { SystemFileSystem.createDirectories(it) }
    val unfinished = Path("$path.part")
    SystemFileSystem.sink(unfinished).buffered().use(write)
    SystemFileSystem.atomicMove(unfinished, path)
    true
} catch (_: IOException) { // no space left, for example
    false
}

internal fun filesIn(directory: Path): List<Path> = try {
    if (SystemFileSystem.exists(directory)) SystemFileSystem.list(directory).toList() else emptyList()
} catch (_: IOException) {
    emptyList()
}

/** Deletes a file or an empty directory. */
internal fun deleteFile(path: Path) {
    try {
        SystemFileSystem.delete(path, mustExist = false)
    } catch (_: IOException) {
        // It is still being written, for example. The next time tries again.
    }
}

internal fun deleteFilesIn(directory: Path, except: Set<String> = emptySet()) =
    filesIn(directory).filter { it.name !in except }.forEach(::deleteFile)
