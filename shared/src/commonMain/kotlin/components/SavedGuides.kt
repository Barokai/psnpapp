package components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import repository.SavedGuides
import repository.savedGuides
import screens.GuideScreen

/** The way to the guides on the device while the pages leading to them cannot be loaded. */
@Composable
fun SavedGuideList(saved: SavedGuides = savedGuides) {
    val navigator = LocalNavigator.current
    var guides by remember { mutableStateOf(saved.guides) }
    var sizes by remember { mutableStateOf(emptyMap<String, Long>()) }
    LaunchedEffect(guides) {
        sizes = withContext(Dispatchers.Default) { guides.associate { it.url to saved.size(it.url) } }
    }
    if (guides.isEmpty()) return
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Guides on this device", Modifier.padding(16.dp), style = MaterialTheme.typography.subtitle2)
        guides.forEach { guide ->
            Divider()
            Row(
                Modifier.fillMaxWidth()
                    .clickable { navigator?.push(GuideScreen(guide.url, guide.trophies)) }
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                    Text(guide.title, style = MaterialTheme.typography.subtitle1)
                    Text(
                        "Loaded ${timeSince(guide.savedAt)}" + if (guide.hasPictures) ", kept with pictures" else "",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colors.secondaryText
                    )
                }
                sizes[guide.url]?.let { Text(sizeText(it), style = MaterialTheme.typography.caption) }
                RemoveGuideButton(guide.title) {
                    saved.remove(guide.url)
                    guides = saved.guides
                }
            }
        }
        Divider()
    }
}

/** Asks with a menu, because loading all pictures again can take long. */
@Composable
private fun RemoveGuideButton(title: String, onRemove: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { showMenu = true }) {
            Icon(Icons.Default.Delete, "Remove $title", tint = MaterialTheme.colors.mutedText)
        }
        RemoveGuideMenu(showMenu, onClose = { showMenu = false }, onRemove)
    }
}

@Composable
internal fun RemoveGuideMenu(isOpen: Boolean, onClose: () -> Unit, onRemove: () -> Unit) {
    DropdownMenu(isOpen, onClose) {
        DropdownMenuItem(onClick = {
            onClose()
            onRemove()
        }) { Text("Remove from this device") }
    }
}

/** Says that a guide is a copy from [savedAt] and may be outdated. */
@Composable
fun SavedCopyNotice(savedAt: Long, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Offline copy, loaded ${timeSince(savedAt)}",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.secondaryText
        )
        TextButton(onClick = onRetry) { Text("Try again") }
    }
}

/** [bytes] as the file manager of a phone would show it. */
fun sizeText(bytes: Long): String {
    val kilobytes = (bytes + 999) / 1000
    val tenths = kilobytes / 100
    return when {
        kilobytes < 1000 -> "$kilobytes KB"
        tenths < 100 -> "${tenths / 10}.${tenths % 10} MB"
        else -> "${tenths / 10} MB"
    }
}

private fun timeSince(time: Long) = timeAgo(time, Clock.System.now().toEpochMilliseconds())

/** The time from [then] to [now], both in milliseconds, in words. */
fun timeAgo(then: Long, now: Long): String {
    val time = (now - then).milliseconds
    fun count(number: Long, unit: String) = if (number == 1L) "1 $unit ago" else "$number ${unit}s ago"
    return when {
        time.inWholeMinutes < 1 -> "just now"
        time.inWholeHours < 1 -> count(time.inWholeMinutes, "minute")
        time.inWholeDays < 1 -> count(time.inWholeHours, "hour")
        else -> count(time.inWholeDays, "day")
    }
}
