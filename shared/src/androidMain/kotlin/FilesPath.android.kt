import android.content.Context

private lateinit var privateFiles: String

/** Must be called when the app starts. */
fun initFilesPath(context: Context) {
    privateFiles = context.filesDir.path
}

actual val filesPath: String get() = privateFiles
