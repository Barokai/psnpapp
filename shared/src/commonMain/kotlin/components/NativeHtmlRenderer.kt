package components

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.*
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import repository.GuideNode

fun LazyListScope.renderGuideNodes(
    nodes: List<GuideNode>,
    onAnchorClick: (String) -> Unit,
    onImageClick: (String) -> Unit
) {
    nodes.forEachIndexed { index, node ->
        when (node) {
            is GuideNode.SectionHeader -> {
                stickyHeader {
                    androidx.compose.material.Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        elevation = 4.dp,
                        backgroundColor = MaterialTheme.colors.sectionHeader,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = node.title,
                            style = MaterialTheme.typography.h6,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            is GuideNode.Paragraph -> {
                item {
                    StaticGuideNode(node, onAnchorClick, onImageClick)
                }
            }

            is GuideNode.TrophyGroup -> {
                stickyHeader { TrophyTitle(node, onImageClick) }
                // One item per part: touch stops working in the lower part of very tall items.
                item {
                    TrophyPart(node, isLast = node.details.isEmpty()) {
                        Text(
                            text = node.description,
                            modifier = Modifier.padding(vertical = 8.dp),
                            style = MaterialTheme.typography.body2,
                            color = with(MaterialTheme.colors) { if (node.isEarned) earnedText else mutedText }
                        )
                    }
                }
                itemsIndexed(node.details) { i, detail ->
                    TrophyPart(node, isLast = i == node.details.lastIndex) {
                        StaticGuideNode(detail, onAnchorClick, onImageClick, node.details.isJoinedToNext(i))
                    }
                }
            }

            is GuideNode.Table -> {
                item {
                    RenderTable(node, nodes.isJoinedToNext(index), onAnchorClick, onImageClick)
                }
            }

            is GuideNode.GenericBox -> {
                item {
                    androidx.compose.material.Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                        elevation = 1.dp,
                        backgroundColor = MaterialTheme.colors.card,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp)) {
                            StaticGuideNodes(node.details, onAnchorClick, onImageClick)
                        }
                    }
                }
            }

            is GuideNode.GuideInfoBox -> {
                item {
                    androidx.compose.material.Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                        elevation = 2.dp,
                        backgroundColor = MaterialTheme.colors.card,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)) {
                            // Top Stats
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                node.stats.forEach { stat ->
                                    val parsedColor = hexColor(stat.colorHex)
                                    Column(
                                        modifier = Modifier.weight(1f).background(parsedColor).padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            stat.top,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.h6
                                        )
                                        Text(
                                            stat.bottom.uppercase(),
                                            color = Color.White,
                                            style = MaterialTheme.typography.overline
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))

                            // Categories
                            node.categories.forEach { cat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    val parsedCatColor = hexColor(cat.colorHex, fallback = Color.DarkGray)
                                    Box(
                                        modifier = Modifier.background(
                                            parsedCatColor,
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                                        ).padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            cat.name.uppercase(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.caption
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        modifier = Modifier.weight(1f).padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        cat.trophies.forEach { trophy ->
                                            val rarityColor = when (trophy.rarity) {
                                                "Platinum" -> Color(0xFFB0BEC5)
                                                "Gold" -> Color(0xFFFFD700)
                                                "Silver" -> Color(0xFFC0C0C0)
                                                else -> Color(0xFFCD7F32)
                                            }
                                            val txtColor =
                                                with(MaterialTheme.colors) {
                                                    if (trophy.isEarned) earnedText else secondaryText
                                                }
                                            val txtStyle = if (trophy.isEarned) TextDecoration.LineThrough else null
                                            Row(
                                                modifier = Modifier.clickable(enabled = trophy.anchor.isNotEmpty()) {
                                                    onAnchorClick(trophy.anchor)
                                                }.padding(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(modifier = Modifier.size(8.dp).background(rarityColor, CircleShape))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = trophy.name,
                                                    style = MaterialTheme.typography.body2.copy(
                                                        textDecoration = txtStyle
                                                    ),
                                                    color = txtColor,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    StaticGuideNode(node, onAnchorClick, onImageClick)
                }
            }
        }
    }
}

<<<<<<< HEAD
private val GuideNode.TrophyGroup.background
    @Composable get() = with(MaterialTheme.colors) { if (isEarned) earnedCard else card }
private val GuideNode.TrophyGroup.border
    @Composable get() = with(MaterialTheme.colors) {
        BorderStroke(1.dp, if (isEarned) earnedCardBorder else cardBorder)
    }
=======
private val GuideNode.TrophyGroup.background get() = if (isEarned) Color(0xFFE8F5E9) else Color.White
private val GuideNode.TrophyGroup.border get() = BorderStroke(
    1.dp,
    if (isEarned) Color(0xFFC8E6C9) else Color(0xFFEEEEEE)
)
>>>>>>> origin/main

/** Stays pinned while the trophy's text scrolls, so it only holds what is needed to recognize the trophy. */
@Composable
private fun TrophyTitle(node: GuideNode.TrophyGroup, onImageClick: (String) -> Unit) {
    androidx.compose.material.Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = 4.dp,
        backgroundColor = node.background,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        border = node.border
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KamelImage(
                resource = asyncPainterResource(data = node.img),
                contentDescription = "Trophy Image",
                modifier = Modifier.size(40.dp).clickable { onImageClick(node.img) }
            )
            Text(
                text = node.name,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                style = MaterialTheme.typography.h6.copy(
                    textDecoration = if (node.isEarned) TextDecoration.LineThrough else null
                ),
<<<<<<< HEAD
                color = if (node.isEarned) MaterialTheme.colors.earnedTitle else MaterialTheme.colors.primary,
=======
                color = if (node.isEarned) Color(0xFF2E7D32) else MaterialTheme.colors.primary,
>>>>>>> origin/main
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Column(horizontalAlignment = Alignment.End) {
                if (node.completionRate.isNotEmpty()) {
                    Text(
                        text = node.completionRate,
                        style = MaterialTheme.typography.body2,
                        fontWeight = FontWeight.Bold,
<<<<<<< HEAD
                        color = MaterialTheme.colors.secondaryText
=======
                        color = Color.DarkGray
>>>>>>> origin/main
                    )
                }
                if (node.rarityText.isNotEmpty()) {
                    Text(
                        text = node.rarityText.uppercase(),
                        style = MaterialTheme.typography.overline,
<<<<<<< HEAD
                        color = MaterialTheme.colors.mutedText
=======
                        color = Color.Gray
>>>>>>> origin/main
                    )
                }
            }
            val rarityColor = when (node.rarity) {
                "Platinum" -> Color(0xFF546E7A)
                "Gold" -> Color(0xFFFBC02D)
                "Silver" -> Color(0xFF90A4AE)
                else -> Color(0xFF8D6E63)
            }
            Box(modifier = Modifier.padding(start = 8.dp).size(18.dp).background(rarityColor, shape = CircleShape))
        }
    }
}

/** One piece of the trophy's card; together the pieces look like a single card below its title. */
@Composable
private fun TrophyPart(node: GuideNode.TrophyGroup, isLast: Boolean, content: @Composable () -> Unit) {
    val corner = if (isLast) 8.dp else 0.dp
    val border = node.border
    Box(
        Modifier.fillMaxWidth()
            .padding(bottom = if (isLast) 12.dp else 0.dp)
            .clip(RoundedCornerShape(bottomStart = corner, bottomEnd = corner))
            .background(node.background)
            .drawWithContent {
                drawContent()
                // The outline reaches beyond the edges that continue in the next piece, where it is cut off.
                val radius = 8.dp.toPx()
                val below = if (isLast) 0f else 2 * radius
                drawRoundRect(
                    brush = border.brush,
                    topLeft = Offset(0f, -2 * radius),
                    size = Size(size.width, size.height + 2 * radius + below),
                    cornerRadius = CornerRadius(radius),
                    style = Stroke(2 * border.width.toPx())
                )
            }
            .padding(start = 6.dp, end = 6.dp, bottom = if (isLast) 8.dp else 0.dp)
    ) { content() }
}

@Composable
fun StaticGuideNodes(nodes: List<GuideNode>, onAnchorClick: (String) -> Unit, onImageClick: (String) -> Unit) {
    Column {
        nodes.forEachIndexed { index, node ->
            StaticGuideNode(node, onAnchorClick, onImageClick, nodes.isJoinedToNext(index))
        }
    }
}

@Composable
fun StaticGuideNode(
    node: GuideNode,
    onAnchorClick: (String) -> Unit,
    onImageClick: (String) -> Unit,
    joinsNext: Boolean = false
) {
    when (node) {
        is GuideNode.Paragraph -> {
            if (node.spans.isNotEmpty()) {
                val annotatedString = buildAnnotatedString {
                    for (span in node.spans) {
                        pushStringAnnotation(tag = "URL", annotation = span.link ?: "")
                        withStyle(
                            style = SpanStyle(
                                fontWeight = if (span.isBold) FontWeight.Bold else null,
                                fontStyle = if (span.isItalic) FontStyle.Italic else null,
                                color = if (span.link != null) MaterialTheme.colors.primary else Color.Unspecified,
                                textDecoration = if (span.link != null) TextDecoration.Underline else null
                            )
                        ) {
                            append(span.text)
                        }
                        pop()
                    }
                }
                ClickableText(
                    text = annotatedString,
<<<<<<< HEAD
                    style = with(MaterialTheme.typography) { if (node.isHeader) h6 else body1 }
                        .copy(color = MaterialTheme.colors.onSurface),
=======
                    style = if (node.isHeader) {
                        MaterialTheme.typography.h6
                    } else {
                        MaterialTheme.typography.body1.copy(
                            color = MaterialTheme.colors.onSurface
                        )
                    },
>>>>>>> origin/main
                    modifier = Modifier.padding(bottom = 6.dp).fillMaxWidth(),
                    onClick = { offset ->
                        annotatedString.getStringAnnotations("URL", offset, offset).firstOrNull()?.let { annotation ->
                            if (annotation.item.isNotEmpty()) {
                                onAnchorClick(annotation.item)
                            }
                        }
                    }
                )
            }
        }

        is GuideNode.ImageNode -> {
            KamelImage(
                resource = asyncPainterResource(data = node.url),
                contentDescription = "Guide Image",
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { onImageClick(node.url) },
                onFailure = { Text("Failed to load image") }
            )
        }

        is GuideNode.YouTubeNode -> {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(16 / 9f).padding(vertical = 8.dp).clickable {
                    onAnchorClick("https://www.youtube.com/watch?v=${node.videoId}")
                },
                contentAlignment = Alignment.Center
            ) {
                KamelImage(
                    resource = asyncPainterResource(data = "https://img.youtube.com/vi/${node.videoId}/0.jpg"),
                    contentDescription = "YouTube Thumbnail",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Play Button Overlay
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play Video",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp).padding(8.dp)
                    )
                }
            }
        }

        is GuideNode.TagNode -> {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .background(hexColor(node.colorHex), shape = RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(text = node.text, color = Color.White, style = MaterialTheme.typography.button)
            }
        }

        is GuideNode.RoadmapGrid -> {
            val chunks = node.trophies.chunked(2)
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                chunks.forEach { chunk ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        chunk.forEach { t ->
                            val rColor = when (t.rarityLabel) {
                                "Platinum" -> Color(0xFF546E7A)
                                "Gold" -> Color(0xFFFBC02D)
                                "Silver" -> Color(0xFF90A4AE)
                                else -> Color(0xFF8D6E63)
                            }
                            androidx.compose.material.Card(
                                modifier = Modifier.weight(1f).padding(4.dp).clickable { onAnchorClick(t.anchor) },
                                elevation = 2.dp,
                                backgroundColor = with(MaterialTheme.colors) { if (t.isEarned) earnedCard else card },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                border = if (t.isEarned) {
                                    BorderStroke(
                                        1.dp,
                                        MaterialTheme.colors.earnedCardBorder
                                    )
                                } else {
                                    null
                                }
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(12.dp).background(rColor, shape = CircleShape))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            t.name,
                                            style = MaterialTheme.typography.caption,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                        Text(
                                            t.desc,
                                            style = MaterialTheme.typography.overline,
<<<<<<< HEAD
                                            color = MaterialTheme.colors.mutedText,
=======
                                            color = Color.Gray,
>>>>>>> origin/main
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (chunk.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        is GuideNode.Table -> {
            RenderTable(node, joinsNext, onAnchorClick, onImageClick)
        }

        is GuideNode.LinkedGuide -> LinkedGuideCard(node, onClick = { onAnchorClick(node.url) })

        else -> {}
    }
}

private val cellPadding = 4.dp

/** Tables without anything between them form one block, so they are drawn without a gap. */
private fun List<GuideNode>.isJoinedToNext(index: Int): Boolean =
    this[index] is GuideNode.Table && (getOrNull(index + 1) as? GuideNode.Table)?.joinsPrevious == true

@Composable
private fun RenderTable(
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

    androidx.compose.material.Card(
        modifier = Modifier.fillMaxWidth().padding(top = margin * top, bottom = margin * bottom),
        elevation = 0.dp,
<<<<<<< HEAD
        backgroundColor = if (node.isInvisible) Color.Transparent else MaterialTheme.colors.table,
=======
        backgroundColor = if (node.isInvisible) Color.Transparent else Color(0xFFF9F9F9),
>>>>>>> origin/main
        shape = RoundedCornerShape(
            topStart = 4.dp * top,
            topEnd = 4.dp * top,
            bottomStart = 4.dp * bottom,
            bottomEnd =
                4.dp * bottom
        ),
<<<<<<< HEAD
        border = if (node.isInvisible) null else BorderStroke(1.dp, MaterialTheme.colors.cardBorder)
=======
        border = if (node.isInvisible) null else BorderStroke(1.dp, tableLine)
>>>>>>> origin/main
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
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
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

/** Shows at the edge of a scrollable row or table that there is more on that side. */
@Composable
internal fun BoxScope.EdgeShadow(toRight: Boolean) {
    val colors = listOf(Color.Transparent, MaterialTheme.colors.shadow)
    Box(Modifier.matchParentSize(), contentAlignment = if (toRight) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(
            Modifier.fillMaxHeight().width(16.dp)
                .background(Brush.horizontalGradient(if (toRight) colors else colors.reversed()))
        )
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
            val text = node.spans.joinToString("") { it.text }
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

@Composable
private fun LinkedGuideCard(node: GuideNode.LinkedGuide, onClick: () -> Unit) {
    androidx.compose.material.Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable(onClick = onClick),
        elevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colors.primary)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ANOTHER GUIDE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.mutedText)
                Text(node.title, style = MaterialTheme.typography.subtitle1, color = MaterialTheme.colors.primary)
                if (node.description.isNotEmpty()) {
                    Text(
                        node.description,
                        style = MaterialTheme.typography.body2,
                        color = MaterialTheme.colors.secondaryText
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colors.primary
            )
        }
    }
}
