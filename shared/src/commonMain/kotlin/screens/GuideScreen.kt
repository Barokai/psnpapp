package screens

import AppSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.GuidePlaceholder
import components.HideEarnedSwitch
import components.PageErrorMessage
import components.SavedCopyNotice
import components.earnedText
import components.hexColor
import components.rememberPage
import components.renderGuideNodes
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import repository.GuideLink
import repository.GuideNode
import repository.anchorIndexes
import repository.guidePlaces
import repository.indexOf
import repository.markEarned
import repository.placeAt
import repository.resolveGuideLink
import repository.savedGuides
import repository.withoutEarned

/** [guideUrl] may end with the anchor of a section, which is shown first. */
class GuideScreen(val guideUrl: String, val earnedTrophyNames: List<String>) : Screen {
    /** A guide can be opened from another guide: without its own key it would show the state of that one. */
    override val key = "guide $guideUrl"

    /** List index and offset of the linked section, or else of the place where reading stopped last time. */
    private fun startPlace(anchorIndexes: Map<String, Int>): Pair<Int, Int>? {
        anchorIndexes[guideUrl.substringAfter("#", "")]?.let { return it to 0 }
        return guidePlaces[guideUrl]?.let { anchorIndexes.indexOf(it) to it.offset }
    }

    @OptIn(androidx.compose.material.ExperimentalMaterialApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val page = rememberPage { savedGuides.open(guideUrl, earnedTrophyNames) }
        val guideNodes = page.content?.nodes
        var localHideEarned by remember { mutableStateOf(AppSettings.hideEarnedTrophies) }
        var showTocMenu by remember { mutableStateOf(false) }
        val coroutineScope = rememberCoroutineScope()
        var fullscreenImageUrl by remember { mutableStateOf<String?>(null) }

        val pullRefreshState = rememberPullRefreshState(
            refreshing = page.isReloading,
            onRefresh = page::reload
        )

        // Native offline-ready data filtering mapped precisely to the local toggle
        val filteredNodes = remember(guideNodes, localHideEarned) {
            val markedNodes = guideNodes?.markEarned(earnedTrophyNames)
            if (localHideEarned) markedNodes?.withoutEarned() else markedNodes
        }

        val docTitleNode = guideNodes?.firstOrNull { it is GuideNode.GuideTitle } as? GuideNode.GuideTitle
        val appBarTitle = docTitleNode?.title ?: "Trophy guide"
        val tocNode = filteredNodes?.firstOrNull { it is GuideNode.TableOfContents } as? GuideNode.TableOfContents

        val anchorIndexMap = remember(filteredNodes) { filteredNodes.orEmpty().anchorIndexes() }

        // Only the first list with content knows where to start; its state then survives like any other.
        val listState = key(filteredNodes != null) {
            val start = remember { startPlace(anchorIndexMap) }
            rememberLazyListState(start?.first ?: 0, start?.second ?: 0)
        }
        // Whenever the list rests, because nothing tells the app before it is removed from memory.
        LaunchedEffect(anchorIndexMap, listState) {
            if (filteredNodes == null) return@LaunchedEffect
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                .drop(1)
                .collectLatest { (index, offset) ->
                    delay(300)
                    guidePlaces[guideUrl] = anchorIndexMap.placeAt(index, offset)
                }
        }

        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        val followLink: (String) -> Unit = { link ->
            when (val target = resolveGuideLink(link, guideUrl)) {
                is GuideLink.Page -> uriHandler.openUri(target.url)

                is GuideLink.Guide -> navigator?.push(GuideScreen(target.url, earnedTrophyNames))

                is GuideLink.Section -> anchorIndexMap[target.anchor]?.let { index ->
                    coroutineScope.launch { listState.animateScrollToItem(index) }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
            Column(Modifier.fillMaxSize()) {
                TopAppBar(
                    title = {
                        Text(
                            text = appBarTitle,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navigator?.pop() }) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (tocNode != null && tocNode.items.isNotEmpty()) {
                            IconButton(onClick = { showTocMenu = !showTocMenu }) {
                                Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Table of Contents")
                            }
                            DropdownMenu(
                                expanded = showTocMenu,
                                onDismissRequest = { showTocMenu = false }
                            ) {
                                tocNode.items.forEach { tocItem ->
                                    val rColor = hexColor(tocItem.colorHex)
                                    val txtColor =
                                        with(MaterialTheme.colors) { if (tocItem.isEarned) earnedText else onSurface }
                                    val txtStyle = if (tocItem.isEarned) TextDecoration.LineThrough else null
                                    DropdownMenuItem(onClick = {
                                        showTocMenu = false
                                        followLink(tocItem.anchor)
                                    }) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(8.dp).background(rColor, CircleShape))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                tocItem.name,
                                                color = txtColor,
                                                textDecoration = txtStyle,
                                                style = MaterialTheme.typography.body2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                )

                // Toggle controller dynamically localizing the hide logic physically on screen
                HideEarnedSwitch(localHideEarned) { localHideEarned = it }

                Divider()

                page.error?.let { PageErrorMessage(it, page::reload) }
                page.content?.savedAt?.let { SavedCopyNotice(it, page::reload) }

                if (filteredNodes != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            renderGuideNodes(
                                nodes = filteredNodes,
                                onAnchorClick = followLink,
                                onImageClick = { url -> fullscreenImageUrl = url }
                            )
                        }

                        // Floating scroll to top button
                        val showButton by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
                        if (showButton) {
                            androidx.compose.material.FloatingActionButton(
                                onClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).padding(bottom = 32.dp),
                                backgroundColor = MaterialTheme.colors.primary
                            ) {
                                Icon(
                                    Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Scroll to top",
                                    tint = MaterialTheme.colors.onPrimary
                                )
                            }
                        }
                    }
                } else if (page.error == null) {
                    GuidePlaceholder()
                }
            }
            PullRefreshIndicator(
                refreshing = page.isReloading,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Fullscreen Image Overlay (Lightbox)
            fullscreenImageUrl?.let { imageUrl ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.95f))
                        .clickable { fullscreenImageUrl = null },
                    contentAlignment = Alignment.Center
                ) {
                    KamelImage(
                        resource = { asyncPainterResource(data = imageUrl) },
                        contentDescription = "Fullscreen View",
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        contentScale = ContentScale.Fit,
                        onFailure = { Text("Failed to load full image", color = Color.White) },
                        onLoading = { CircularProgressIndicator(color = Color.White) }
                    )

                    // Close indicator hint
                    Text(
                        text = "Tap to close",
                        color = Color.White.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.overline,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
                    )
                }
            }
        }
    }
}
