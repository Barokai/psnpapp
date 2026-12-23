package components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import repository.GuideMatch
import repository.GuideNode
import repository.findText

/** What the texts of a guide mark, and the match that is shown at the moment. */
data class GuideSearchState(val text: String, val current: GuideMatch)

val LocalGuideSearch = compositionLocalOf<GuideSearchState?> { null }

class GuideSearch {
    /** What the search field holds, or null while it is closed. */
    var input by mutableStateOf<String?>(null)
    private var matches by mutableStateOf(emptyList<GuideMatch>())
    private var place by mutableStateOf(0)

    /** Where the user was reading: the first match shown is the next one from there. */
    private var startItem = 0

    val isOpen get() = input != null
    val current get() = matches.getOrNull(place)
    val state get() = current?.let { GuideSearchState(input.orEmpty().trim(), it) }
    val hasMatches get() = matches.isNotEmpty()
    val summary
        get() = when {
            matches.isNotEmpty() -> "${place + 1} of ${matches.size}"
            input.orEmpty().trim().length < 2 -> "Type at least two letters"
            else -> "Not found in this guide"
        }

    fun open(firstVisibleItem: Int) {
        startItem = firstVisibleItem
        input = ""
    }

    fun close() {
        input = null
        matches = emptyList()
    }

    suspend fun find(nodes: List<GuideNode>) {
        val text = input ?: return
        val found = withContext(Dispatchers.Default) { nodes.findText(text) }
        matches = found
        place = found.indexOfFirst { it.item >= startItem }.coerceAtLeast(0)
    }

    /** After the last match comes the first one again. */
    fun move(steps: Int) {
        if (matches.isNotEmpty()) place = (place + steps).mod(matches.size)
    }
}

@Composable
fun GuideSearchBar(search: GuideSearch) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            search.summary,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.secondaryText
        )
        IconButton(onClick = { search.move(-1) }, enabled = search.hasMatches) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous match")
        }
        IconButton(onClick = { search.move(1) }, enabled = search.hasMatches) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next match")
        }
    }
}
