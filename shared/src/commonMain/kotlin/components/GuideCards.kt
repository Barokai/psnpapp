package components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import repository.GuideNode

@Composable
internal fun GuideSectionTitle(title: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        elevation = 4.dp,
        backgroundColor = MaterialTheme.colors.sectionHeader,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.h6,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

/** Difficulty, hours and playthroughs, and the trophies by category. */
@Composable
internal fun GuideInfoCard(node: GuideNode.GuideInfoBox, onAnchorClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
        elevation = 2.dp,
        backgroundColor = MaterialTheme.colors.card,
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)) {
            StatsRow(node.stats)
            Spacer(Modifier.height(16.dp))
            node.categories.forEach { CategoryRow(it, onAnchorClick) }
        }
    }
}

@Composable
private fun StatsRow(stats: List<GuideNode.StatTag>) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        stats.forEach { stat ->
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryRow(category: GuideNode.CategoryGroup, onAnchorClick: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        val parsedCatColor = hexColor(category.colorHex, fallback = Color.DarkGray)
        Box(
            modifier = Modifier.background(
                parsedCatColor,
                shape = RoundedCornerShape(4.dp)
            ).padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                category.name.uppercase(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.caption
            )
        }
        Spacer(Modifier.width(8.dp))
        FlowRow(
            modifier = Modifier.weight(1f).padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            category.trophies.forEach { trophy ->
                CategoryTrophy(trophy, onClick = { onAnchorClick(trophy.anchor) })
            }
        }
    }
}

@Composable
private fun CategoryTrophy(trophy: GuideNode.CategoryTrophy, onClick: () -> Unit) {
    val txtColor =
        with(MaterialTheme.colors) {
            if (trophy.isEarned) earnedText else secondaryText
        }
    val txtStyle = if (trophy.isEarned) TextDecoration.LineThrough else null
    Row(
        modifier = Modifier.clickable(enabled = trophy.anchor.isNotEmpty()) { onClick() }.padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).background(trophyDotColor(trophy.rarity), CircleShape))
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

/** The trophies of a roadmap step, two in a row. */
@Composable
internal fun RoadmapTrophies(node: GuideNode.RoadmapGrid, onAnchorClick: (String) -> Unit) {
    val chunks = node.trophies.chunked(2)
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        chunks.forEach { chunk ->
            Row(modifier = Modifier.fillMaxWidth()) {
                chunk.forEach { t ->
                    RoadmapTrophyCard(t, Modifier.weight(1f), onClick = { onAnchorClick(t.anchor) })
                }
                if (chunk.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RoadmapTrophyCard(trophy: GuideNode.RoadmapTrophy, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.padding(4.dp).clickable(onClick = onClick),
        elevation = 2.dp,
        backgroundColor = with(MaterialTheme.colors) { if (trophy.isEarned) earnedCard else card },
        shape = RoundedCornerShape(4.dp),
        border = if (trophy.isEarned) {
            BorderStroke(
                1.dp,
                MaterialTheme.colors.earnedCardBorder
            )
        } else {
            null
        }
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(12.dp).background(trophyTypeColor(trophy.rarityLabel), shape = CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    trophy.name,
                    style = MaterialTheme.typography.caption,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    trophy.desc,
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.mutedText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun LinkedGuideCard(node: GuideNode.LinkedGuide, onClick: () -> Unit) {
    Card(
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

/** Darker than [trophyDotColor], for larger dots. */
internal fun trophyTypeColor(type: String): Color = when (type) {
    "Platinum" -> Color(0xFF546E7A)
    "Gold" -> Color(0xFFFBC02D)
    "Silver" -> Color(0xFF90A4AE)
    else -> Color(0xFF8D6E63)
}

internal fun trophyDotColor(type: String): Color = when (type) {
    "Platinum" -> Color(0xFFB0BEC5)
    "Gold" -> Color(0xFFFFD700)
    "Silver" -> Color(0xFFC0C0C0)
    else -> Color(0xFFCD7F32)
}
