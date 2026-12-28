package screens

import GameFilter
import GameList
import GameListRow
import GamesPage
import ProfileOverview
import ProfileRepository
import UpdateStatus
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.Dot
import components.EdgeShadow
import components.GameFilterBar
import components.GamesPlaceholder
import components.LoadPage
import components.OnBack
import components.PageErrorMessage
import components.PageState
import components.PullToRefresh
import components.SavedCopyNotice
import components.SavedGuideList
import components.ScrollToTop
import components.SearchField
import components.guidesIcon
import components.secondaryText
import components.trophyDotColor
import components.userMessage
import filteredBy
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lastProfile
import matching
import repository.PageError
import repository.savedGuides
import savedProfile

/** Keeps the loaded games while a game or guide is open, so coming back lands at the same place. */
private class ProfileModel : ScreenModel {
    /** [savedAt] is the time of the copy on the device, or null for a profile that was just loaded. */
    class Content(
        val profile: ProfileOverview,
        val savedAt: Long? = null,
        private val fetch: suspend (GameFilter, Int) -> GamesPage
    ) {
        /** Lists stay loaded until the profile is loaded again: the site blocks apps that ask too often. */
        private val lists = mutableMapOf<GameFilter, GameList>()

        /** The copy only has the games that were loaded before. */
        val gamesAreMissing = savedAt != null && profile.games.hasMore

        fun games(filter: GameFilter): GameList = lists.getOrPut(filter) {
            val first = when {
                savedAt != null -> profile.games.games.filteredBy(filter)?.let { GamesPage(it, hasMore = false) }
                filter == GameFilter() -> profile.games
                else -> null
            }
            GameList(first) { fetch(filter, it) }
        }
    }

    val page = PageState<Content>()

    /** What to say while the site updates the profile, or null if it does not. */
    var updateStatus by mutableStateOf<String?>(null)
        private set

    /** Why the last update did not work, until the user has read it. */
    var updateProblem by mutableStateOf<String?>(null)

    var filter by mutableStateOf(GameFilter())

    /** What the search field holds, or null while it is closed. */
    var searchText by mutableStateOf<String?>(null)

    suspend fun fetch(): Content {
        val repository = ProfileRepository()
        fun content(profile: ProfileOverview, savedAt: Long? = null) = Content(profile, savedAt) { filter, number ->
            repository.fetchGames(profile.profileUrl, filter, number)
        }
        return try {
            content(repository.fetchProfileOverview().also(lastProfile::store))
        } catch (e: PageError) {
            // With games on the screen already, or signed out, the message helps more than the copy.
            if (page.content != null || e is PageError.SignedOut) throw e
            val copy = withContext(Dispatchers.Default) { savedProfile.load() } ?: throw e
            content(copy.profile, copy.savedAt)
        }
    }

    /** Lets the site look for new trophies, then loads the profile again. */
    fun update() {
        if (updateStatus != null) return
        updateProblem = null
        updateStatus = UPDATING
        screenModelScope.launch {
            // Two pages at once could each get a new session, and the site accepts the update only in the last one.
            snapshotFlow { page.isLoading }.first { !it }
            try {
                val result = ProfileRepository().updateProfile { updateStatus = "$UPDATING (${it.lowercase()})" }
                when (result) {
                    is UpdateStatus.Done -> page.reload()
                    is UpdateStatus.Refused -> updateProblem = result.reason
                    is UpdateStatus.Waiting -> updateProblem = "PSNProfiles needs longer. Pull down to refresh later."
                }
            } catch (e: PageError) {
                // Loading the profile fails for the same reason and offers to sign in again.
                if (e is PageError.SignedOut) page.reload() else updateProblem = e.userMessage()
            } finally {
                updateStatus = null
            }
        }
    }
}

private const val UPDATING = "Updating your profile…"

/** How many games before the end of the list the next page is loaded. */
private const val LOAD_AHEAD = 15

class ProfileScreen : Screen {
    @Composable
    override fun Content() {
        val model = rememberScreenModel { ProfileModel() }
        val page = model.page
        LoadPage(page, model::fetch)
        val content = page.content
        SaveGames(content)
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        val show = { filter: GameFilter, searchText: String? ->
            model.filter = filter
            model.searchText = searchText
            coroutineScope.launch { listState.scrollToItem(0) }
            Unit
        }
        OnBack(enabled = model.searchText != null) { show(model.filter, null) }

        Column(Modifier.fillMaxWidth()) {
            ProfileBar(model, content?.profile, onSearch = { show(model.filter, it) })
            Notices(model)
            val games = content?.games(model.filter)
            if (games != null) {
                PullToRefresh(page) {
                    Column(Modifier.fillMaxSize()) {
                        ProfileStats(content.profile.barStats)
                        Divider()
                        GameFilterBar(model.filter) { show(it, model.searchText) }
                        Divider()
                        Games(content, games, model.searchText.orEmpty(), listState) { show(GameFilter(), null) }
                    }
                    ScrollToTop(listState)
                }
            } else if (page.error == null) {
                GamesPlaceholder()
            }
        }
    }
}

/** The user's name, or the search field while [ProfileModel.searchText] is not null. */
@Composable
private fun ProfileBar(model: ProfileModel, profile: ProfileOverview?, onSearch: (String?) -> Unit) {
    val searchText = model.searchText
    if (searchText != null) {
        TopAppBar(
            title = { SearchField(searchText, "Search your games", onSearch) },
            actions = {
                IconButton(onClick = { onSearch(null) }) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close search")
                }
            }
        )
    } else {
        TopAppBar(title = { UserName(profile) }, actions = { ProfileActions(model, profile != null, onSearch) })
    }
}

@Composable
private fun UserName(profile: ProfileOverview?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (profile?.avatarUrl != null) {
            KamelImage(
                resource = { asyncPainterResource(data = profile.avatarUrl) },
                contentDescription = "Avatar",
                modifier = Modifier.size(32.dp).clip(CircleShape).padding(end = 8.dp)
            )
        }
        Text(profile?.psnId ?: "PSNPapp")
    }
}

@Composable
private fun ProfileActions(model: ProfileModel, hasGames: Boolean, onSearch: (String?) -> Unit) {
    val navigator = LocalNavigator.current
    if (hasGames) {
        IconButton(onClick = { onSearch("") }) {
            Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
        }
    }
    if (savedGuides.isEnabled) {
        IconButton(onClick = { navigator?.push(SavedGuidesScreen()) }) {
            Icon(guidesIcon, contentDescription = "Guides on this device")
        }
    }
    IconButton(onClick = model::update, enabled = model.updateStatus == null) {
        if (model.updateStatus == null) {
            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Update Profile")
        } else {
            CircularProgressIndicator(Modifier.size(20.dp), LocalContentColor.current, strokeWidth = 2.dp)
        }
    }
    IconButton(onClick = { navigator?.push(SettingsScreen()) }) {
        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
    }
}

/** What the user should know about the update and about how old the games are. */
@Composable
private fun Notices(model: ProfileModel) {
    val page = model.page
    model.updateStatus?.let { UpdateNotice(it) }
    model.updateProblem?.let { UpdateNotice(it, onDismiss = { model.updateProblem = null }) }
    val savedAt = page.content?.savedAt
    val error = page.error
    if (error != null) {
        PageErrorMessage(error, page::reload)
    } else if (savedAt != null) {
        SavedCopyNotice(savedAt, page::reload)
    }
    if (error != null && page.content == null) SavedGuideList()
}

@Composable
private fun ProfileStats(stats: List<String>) {
    val state = rememberLazyListState()
    Box {
        LazyRow(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(stats) { ProfileStat(it) }
        }
        if (state.canScrollForward) EdgeShadow(toRight = true)
        if (state.canScrollBackward) EdgeShadow(toRight = false)
    }
}

/** The names of the trophy types in [ProfileOverview.barStats]. */
private val trophyStats = mapOf("Plat" to "Platinum", "Gold" to "Gold", "Silver" to "Silver", "Bronze" to "Bronze")

@Composable
private fun ProfileStat(stat: String) {
    val trophyType = trophyStats[stat.substringBefore(":", missingDelimiterValue = "")]
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (trophyType != null) {
            Dot(trophyDotColor(trophyType))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = stat,
            style = MaterialTheme.typography.subtitle2,
            color = with(MaterialTheme.colors) { if (trophyType != null) secondaryText else primary }
        )
    }
}

/** The [games] that match [search], and below them what else there is to know about the list. */
@Composable
private fun ColumnScope.Games(
    content: ProfileModel.Content,
    games: GameList,
    search: String,
    listState: LazyListState,
    onShowAll: () -> Unit
) {
    val navigator = LocalNavigator.current
    val shownGames = remember(games.games, search) { games.games.matching(search) }
    LoadMoreGames(games, listState, loadAll = search.isNotBlank())
    LazyColumn(
        modifier = Modifier.weight(1f),
        state = listState,
        contentPadding = PaddingValues(bottom = 88.dp) // room for the scroll-to-top button
    ) {
        items(shownGames) { game ->
            GameRow(game, onClick = { navigator?.push(GameTrophiesScreen(game.title, game.gameIdUrl)) })
            Divider(startIndent = 16.dp)
        }
        if (games.canLoadMore && games.games.isEmpty()) {
            item { GamesPlaceholder("Loading games…") }
        } else if (games.hasMore) {
            item { MoreGamesFooter(games) }
        } else if (shownGames.isEmpty()) {
            item { NoGamesFound(onShowAll) }
        }
        if (content.gamesAreMissing && !games.hasMore) item { MissingGamesNotice() }
    }
}

@Composable
private fun GameRow(game: GameListRow, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp)) {
        // Some games have no picture.
        if (game.imageUrl.startsWith("http")) {
            KamelImage(
                resource = { asyncPainterResource(data = game.imageUrl) },
                contentDescription = "Game Image",
                modifier = Modifier.size(60.dp).padding(end = 16.dp)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(game.title, style = MaterialTheme.typography.subtitle1)
            Text(game.platform, style = MaterialTheme.typography.caption)
            if (game.earnedTrophies.isNotEmpty() && game.totalTrophies.isNotEmpty()) {
                Text(
                    "${game.earnedTrophies} of ${game.totalTrophies} Trophies",
                    style = MaterialTheme.typography.caption,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(game.progress, color = MaterialTheme.colors.primary)
            Text(game.lastPlayed, style = MaterialTheme.typography.caption)
        }
    }
}

@Composable
private fun UpdateNotice(text: String, onDismiss: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.secondaryText
        )
        if (onDismiss != null) TextButton(onClick = onDismiss) { Text("OK") }
    }
    Divider()
}

@Composable
private fun MissingGamesNotice() {
    Text(
        "Some of your games are missing here. Without a connection, the app only knows those you have scrolled to before.",
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        style = MaterialTheme.typography.body2,
        color = MaterialTheme.colors.secondaryText
    )
}

/** Keeps a copy of the unfiltered list on the device, and again whenever it grows. */
@Composable
private fun SaveGames(content: ProfileModel.Content?) {
    if (content == null || content.savedAt != null) return
    val list = content.games(GameFilter())
    LaunchedEffect(content, list.games) {
        withContext(Dispatchers.Default) { savedProfile.store(content.profile, list.games, isComplete = !list.hasMore) }
    }
}

/** Loads the next page of [games] whenever the end of the list comes near, or one after the other to search them all. */
@Composable
private fun LoadMoreGames(games: GameList, listState: LazyListState, loadAll: Boolean) {
    LaunchedEffect(games, loadAll) {
        while (true) {
            snapshotFlow {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                val isNearEnd = lastVisible != null && lastVisible >= games.games.size - LOAD_AHEAD
                games.canLoadMore && (loadAll || isNearEnd)
            }.first { it }
            games.loadNext()
            val footer = listState.layoutInfo.totalItemsCount - 1
            val footerIsVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == footer
            if (games.error != null && footerIsVisible) listState.animateScrollToItem(footer)
        }
    }
}

@Composable
private fun MoreGamesFooter(games: GameList) {
    val error = games.error
    if (error != null) {
        PageErrorMessage(error, games::retry)
    } else {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun NoGamesFound(onShowAll: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("No games found.")
        OutlinedButton(onClick = onShowAll) { Text("Show all games") }
    }
}
