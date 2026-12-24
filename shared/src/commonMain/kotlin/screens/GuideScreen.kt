package screens

import AppSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.FullscreenPictures
import components.GuidePlaceholder
import components.GuideSearch
import components.GuideSearchBar
import components.HideEarnedSwitch
import components.KeepGuideButton
import components.KeepGuideNotice
import components.LocalGuideSearch
import components.OnBack
import components.PageErrorMessage
import components.SavedCopyNotice
import components.SearchField
import components.earnedText
import components.hexColor
import components.rememberKeptGuide
import components.rememberPage
import components.renderGuideNodes
import components.secondaryText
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
import repository.trophyIndex
import repository.withoutEarned

/**
 * [guideUrl] may end with the anchor of a section, which is shown first. So is the trophy [trophyName], if given.
 * [trophies] tells which ones are earned in the game the guide was opened from.
 */
class GuideScreen(val guideUrl: String, val trophies: Map<String, Boolean>, val trophyName: String? = null) : Screen {
    /** A guide can be opened from another guide: without its own key it would show the state of that one. */
    override val key = "guide $guideUrl"

    /** List index and offset of the linked section, or else of the place where reading stopped last time. */
    private fun startPlace(nodes: List<GuideNode>, anchorIndexes: Map<String, Int>): Pair<Int, Int>? {
        trophyName?.let(nodes::trophyIndex)?.let { return it to 0 }
        anchorIndexes[guideUrl.substringAfter("#", "")]?.let { return it to 0 }
        return guidePlaces[guideUrl]?.let { anchorIndexes.indexOf(it) to it.offset }
    }

    @OptIn(androidx.compose.material.ExperimentalMaterialApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val page = rememberPage { savedGuides.open(guideUrl, trophies) }
        val guideNodes = page.content?.nodes
        val keptGuide = rememberKeptGuide(guideUrl, page.content)
        var localHideEarned by remember {
            mutableStateOf(AppSettings.hideEarnedTrophies && trophies[trophyName] != true)
        }
        var showTocMenu by remember { mutableStateOf(false) }
        val coroutineScope = rememberCoroutineScope()
        val pinnedTitleHeight = with(LocalDensity.current) { 72.dp.roundToPx() }
        var openedPictures by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }

        val pullRefreshState = rememberPullRefreshState(
            refreshing = page.isReloading,
            onRefresh = page::reload
        )

        val search = remember { GuideSearch() }

        // Native offline-ready data filtering mapped precisely to the local toggle
        val filteredNodes = remember(guideNodes, localHideEarned) {
            val markedNodes = guideNodes?.markEarned(trophies)
            if (localHideEarned) markedNodes?.withoutEarned() else markedNodes
        }

        val docTitleNode = guideNodes?.firstOrNull { it is GuideNode.GuideTitle } as? GuideNode.GuideTitle
        val appBarTitle = docTitleNode?.title ?: "Trophy guide"
        val tocNode = filteredNodes?.firstOrNull { it is GuideNode.TableOfContents } as? GuideNode.TableOfContents

        val anchorIndexMap = remember(filteredNodes) { filteredNodes.orEmpty().anchorIndexes() }

        // Only the first list with content knows where to start; its state then survives like any other.
        val listState = key(filteredNodes != null) {
            val start = remember { startPlace(filteredNodes.orEmpty(), anchorIndexMap) }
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

        LaunchedEffect(filteredNodes, search.input) { search.find(filteredNodes.orEmpty()) }
        LaunchedEffect(search.current) {
            // Below the pinned title, which would cover the text.
            search.current?.let { listState.scrollToItem(it.item, if (it.paragraph == null) 0 else -pinnedTitleHeight) }
        }
        OnBack(enabled = search.isOpen) { search.close() }

        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        val followLink: (String) -> Unit = { link ->
            when (val target = resolveGuideLink(link, guideUrl)) {
                is GuideLink.Page -> uriHandler.openUri(target.url)

                is GuideLink.Guide -> navigator?.push(GuideScreen(target.url, trophies))

                is GuideLink.Section -> anchorIndexMap[target.anchor]?.let { index ->
                    coroutineScope.launch { listState.animateScrollToItem(index) }
                }
            }
        }

        CompositionLocalProvider(LocalGuideSearch provides search.state) {
            Box(modifier = Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
                Column(Modifier.fillMaxSize()) {
                    TopAppBar(
                        title = {
                            val input = search.input
                            if (input != null) {
                                SearchField(input, "Search this guide") { search.input = it }
                            } else {
                                Text(
                                    text = appBarTitle,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { navigator?.pop() }) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            if (search.isOpen) {
                                IconButton(onClick = search::close) {
                                    Icon(Icons.Default.Close, contentDescription = "Close search")
                                }
                                return@TopAppBar
                            }
                            if (guideNodes != null) {
                                IconButton(onClick = { search.open(listState.firstVisibleItemIndex) }) {
                                    Icon(Icons.Default.Search, contentDescription = "Search")
                                }
                            }
                            if (guideNodes != null && savedGuides.isEnabled) KeepGuideButton(keptGuide, guideNodes)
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
                                        val colors = MaterialTheme.colors
                                        val txtColor = if (tocItem.isEarned) colors.earnedText else colors.onSurface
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
                    if (search.isOpen) {
                        GuideSearchBar(search)
                    } else {
                        HideEarnedSwitch(localHideEarned) { localHideEarned = it }
                    }

                    Divider()

                    page.error?.let { PageErrorMessage(it, page::reload) }
                    page.content?.savedAt?.let { SavedCopyNotice(it, page::reload) }
                    KeepGuideNotice(keptGuide)
                    if (trophyName != null && guideNodes != null && guideNodes.trophyIndex(trophyName) == null) {
                        Text(
                            "This guide has no section for “$trophyName”.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.body2,
                            color = MaterialTheme.colors.secondaryText
                        )
                    }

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
                                    onOpenPictures = { urls, index -> openedPictures = urls to index }
                                )
                            }

                            // Floating scroll to top button
                            val showButton by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
                            if (showButton) {
                                androidx.compose.material.FloatingActionButton(
                                    onClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                        .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 48.dp),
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

                openedPictures?.let { (urls, index) ->
                    FullscreenPictures(urls, index, onClose = { openedPictures = null })
                }
            }
        }
    }
}
