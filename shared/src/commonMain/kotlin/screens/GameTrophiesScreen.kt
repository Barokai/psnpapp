package screens

import AppSettings
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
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
import components.AppBarStatusBar
import components.HideEarnedSwitch
import components.PageErrorMessage
import components.TrophiesPlaceholder
import components.card
import components.earnedText
import components.mutedText
import components.progressCard
import components.progressName
import components.progressTrack
import components.rememberPage
import components.secondaryText
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import repository.GameRepository
import repository.GuideRef

class GameTrophiesScreen(private val gameTitle: String, private val gameHref: String) : Screen {
    @OptIn(androidx.compose.material.ExperimentalMaterialApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val page = rememberPage { GameRepository.fetchGame(gameHref) }
        val trophies = page.content?.trophies
        val guides = page.content?.guides.orEmpty()
        val openGuide = { guide: GuideRef ->
            navigator?.push(GuideScreen(guide.url, trophies.orEmpty().filter { it.earned }.map { it.name }))
        }
        var localHideEarned by remember { mutableStateOf(AppSettings.hideEarnedTrophies) }
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()

<<<<<<< HEAD
        AppBarStatusBar()
=======
        SystemAppearance(MaterialTheme.colors.primary)
>>>>>>> origin/main

        val pullRefreshState = rememberPullRefreshState(
            refreshing = page.isReloading,
            onRefresh = page::reload
        )

        val filteredTrophies = if (localHideEarned) trophies?.filter { !it.earned } else trophies

        Box(modifier = Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
            Column(Modifier.fillMaxWidth()) {
                TopAppBar(
                    title = { Text(gameTitle) },
                    navigationIcon = {
                        IconButton(onClick = { navigator?.pop() }) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )

                HideEarnedSwitch(localHideEarned) { localHideEarned = it }

                page.error?.let { PageErrorMessage(it, page::reload) }

                if (filteredTrophies != null) {
                    guides.firstOrNull()?.let { guide ->
                        Button(
                            onClick = { openGuide(guide) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            if (guides.size == 1) Text("View Trophy Guide") else GuideTitle(guide)
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f), state = listState) {
                        items(guides.drop(1)) { guide ->
                            OutlinedButton(
                                onClick = { openGuide(guide) },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            ) {
                                GuideTitle(guide)
                            }
                        }
                        item {
                            page.content?.details?.let { info ->
                                // Cover Image and Stats
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    elevation = 2.dp,
<<<<<<< HEAD
                                    backgroundColor = MaterialTheme.colors.card
=======
                                    backgroundColor = Color.White
>>>>>>> origin/main
                                ) {
                                    Column {
                                        if (info.coverImageUrl != null) {
                                            Box(modifier = Modifier.fillMaxWidth().wrapContentHeight()) {
                                                KamelImage(
                                                    resource = asyncPainterResource(data = info.coverImageUrl),
                                                    contentDescription = "Game Cover",
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentScale = ContentScale.FillWidth
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Left Side: Platforms
                                            Row {
                                                info.platforms.forEach { platform ->
                                                    Box(
                                                        modifier = Modifier
<<<<<<< HEAD
                                                            .background(
                                                                MaterialTheme.colors.card,
                                                                RoundedCornerShape(4.dp)
                                                            )
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colors.mutedText,
                                                                RoundedCornerShape(4.dp)
                                                            )
=======
                                                            .background(Color.White, RoundedCornerShape(4.dp))
                                                            .border(1.dp, Color.Gray, RoundedCornerShape(4.dp))
>>>>>>> origin/main
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            platform,
                                                            style = MaterialTheme.typography.caption,
<<<<<<< HEAD
                                                            color = MaterialTheme.colors.secondaryText
=======
                                                            color = Color.DarkGray
>>>>>>> origin/main
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                }
                                            }
                                            // Right Side: Trophies
                                            Column(horizontalAlignment = Alignment.End) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (info.platCount > 0) {
                                                        Box(
                                                            modifier = Modifier.size(
                                                                10.dp
                                                            ).background(Color(0xFFB0BEC5), CircleShape)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            "${info.platCount}",
                                                            style = MaterialTheme.typography.subtitle2,
                                                            fontWeight = FontWeight.Bold,
<<<<<<< HEAD
                                                            color = MaterialTheme.colors.mutedText
=======
                                                            color = Color.Gray
>>>>>>> origin/main
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                    }
                                                    Box(
                                                        modifier = Modifier.size(
                                                            10.dp
                                                        ).background(Color(0xFFFFD700), CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        "${info.goldCount}",
                                                        style = MaterialTheme.typography.subtitle2,
                                                        fontWeight = FontWeight.Bold,
<<<<<<< HEAD
                                                        color = MaterialTheme.colors.mutedText
=======
                                                        color = Color.Gray
>>>>>>> origin/main
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Box(
                                                        modifier = Modifier.size(
                                                            10.dp
                                                        ).background(Color(0xFFC0C0C0), CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        "${info.silverCount}",
                                                        style = MaterialTheme.typography.subtitle2,
                                                        fontWeight = FontWeight.Bold,
<<<<<<< HEAD
                                                        color = MaterialTheme.colors.mutedText
=======
                                                        color = Color.Gray
>>>>>>> origin/main
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Box(
                                                        modifier = Modifier.size(
                                                            10.dp
                                                        ).background(Color(0xFFCD7F32), CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        "${info.bronzeCount}",
                                                        style = MaterialTheme.typography.subtitle2,
                                                        fontWeight = FontWeight.Bold,
<<<<<<< HEAD
                                                        color = MaterialTheme.colors.mutedText
=======
                                                        color = Color.Gray
>>>>>>> origin/main
                                                    )
                                                }
                                                Text(
                                                    "${info.totalTrophies} Trophies • ${info.totalPoints} Points",
                                                    style = MaterialTheme.typography.caption,
<<<<<<< HEAD
                                                    color = MaterialTheme.colors.mutedText
=======
                                                    color = Color.Gray
>>>>>>> origin/main
                                                )
                                            }
                                        }
                                    }
                                }

                                // Progress Bar
                                if (info.username != null) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                        elevation = 2.dp,
<<<<<<< HEAD
                                        backgroundColor = MaterialTheme.colors.progressCard
=======
                                        backgroundColor = Color(0xFFE8F0FE)
>>>>>>> origin/main
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (info.avatarUrl != null) {
                                                KamelImage(
                                                    resource = asyncPainterResource(data = info.avatarUrl),
                                                    contentDescription = "Avatar",
                                                    modifier = Modifier.size(50.dp).clip(CircleShape)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    info.username,
                                                    style = MaterialTheme.typography.subtitle1,
<<<<<<< HEAD
                                                    color = MaterialTheme.colors.progressName,
=======
                                                    color = Color(0xFF1976D2),
>>>>>>> origin/main
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "${info.earnedCount} of ${info.totalCount} Trophies",
                                                    style = MaterialTheme.typography.caption,
<<<<<<< HEAD
                                                    color = MaterialTheme.colors.mutedText
=======
                                                    color = Color.Gray
>>>>>>> origin/main
                                                )
                                            }
                                            if (info.rank != null) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier.padding(end = 16.dp)
                                                ) {
                                                    Text(
                                                        info.rank,
                                                        style = MaterialTheme.typography.h6,
                                                        fontWeight = FontWeight.Bold,
<<<<<<< HEAD
                                                        color = MaterialTheme.colors.mutedText
=======
                                                        color = Color.Gray
>>>>>>> origin/main
                                                    )
                                                    Text(
                                                        "RANK",
                                                        style = MaterialTheme.typography.overline,
<<<<<<< HEAD
                                                        color = MaterialTheme.colors.mutedText
=======
                                                        color = Color.Gray
>>>>>>> origin/main
                                                    )
                                                }
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                modifier = Modifier.width(100.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text("🏆", style = MaterialTheme.typography.caption)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(14.dp)
<<<<<<< HEAD
                                                        .background(MaterialTheme.colors.progressTrack),
=======
                                                        .background(Color(0xFFBBDEFB)),
>>>>>>> origin/main
                                                    contentAlignment = Alignment.CenterStart
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(info.progressPercent / 100f)
                                                            .fillMaxHeight()
                                                            .background(Color(0xFF1976D2))
                                                    )
                                                    Text(
                                                        "${info.progressPercent}%",
                                                        style = MaterialTheme.typography.overline,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(start = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(filteredTrophies) { trophy ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (trophy.imageUrl != null && trophy.imageUrl.startsWith("http")) {
                                    KamelImage(
                                        resource = asyncPainterResource(data = trophy.imageUrl),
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        val rColor = when (trophy.rarity) {
                                            "Bronze" -> Color(0xFFCD7F32)
                                            "Silver" -> Color(0xFFC0C0C0)
                                            "Gold" -> Color(0xFFFFD700)
                                            "Platinum" -> Color(0xFFE5E4E2)
                                            else -> Color.Transparent
                                        }
                                        if (rColor != Color.Transparent) {
                                            Box(modifier = Modifier.size(10.dp).background(rColor, shape = CircleShape))
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(trophy.description, style = MaterialTheme.typography.caption)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (trophy.earned) "EARNED" else "Lock",
<<<<<<< HEAD
                                        color = with(MaterialTheme.colors) {
                                            if (trophy.earned) earnedText else mutedText
                                        },
=======
                                        color = if (trophy.earned) Color(0xFF4CAF50) else Color.Gray,
>>>>>>> origin/main
                                        style = MaterialTheme.typography.overline
                                    )
                                    if (trophy.timestamp != null) {
                                        Text(
                                            text = trophy.timestamp,
                                            style = MaterialTheme.typography.caption,
<<<<<<< HEAD
                                            color = MaterialTheme.colors.mutedText
=======
                                            color = Color.Gray
>>>>>>> origin/main
                                        )
                                    }
                                }
                            }
                            Divider(startIndent = 16.dp)
                        }
                    }
                } else if (page.error == null) {
                    TrophiesPlaceholder()
                }
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = listState.firstVisibleItemIndex > 2,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { 50 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { 50 }),
                    modifier = Modifier.padding(16.dp)
                ) {
                    FloatingActionButton(
                        onClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                        backgroundColor = MaterialTheme.colors.primary,
<<<<<<< HEAD
                        contentColor = MaterialTheme.colors.onPrimary
=======
                        contentColor = Color.White
>>>>>>> origin/main
                    ) {
                        Icon(imageVector = Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top")
                    }
                }
            }

            PullRefreshIndicator(
                refreshing = page.isReloading,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun GuideTitle(guide: GuideRef) = Text(guide.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
