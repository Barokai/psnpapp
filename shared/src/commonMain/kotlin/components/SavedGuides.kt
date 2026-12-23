package components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import repository.savedGuides
import screens.GuideScreen

/** The way to the guides on the device while the pages leading to them cannot be loaded. */
@Composable
fun SavedGuideList() {
    val navigator = LocalNavigator.current
    val guides = remember { savedGuides.guides }
    if (guides.isEmpty()) return
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Guides on this device", Modifier.padding(16.dp), style = MaterialTheme.typography.subtitle2)
        guides.forEach { guide ->
            Divider()
            Column(
                Modifier.fillMaxWidth()
                    .clickable { navigator?.push(GuideScreen(guide.url, guide.earnedTrophyNames)) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(guide.title, style = MaterialTheme.typography.subtitle1)
                Text(
                    "Loaded ${timeSince(guide.savedAt)}" + if (guide.hasPictures) ", kept with pictures" else "",
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colors.secondaryText
                )
            }
        }
        Divider()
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
