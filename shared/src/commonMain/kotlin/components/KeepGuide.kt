package components

import NetworkClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.AlertDialog
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.ktor.client.HttpClient
import repository.GuideNode
import repository.OpenedGuide
import repository.SavedGuides
import repository.pictureUrls
import repository.savedGuides

private const val MANY_PICTURES = 20

/** A picture has about 200 KB, so a few are not worth a question. */
internal fun asksBeforeLoading(pictures: Int, isMetered: Boolean) = isMetered && pictures >= MANY_PICTURES

/** Whether the user keeps a guide on the device with its pictures, and how far loading them is. */
class KeptGuide(private val url: String, private val guides: SavedGuides = savedGuides) {
    var isKept by mutableStateOf(guides.isKept(url))
        private set

    /** What to tell the user, or null. */
    var message by mutableStateOf<String?>(null)
        private set

    /** Pictures that wait for the user's consent, because loading them may cost money. */
    var waitingPictures by mutableStateOf(0)
        private set

    /** Whether the user asked for the pictures since the guide was opened. */
    var isWanted by mutableStateOf(false)
        private set

    fun keep() {
        isKept = true
        isWanted = true
    }

    fun remove() {
        guides.removePictures(url)
        isKept = false
        isWanted = false
        waitingPictures = 0
        message = null
    }

    suspend fun loadPictures(
        guide: OpenedGuide,
        isMetered: () -> Boolean,
        client: HttpClient = NetworkClient.pictures
    ) {
        val missing = guides.missingPictures(url, guide.nodes)
        waitingPictures = if (!isWanted && asksBeforeLoading(missing, isMetered())) missing else 0
        if (waitingPictures > 0) return
        val failed = guides.keepPictures(url, guide.nodes, client) { done, total ->
            message = "Keeping this guide with its pictures… ($done of $total)"
        }
        message = when (failed) {
            0 -> null
            1 -> "One picture could not be loaded. Open the guide again to retry."
            else -> "$failed pictures could not be loaded. Open the guide again to retry."
        }
    }
}

/** Loads what is missing every time the guide was loaded, so an interrupted download goes on. Asks on mobile data. */
@Composable
fun rememberKeptGuide(url: String, guide: OpenedGuide?): KeptGuide {
    val kept = remember(url) { KeptGuide(url) }
    val isMetered = rememberIsMetered()
    LaunchedEffect(guide, kept.isKept, kept.isWanted) {
        if (kept.isKept && guide != null && guide.savedAt == null) kept.loadPictures(guide, isMetered)
    }
    return kept
}

@Composable
fun KeepGuideButton(guide: KeptGuide, nodes: List<GuideNode>) {
    var showMenu by remember { mutableStateOf(false) }
    var showQuestion by remember { mutableStateOf(false) }
    val isMetered = rememberIsMetered()
    val pictures = remember(nodes) { nodes.pictureUrls().size }
    if (showQuestion) LargeDownloadQuestion(pictures, onDismiss = { showQuestion = false }, onConfirm = guide::keep)
    Box {
        if (guide.isKept) {
            IconButton(onClick = { showMenu = true }) { Icon(keptIcon, "Kept on this device") }
        } else {
            IconButton(onClick = {
                if (asksBeforeLoading(pictures, isMetered())) showQuestion = true else guide.keep()
            }) { Icon(keepIcon, "Keep on this device with pictures") }
        }
        DropdownMenu(showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(onClick = {
                showMenu = false
                guide.remove()
            }) { Text("Remove from this device") }
        }
    }
}

@Composable
private fun LargeDownloadQuestion(pictures: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Load $pictures pictures?") },
        text = { Text("You seem to be on mobile data. Keeping this guide with its pictures can use a lot of it.") },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) { Text("Load now") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun KeepGuideNotice(guide: KeptGuide) {
    if (guide.waitingPictures > 0) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${guide.waitingPictures} pictures are missing. They wait because you seem to be on mobile data.",
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                style = MaterialTheme.typography.body2,
                color = MaterialTheme.colors.secondaryText
            )
            TextButton(onClick = guide::keep) { Text("Load now") }
        }
    }
    Text(
        guide.message ?: return,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        style = MaterialTheme.typography.body2,
        color = MaterialTheme.colors.secondaryText
    )
}

private val keepIcon = icon("M5,20h14v-2H5V20z M19,9h-4V3H9v6H5l7,7L19,9z")
private val keptIcon = icon("M5,18h14v2H5V18z M9.6,15.3L5,10.7l2,-2l2.6,2.6L17,4l2,2L9.6,15.3z")

/** For the list of the guides on the device. */
val guidesIcon = icon("M17,3H7C5.9,3 5,3.9 5,5v16l7,-3l7,3V5C19,3.9 18.1,3 17,3z")

private fun icon(path: String) = ImageVector.Builder(
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).addPath(addPathNodes(path), fill = SolidColor(Color.Black)).build()
