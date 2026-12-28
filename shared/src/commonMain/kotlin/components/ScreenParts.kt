package components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import kotlinx.coroutines.launch

/** The app bar of a screen that only has a title. */
@Composable
fun TitleBar(title: String) = TopAppBar(title = { Text(title) }, navigationIcon = { BackButton() })

@Composable
fun BackButton() {
    val navigator = LocalNavigator.current
    IconButton(onClick = { navigator?.pop() }) {
        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
    }
}

/** Pulling down [content] loads [page] again. */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun PullToRefresh(page: PageState<*>, content: @Composable BoxScope.() -> Unit) {
    val state = rememberPullRefreshState(refreshing = page.isReloading, onRefresh = page::reload)
    Box(Modifier.fillMaxSize().pullRefresh(state)) {
        content()
        PullRefreshIndicator(page.isReloading, state, Modifier.align(Alignment.TopCenter))
    }
}

/** Appears in the corner of a list once its start is out of sight. */
@Composable
fun BoxScope.ScrollToTop(listState: LazyListState) {
    val isVisible by listState.isAwayFromTop()
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 50 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { 50 }),
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
    ) { ScrollToTopButton(listState) }
}

@Composable
internal fun LazyListState.isAwayFromTop() = remember(this) { derivedStateOf { firstVisibleItemIndex > 2 } }

@Composable
internal fun ScrollToTopButton(listState: LazyListState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    FloatingActionButton(
        onClick = { scope.launch { listState.animateScrollToItem(0) } },
        modifier = modifier,
        backgroundColor = MaterialTheme.colors.primary,
        contentColor = MaterialTheme.colors.onPrimary
    ) {
        Icon(imageVector = Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top")
    }
}

@Composable
internal fun Dot(color: Color, size: Dp = 10.dp) = Box(Modifier.size(size).background(color, CircleShape))
