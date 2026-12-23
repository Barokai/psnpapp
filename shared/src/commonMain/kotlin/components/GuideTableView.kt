package components

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import repository.GuideNode

private val cellPadding = 4.dp

@Composable
internal fun GuideTable(
    node: GuideNode.Table,
    joinsNext: Boolean,
    onAnchorClick: (String) -> Unit,
    onImageClick: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val cellWidth = rememberCellWidth()
    val margin = if (node.isInvisible) 0.dp else 8.dp
    val top = if (node.joinsPrevious) 0 else 1
    val bottom = if (joinsNext) 0 else 1

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = margin * top, bottom = margin * bottom),
        elevation = 0.dp,
        backgroundColor = if (node.isInvisible) Color.Transparent else MaterialTheme.colors.table,
        shape = RoundedCornerShape(
            topStart = 4.dp * top,
            topEnd = 4.dp * top,
            bottomStart = 4.dp * bottom,
            bottomEnd =
                4.dp * bottom
        ),
        border = if (node.isInvisible) null else BorderStroke(1.dp, MaterialTheme.colors.cardBorder)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val available = maxWidth.value
            val widths = remember(node, available, cellWidth) {
                readableColumnWidths(node, available, { cellWidth(it, false) }, { cellWidth(it, true) })
            }
            val isScrollable = widths.sum() > available + 1f

            Column {
                if (isScrollable) {
                    val page = with(LocalDensity.current) { available.dp.toPx() * 0.7f }
                    val canScrollRight = scrollState.value < scrollState.maxValue - 10
                    val canScrollLeft = scrollState.value > 10
                    ScrollBar(canScrollLeft, canScrollRight) { direction ->
                        scope.launch { scrollState.animateScrollBy(direction * page) }
                    }
                    Box {
                        TableRows(node, widths, Modifier.horizontalScroll(scrollState), onAnchorClick, onImageClick)
                        if (canScrollRight) EdgeShadow(toRight = true)
                        if (canScrollLeft) EdgeShadow(toRight = false)
                    }
                } else {
                    TableRows(node, widths, Modifier, onAnchorClick, onImageClick)
                }
            }
        }
    }
}

@Composable
private fun TableRows(
    node: GuideNode.Table,
    widths: List<Float>,
    modifier: Modifier,
    onAnchorClick: (String) -> Unit,
    onImageClick: (String) -> Unit
) {
    Column(modifier) {
        node.rows.forEachIndexed { rowIndex, row ->
            Row(verticalAlignment = Alignment.Top) {
                var column = 0
                row.forEach { cell ->
                    val width = widths.subList(column, column + cell.colSpan).sum()
                    column += cell.colSpan
                    Column(
                        modifier = Modifier.width(width.dp).padding(horizontal = cellPadding, vertical = 6.dp),
                        horizontalAlignment = if (cell.isIconOnly) Alignment.CenterHorizontally else Alignment.Start
                    ) {
                        StaticGuideNodes(cell.content, onAnchorClick, onImageClick)
                    }
                }
            }
            if (rowIndex < node.rows.size - 1 && !node.isInvisible) {
                Box(Modifier.width(widths.sum().dp).height(1.dp).background(MaterialTheme.colors.cardBorder))
            }
        }
    }
}

/** Shows that a table goes on sideways, with arrows to get there. */
@Composable
private fun ScrollBar(canScrollLeft: Boolean, canScrollRight: Boolean, onScroll: (direction: Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colors.scrollHint),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScrollArrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Scroll table left", canScrollLeft) { onScroll(-1) }
        Text(
            text = "Swipe to see more columns",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.caption,
            color = MaterialTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )
        ScrollArrow(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Scroll table right", canScrollRight) { onScroll(1) }
    }
}

@Composable
private fun ScrollArrow(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(width = 48.dp, height = 36.dp)) {
        Icon(icon, description, tint = if (enabled) MaterialTheme.colors.primary else MaterialTheme.colors.outline)
    }
}

/** The width in dp a cell needs: its longest word, and some room for longer text, more of it if `readable`. */
@Composable
private fun rememberCellWidth(): (cell: GuideNode.TableCell, readable: Boolean) -> Float {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val headerStyle = MaterialTheme.typography.h6
    val textStyle = MaterialTheme.typography.body1
    return remember(measurer, density, headerStyle, textStyle) {
        fun paragraphWidth(node: GuideNode.Paragraph, readable: Boolean): Float {
            val text = node.spans.joinToString("") { if (it.iconUrl != null) "WW" else it.text }
            val longestWord = text.split(' ', '\n').maxByOrNull { it.length }.orEmpty()
            val style = if (node.isHeader) headerStyle else textStyle.copy(fontWeight = FontWeight.Bold)
            val word = with(density) { measurer.measure(longestWord, style, maxLines = 1).size.width.toDp().value } + 1f
            val room = when {
                text.length <= 40 -> 0f
                !readable -> 80f
                text.length > 100 -> 140f
                else -> 110f
            }
            return maxOf(word, room)
        }

        fun cellWidth(cell: GuideNode.TableCell, readable: Boolean): Float = 2 * cellPadding.value + (
            cell.content.maxOfOrNull { node ->
                when (node) {
                    is GuideNode.Paragraph -> paragraphWidth(node, readable)
                    is GuideNode.Table -> minColumnWidths(node) { cellWidth(it, readable) }.sum()
                    is GuideNode.ImageNode -> 40f
                    is GuideNode.YouTubeNode, is GuideNode.LinkedGuide -> 120f
                    else -> 0f
                }
            } ?: 0f
            )
        ::cellWidth
    }
}
