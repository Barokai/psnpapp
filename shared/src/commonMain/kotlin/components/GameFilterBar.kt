package components

import CompletionFilter
import FilterOption
import GameFilter
import GameOrder
import PlatformFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/** The filter menus above the game list, in one row that scrolls sideways if it has to. */
@Composable
fun GameFilterBar(filter: GameFilter, onChange: (GameFilter) -> Unit) {
    val scrollState = rememberScrollState()
    Box {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(
                scrollState
            ).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterMenu("Platform", PlatformFilter.entries, filter.platform) { onChange(filter.copy(platform = it)) }
            FilterMenu("Completion", CompletionFilter.entries, filter.completion) {
                onChange(filter.copy(completion = it))
            }
            FilterMenu(GameOrder.LAST_PLAYED.label, GameOrder.entries, filter.order) {
                onChange(filter.copy(order = it))
            }
        }
        if (scrollState.canScrollForward) EdgeShadow(toRight = true)
        if (scrollState.canScrollBackward) EdgeShadow(toRight = false)
    }
}

/** Shows the chosen option highlighted, or [title] while it is the first one, the default. */
@Composable
private fun <T : FilterOption> FilterMenu(title: String, options: List<T>, selected: T, onSelect: (T) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val isActive = selected != options.first()
    val color = if (isActive) MaterialTheme.colors.primary else MaterialTheme.colors.secondaryText
    val shape = RoundedCornerShape(16.dp)
    Box {
        Row(
            modifier = Modifier.height(32.dp).clip(shape)
                .background(if (isActive) color.copy(alpha = 0.12f) else Color.Transparent)
                .border(1.dp, if (isActive) color else MaterialTheme.colors.outline, shape)
                .clickable { isOpen = true }
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isActive) selected.label else title, style = MaterialTheme.typography.body2, color = color)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            options.forEach { option ->
                DropdownMenuItem(onClick = {
                    isOpen = false
                    onSelect(option)
                }) {
                    Text(option.label, fontWeight = if (option == selected) FontWeight.Bold else null)
                }
            }
        }
    }
}

/** Takes the place of the title in the app bar. */
@Composable
fun SearchField(text: String, placeholder: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Not when coming back to a finished search: the keyboard would cover the results.
    LaunchedEffect(Unit) { if (text.isEmpty()) focus.requestFocus() }
    TextField(
        value = text,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = TextFieldDefaults.textFieldColors(
            textColor = LocalContentColor.current,
            backgroundColor = Color.Transparent,
            cursorColor = LocalContentColor.current,
            placeholderColor = LocalContentColor.current.copy(alpha = 0.7f),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}
