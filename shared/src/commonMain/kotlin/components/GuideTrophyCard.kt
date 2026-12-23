package components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import repository.GuideNode

private val GuideNode.TrophyGroup.background
    @Composable get() = with(MaterialTheme.colors) { if (isEarned) earnedCard else card }
private val GuideNode.TrophyGroup.border
    @Composable get() = with(MaterialTheme.colors) {
        BorderStroke(1.dp, if (isEarned) earnedCardBorder else cardBorder)
    }

/** Stays pinned while the trophy's text scrolls, so it only holds what is needed to recognize the trophy. */
@Composable
internal fun TrophyTitle(node: GuideNode.TrophyGroup, onImageClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = 4.dp,
        backgroundColor = node.background,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        border = node.border
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KamelImage(
                resource = { asyncPainterResource(data = node.img) },
                contentDescription = "Trophy Image",
                modifier = Modifier.size(40.dp).clickable { onImageClick(node.img) }
            )
            Text(
                text = node.name,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                style = MaterialTheme.typography.h6.copy(
                    textDecoration = if (node.isEarned) TextDecoration.LineThrough else null
                ),
                color = if (node.isEarned) MaterialTheme.colors.earnedTitle else MaterialTheme.colors.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Column(horizontalAlignment = Alignment.End) {
                if (node.completionRate.isNotEmpty()) {
                    Text(
                        text = node.completionRate,
                        style = MaterialTheme.typography.body2,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.secondaryText
                    )
                }
                if (node.rarityText.isNotEmpty()) {
                    Text(
                        text = node.rarityText.uppercase(),
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.mutedText
                    )
                }
            }
            Box(
                modifier = Modifier.padding(
                    start = 8.dp
                ).size(18.dp).background(trophyTypeColor(node.rarity), shape = CircleShape)
            )
        }
    }
}

@Composable
internal fun TrophyDescription(node: GuideNode.TrophyGroup) {
    Text(
        text = node.description,
        modifier = Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.body2,
        color = with(MaterialTheme.colors) { if (node.isEarned) earnedText else mutedText }
    )
}

/** One piece of the trophy's card; together the pieces look like a single card below its title. */
@Composable
internal fun TrophyPart(node: GuideNode.TrophyGroup, isLast: Boolean, content: @Composable () -> Unit) {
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
