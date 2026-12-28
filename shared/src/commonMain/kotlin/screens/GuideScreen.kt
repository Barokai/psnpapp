package screens

import AppSettings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.BackButton
import components.Dot
import components.FullscreenPictures
import components.GuidePlaceholder
import components.GuideSearch
import components.GuideSearchBar
import components.HideEarnedSwitch
import components.KeepGuideButton
import components.KeepGuideNotice
import components.KeptGuide
import components.LocalGuideSearch
import components.OnBack
import components.PageErrorMessage
import components.PageState
import components.PullToRefresh
import components.SavedCopyNotice
import components.ScrollToTopButton
import components.SearchField
import components.earnedText
import components.hexColor
import components.isAwayFromTop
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
import repository.OpenedGuide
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

    /** Only the first list with content knows where to start; its state then survives like any other. */
    @Composable
    private fun rememberListState(nodes: List<GuideNode>?, anchorIndexes: Map<String, Int>): LazyListState =
        key(nodes != null) {
            val start = remember { startPlace(nodes.orEmpty(), anchorIndexes) }
            rememberLazyListState(start?.first ?: 0, start?.second ?: 0)
        }

    @Composable
    override fun Content() {
        val page = rememberPage { savedGuides.open(guideUrl, trophies) }
        val nodes = page.content?.nodes
        val keptGuide = rememberKeptGuide(guideUrl, page.content)
        var hideEarned by remember {
            mutableStateOf(AppSettings.hideEarnedTrophies && trophies[trophyName] != true)
        }
        var openedPictures by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
        val search = remember { GuideSearch() }
        val shownNodes = remember(nodes, hideEarned) { nodes?.shown(hideEarned) }
        val anchorIndexes = remember(shownNodes) { shownNodes.orEmpty().anchorIndexes() }

        val listState = rememberListState(shownNodes, anchorIndexes)
        if (shownNodes != null) RememberPlace(anchorIndexes, listState)
        ShowMatches(search, shownNodes.orEmpty(), listState)
        OnBack(enabled = search.isOpen) { search.close() }
        val followLink = rememberFollowLink(anchorIndexes, listState)

        CompositionLocalProvider(LocalGuideSearch provides search.state) {
            PullToRefresh(page) {
                Column(Modifier.fillMaxSize()) {
                    if (search.isOpen) {
                        SearchBars(search)
                    } else {
                        TopAppBar(
                            title = { Text(nodes?.title() ?: "Trophy guide", maxLines = 1, overflow = Ellipsis) },
                            navigationIcon = { BackButton() },
                            actions = {
                                if (nodes != null) GuideActions(nodes, search, keptGuide, listState)
                                TableOfContents(shownNodes.orEmpty(), followLink)
                            }
                        )
                        HideEarnedSwitch(hideEarned) { hideEarned = it }
                    }
                    Divider()

                    Notices(page)
                    KeepGuideNotice(keptGuide)
                    if (nodes != null) MissingTrophyNotice(nodes)

                    if (shownNodes != null) {
                        GuideList(listState) {
                            renderGuideNodes(shownNodes, followLink) { urls, index -> openedPictures = urls to index }
                        }
                    } else if (page.error == null) {
                        GuidePlaceholder()
                    }
                }
            }
            openedPictures?.let { (urls, index) ->
                FullscreenPictures(urls, index, onClose = { openedPictures = null })
            }
        }
    }

    private fun List<GuideNode>.shown(hideEarned: Boolean): List<GuideNode> =
        markEarned(trophies).let { if (hideEarned) it.withoutEarned() else it }

    /** Whenever the list rests, because nothing tells the app before it is removed from memory. */
    @Composable
    private fun RememberPlace(anchorIndexes: Map<String, Int>, listState: LazyListState) {
        LaunchedEffect(anchorIndexes, listState) {
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                .drop(1)
                .collectLatest { (index, offset) ->
                    delay(300)
                    guidePlaces[guideUrl] = anchorIndexes.placeAt(index, offset)
                }
        }
    }

    @Composable
    private fun rememberFollowLink(anchorIndexes: Map<String, Int>, listState: LazyListState): (String) -> Unit {
        val navigator = LocalNavigator.current
        val uriHandler = LocalUriHandler.current
        val scope = rememberCoroutineScope()
        return { link ->
            when (val target = resolveGuideLink(link, guideUrl)) {
                is GuideLink.Page -> uriHandler.openUri(target.url)

                is GuideLink.Guide -> navigator?.push(GuideScreen(target.url, trophies))

                is GuideLink.Section -> anchorIndexes[target.anchor]?.let { index ->
                    scope.launch { listState.animateScrollToItem(index) }
                }
            }
        }
    }

    @Composable
    private fun MissingTrophyNotice(nodes: List<GuideNode>) {
        if (trophyName == null || nodes.trophyIndex(trophyName) != null) return
        Text(
            "This guide has no section for “$trophyName”.",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.secondaryText
        )
    }
}

@Composable
private fun Notices(page: PageState<OpenedGuide>) {
    page.error?.let { PageErrorMessage(it, page::reload) }
    page.content?.savedAt?.let { SavedCopyNotice(it, page::reload) }
}

private fun List<GuideNode>.title(): String? = filterIsInstance<GuideNode.GuideTitle>().firstOrNull()?.title

/** Searches [nodes] for what is typed, and scrolls to the current match. */
@Composable
private fun ShowMatches(search: GuideSearch, nodes: List<GuideNode>, listState: LazyListState) {
    val pinnedTitleHeight = with(LocalDensity.current) { 72.dp.roundToPx() }
    LaunchedEffect(nodes, search.input) { search.find(nodes) }
    LaunchedEffect(search.current) {
        // Below the pinned title, which would cover the text.
        search.current?.let { listState.scrollToItem(it.item, if (it.paragraph == null) 0 else -pinnedTitleHeight) }
    }
}

@Composable
private fun GuideActions(nodes: List<GuideNode>, search: GuideSearch, keptGuide: KeptGuide, listState: LazyListState) {
    IconButton(onClick = { search.open(listState.firstVisibleItemIndex) }) {
        Icon(Icons.Default.Search, contentDescription = "Search")
    }
    if (savedGuides.isEnabled) KeepGuideButton(keptGuide, nodes)
}

/** Take the place of the title and the switch. */
@Composable
private fun SearchBars(search: GuideSearch) {
    TopAppBar(
        title = { SearchField(search.input.orEmpty(), "Search this guide") { search.input = it } },
        navigationIcon = { BackButton() },
        actions = {
            IconButton(onClick = search::close) { Icon(Icons.Default.Close, contentDescription = "Close search") }
        }
    )
    GuideSearchBar(search)
}

@Composable
private fun TableOfContents(nodes: List<GuideNode>, onOpen: (anchor: String) -> Unit) {
    val items = nodes.filterIsInstance<GuideNode.TableOfContents>().firstOrNull()?.items.orEmpty()
    if (items.isEmpty()) return
    var isOpen by remember { mutableStateOf(false) }
    IconButton(onClick = { isOpen = !isOpen }) {
        Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Table of Contents")
    }
    DropdownMenu(isOpen, onDismissRequest = { isOpen = false }) {
        items.forEach { item ->
            DropdownMenuItem(onClick = {
                isOpen = false
                onOpen(item.anchor)
            }) {
                Dot(hexColor(item.colorHex), 8.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    item.name,
                    color = with(MaterialTheme.colors) { if (item.isEarned) earnedText else onSurface },
                    textDecoration = if (item.isEarned) TextDecoration.LineThrough else null,
                    style = MaterialTheme.typography.body2
                )
            }
        }
    }
}

@Composable
private fun GuideList(listState: LazyListState, content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            content = content
        )
        val showButton by listState.isAwayFromTop()
        if (showButton) {
            ScrollToTopButton(
                listState,
                Modifier.align(Alignment.BottomEnd).padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 48.dp)
            )
        }
    }
}
