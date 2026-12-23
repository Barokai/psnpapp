package components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import repository.OpenedGuide
import repository.savedGuides

/** Whether the user keeps a guide on the device with its pictures, and how far loading them is. */
class KeptGuide(private val url: String) {
    var isKept by mutableStateOf(savedGuides.isKept(url))
        private set

    /** What to tell the user, or null. */
    var message by mutableStateOf<String?>(null)
        private set

    fun keep() {
        isKept = true
    }

    fun remove() {
        savedGuides.removePictures(url)
        isKept = false
        message = null
    }

    suspend fun loadPictures(guide: OpenedGuide) {
        val failed = savedGuides.keepPictures(url, guide.nodes) { done, total ->
            message = "Keeping this guide with its pictures… ($done of $total)"
        }
        message = if (failed == 0) null else "$failed pictures could not be loaded. Open the guide again to retry."
    }
}

/** Loads what is missing every time the guide was loaded, so an interrupted download goes on. */
@Composable
fun rememberKeptGuide(url: String, guide: OpenedGuide?): KeptGuide {
    val kept = remember(url) { KeptGuide(url) }
    LaunchedEffect(guide, kept.isKept) {
        if (kept.isKept && guide != null && guide.savedAt == null) kept.loadPictures(guide)
    }
    return kept
}

@Composable
fun KeepGuideButton(guide: KeptGuide) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        if (guide.isKept) {
            IconButton(onClick = { showMenu = true }) { Icon(keptIcon, "Kept on this device") }
        } else {
            IconButton(onClick = guide::keep) { Icon(keepIcon, "Keep on this device with pictures") }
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
fun KeepGuideNotice(guide: KeptGuide) {
    Text(
        guide.message ?: return,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        style = MaterialTheme.typography.body2,
        color = MaterialTheme.colors.secondaryText
    )
}

private val keepIcon = icon("M5,20h14v-2H5V20z M19,9h-4V3H9v6H5l7,7L19,9z")
private val keptIcon = icon("M5,18h14v2H5V18z M9.6,15.3L5,10.7l2,-2l2.6,2.6L17,4l2,2L9.6,15.3z")

private fun icon(path: String) = ImageVector.Builder(
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).addPath(addPathNodes(path), fill = SolidColor(Color.Black)).build()
