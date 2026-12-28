package screens

import AppSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.Dot
import components.HideEarnedSwitch
import components.PageErrorMessage
import components.PullToRefresh
import components.SavedCopyNotice
import components.SavedGuideList
import components.ScrollToTop
import components.TitleBar
import components.TrophiesPlaceholder
import components.card
import components.earnedText
import components.mutedText
import components.progressCard
import components.progressName
import components.progressTrack
import components.rememberPage
import components.secondaryText
import components.trophyDotColor
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import repository.GameDetails
import repository.GamePage
import repository.GuideRef
import repository.TrophyRow
import repository.earnedByName
import repository.savedGames

class GameTrophiesScreen(private val gameTitle: String, private val gameHref: String) : Screen {
    override val key = "game $gameHref"

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val page = rememberPage { savedGames.open(gameHref) }
        var hideEarned by remember { mutableStateOf(AppSettings.hideEarnedTrophies) }
        val listState = rememberLazyListState()
        PullToRefresh(page) {
            Column(Modifier.fillMaxWidth()) {
                TitleBar(gameTitle)
                HideEarnedSwitch(hideEarned) { hideEarned = it }

                page.error?.let { PageErrorMessage(it, page::reload) }
                page.content?.savedAt?.let { SavedCopyNotice(it, page::reload) }
                if (page.error != null && page.content == null) SavedGuideList()

                val game = page.content?.page
                if (game != null) {
                    GamePageContent(game, hideEarned, listState) { guide, trophyName ->
                        navigator?.push(GuideScreen(guide.url, game.trophies.earnedByName(), trophyName))
                    }
                } else if (page.error == null) {
                    TrophiesPlaceholder()
                }
            }
            ScrollToTop(listState)
        }
    }
}

@Composable
private fun ColumnScope.GamePageContent(
    game: GamePage,
    hideEarned: Boolean,
    listState: LazyListState,
    onOpenGuide: (GuideRef, trophyName: String?) -> Unit
) {
    val firstGuide = game.guides.firstOrNull()
    if (firstGuide != null) {
        Button(
            onClick = { onOpenGuide(firstGuide, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            if (game.guides.size == 1) Text("View Trophy Guide") else GuideTitle(firstGuide)
        }
    }
    LazyColumn(modifier = Modifier.weight(1f), state = listState) {
        items(game.guides.drop(1)) { guide ->
            OutlinedButton(
                onClick = { onOpenGuide(guide, null) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                GuideTitle(guide)
            }
        }
        item {
            GameCard(game.details)
            if (game.details.username != null) ProgressCard(game.details, game.details.username)
        }
        items(game.trophies.filterNot { hideEarned && it.earned }) { trophy ->
            TrophyListRow(trophy, onOpen = firstGuide?.let { { onOpenGuide(it, trophy.name) } })
            Divider(startIndent = 16.dp)
        }
    }
}

@Composable
private fun GuideTitle(guide: GuideRef) = Text(guide.title, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** The cover of the game, its platforms and the numbers of its trophies. */
@Composable
private fun GameCard(info: GameDetails) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = 2.dp,
        backgroundColor = MaterialTheme.colors.card
    ) {
        Column {
            if (info.coverImageUrl != null) {
                KamelImage(
                    resource = { asyncPainterResource(data = info.coverImageUrl) },
                    contentDescription = "Game Cover",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row { info.platforms.forEach { PlatformLabel(it) } }
                Column(horizontalAlignment = Alignment.End) {
                    TrophyCounts(info)
                    Text(
                        "${info.totalTrophies} Trophies • ${info.totalPoints} Points",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colors.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformLabel(platform: String) {
    val shape = RoundedCornerShape(4.dp)
    Text(
        platform,
        modifier = Modifier.padding(end = 4.dp)
            .background(MaterialTheme.colors.card, shape)
            .border(1.dp, MaterialTheme.colors.mutedText, shape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        style = MaterialTheme.typography.caption,
        color = MaterialTheme.colors.secondaryText
    )
}

@Composable
private fun TrophyCounts(info: GameDetails) {
    val counts = listOf(
        "Platinum" to info.platCount,
        "Gold" to info.goldCount,
        "Silver" to info.silverCount,
        "Bronze" to info.bronzeCount
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        // Many games have no platinum trophy.
        counts.filter { (type, count) -> type != "Platinum" || count > 0 }.forEach { (type, count) ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(trophyDotColor(type))
                Text(
                    "$count",
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.mutedText
                )
            }
        }
    }
}

/** How far the user is in the game. */
@Composable
private fun ProgressCard(info: GameDetails, username: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = 2.dp,
        backgroundColor = MaterialTheme.colors.progressCard
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (info.avatarUrl != null) {
                KamelImage(
                    resource = { asyncPainterResource(data = info.avatarUrl) },
                    contentDescription = "Avatar",
                    modifier = Modifier.size(50.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    username,
                    style = MaterialTheme.typography.subtitle1,
                    color = MaterialTheme.colors.progressName,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${info.earnedCount} of ${info.totalCount} Trophies",
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colors.mutedText
                )
            }
            if (info.rank != null) Rank(info.rank)
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(100.dp)) {
                Text("🏆", style = MaterialTheme.typography.caption)
                ProgressBar(info.progressPercent)
            }
        }
    }
}

@Composable
private fun Rank(rank: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(end = 16.dp)) {
        Text(
            rank,
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colors.mutedText
        )
        Text("RANK", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.mutedText)
    }
}

@Composable
private fun ProgressBar(percent: Int) {
    Box(
        modifier = Modifier.fillMaxWidth().height(14.dp).background(MaterialTheme.colors.progressTrack),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth(percent / 100f).fillMaxHeight().background(Color(0xFF1976D2)))
        Text(
            "$percent%",
            style = MaterialTheme.typography.overline,
            color = Color.White,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

/** [onOpen] shows the trophy in a guide, or is null if the game has none. */
@Composable
private fun TrophyListRow(trophy: TrophyRow, onOpen: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(enabled = onOpen != null, onClickLabel = "Open in the guide") { onOpen?.invoke() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (trophy.imageUrl?.startsWith("http") == true) {
            KamelImage(
                resource = { asyncPainterResource(data = trophy.imageUrl) },
                contentDescription = "Trophy Image",
                modifier = Modifier.size(50.dp).padding(end = 12.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                trophy.name,
                style = MaterialTheme.typography.subtitle1,
                color = with(MaterialTheme.colors) { if (trophy.earned) primary else onSurface }
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                rowDotColor(trophy.rarity)?.let {
                    Dot(it)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(trophy.description, style = MaterialTheme.typography.caption)
            }
        }
        EarnedLabel(trophy)
    }
}

/** Null for a type the app does not know. */
private fun rowDotColor(type: String): Color? = when (type) {
    "Platinum" -> Color(0xFFE5E4E2)
    "Gold", "Silver", "Bronze" -> trophyDotColor(type)
    else -> null
}

@Composable
private fun EarnedLabel(trophy: TrophyRow) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = if (trophy.earned) "EARNED" else "Lock",
            color = with(MaterialTheme.colors) { if (trophy.earned) earnedText else mutedText },
            style = MaterialTheme.typography.overline
        )
        if (trophy.timestamp != null) {
            Text(
                text = trophy.timestamp,
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.colors.mutedText
            )
        }
    }
}
