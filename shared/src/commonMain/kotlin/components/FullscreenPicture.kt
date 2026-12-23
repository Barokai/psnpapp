package components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.kamel.core.getOrNull
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch

private const val LARGEST_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

/** How a picture on the whole screen is enlarged and moved. Positions are measured from the middle of the screen. */
internal data class PictureZoom(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    /** Keeps the point of the picture that is at [center] below the fingers. [picture] is its size at scale 1. */
    fun changedBy(factor: Float, center: Offset, pan: Offset, picture: Size, screen: Size): PictureZoom {
        // Very narrow pictures need more to become readable.
        val largest = maxOf(LARGEST_SCALE, 2 * screen.width / picture.width)
        val newScale = (scale * factor).coerceIn(1f, largest)
        val moved = center + pan - (center - offset) * (newScale / scale)
        val roomX = ((picture.width * newScale - screen.width) / 2).coerceAtLeast(0f)
        val roomY = ((picture.height * newScale - screen.height) / 2).coerceAtLeast(0f)
        return PictureZoom(newScale, Offset(moved.x.coerceIn(-roomX, roomX), moved.y.coerceIn(-roomY, roomY)))
    }

    fun toggledAt(position: Offset, picture: Size, screen: Size): PictureZoom =
        if (scale > 1f) PictureZoom() else changedBy(DOUBLE_TAP_SCALE, position, Offset.Zero, picture, screen)
}

/** The size of a picture that is as large as possible on the [screen]. */
internal fun Size.fittedInto(screen: Size): Size = this * minOf(screen.width / width, screen.height / height)

/**
 * Shows one of the pictures at [urls] on the whole screen: swipe or use the arrows for the others, pinch or double-tap to
 * zoom, tap or go back to close.
 */
@Composable
fun FullscreenPictures(urls: List<String>, startIndex: Int, onClose: () -> Unit) {
    OnBack(enabled = true, onClose)
    val pager = rememberPagerState(startIndex) { urls.size }
    val scope = rememberCoroutineScope()
    var zoom by remember { mutableStateOf(PictureZoom()) }
    LaunchedEffect(pager.currentPage) { zoom = PictureZoom() }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.95f))) {
        // A zoomed picture is dragged instead.
        HorizontalPager(pager, beyondViewportPageCount = 1, userScrollEnabled = zoom.scale == 1f) { page ->
            val isCurrent = page == pager.currentPage
            ZoomablePicture(
                url = urls[page],
                zoom = if (isCurrent) zoom else PictureZoom(),
                onZoom = { if (isCurrent) zoom = it },
                onClose = onClose
            )
        }
        if (urls.size > 1) {
            Text(
                text = "${pager.currentPage + 1} of ${urls.size}",
                color = Color.White,
                style = MaterialTheme.typography.body2,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp)
                    .background(arrowBackground, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)
            )
            fun show(page: Int) = scope.launch { pager.animateScrollToPage(page) }
            if (pager.currentPage > 0) {
                PictureArrow(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    "Previous picture",
                    Modifier.align(Alignment.CenterStart)
                ) { show(pager.currentPage - 1) }
            }
            if (pager.currentPage < urls.lastIndex) {
                PictureArrow(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    "Next picture",
                    Modifier.align(Alignment.CenterEnd)
                ) { show(pager.currentPage + 1) }
            }
        }
        if (zoom.scale == 1f) {
            Text(
                text = "Pinch or double-tap to zoom, tap to close",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.caption,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
            )
        }
    }
}

/** Dark enough for the white signs on it to be seen on any picture. */
private val arrowBackground = Color.Black.copy(alpha = 0.5f)

@Composable
private fun PictureArrow(icon: ImageVector, description: String, modifier: Modifier, onClick: () -> Unit) {
    IconButton(onClick, modifier.padding(8.dp).background(arrowBackground, CircleShape)) {
        Icon(icon, description, tint = Color.White)
    }
}

@Composable
private fun ZoomablePicture(url: String, zoom: PictureZoom, onZoom: (PictureZoom) -> Unit, onClose: () -> Unit) {
    val resource = asyncPainterResource(data = url)
    val pictureSize by rememberUpdatedState(resource.getOrNull()?.intrinsicSize)
    val currentZoom by rememberUpdatedState(zoom)
    val changeZoom by rememberUpdatedState(onZoom)
    val close by rememberUpdatedState(onClose)

    fun update(screen: Size, change: PictureZoom.(picture: Size) -> PictureZoom) {
        val size = pictureSize?.takeIf { it.isSpecified && it.minDimension > 0f } ?: return
        changeZoom(currentZoom.change(size.fittedInto(screen)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .semantics {
                onClick("Close") {
                    close()
                    true
                }
            }
            .pointerInput(url) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        val screen = size.toSize()
                        update(screen) { toggledAt(tap - Offset(screen.width / 2, screen.height / 2), it, screen) }
                    },
                    onTap = { close() }
                )
            }
            .pointerInput(url) {
                detectZoomGestures(isZoomed = { currentZoom.scale > 1f }) { center, pan, factor ->
                    val screen = size.toSize()
                    update(screen) {
                        changedBy(factor, center - Offset(screen.width / 2, screen.height / 2), pan, it, screen)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        KamelImage(
            resource = { resource },
            contentDescription = "Fullscreen View",
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            },
            contentScale = ContentScale.Fit,
            onFailure = { Text("Failed to load full image", color = Color.White) },
            onLoading = { CircularProgressIndicator(color = Color.White) }
        )
    }
}

/** Two fingers always zoom. One finger only moves a zoomed picture; otherwise its swipes are left to the pager. */
private suspend fun PointerInputScope.detectZoomGestures(
    isZoomed: () -> Boolean,
    onChange: (center: Offset, pan: Offset, factor: Float) -> Unit
) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false)
    var moved = Offset.Zero
    var isStarted = false
    do {
        val event = awaitPointerEvent()
        val hasTwoFingers = event.changes.count { it.pressed } > 1
        if (hasTwoFingers || isZoomed()) {
            moved += event.calculatePan()
            // A tap moves a little too.
            isStarted = isStarted || hasTwoFingers || moved.getDistance() > viewConfiguration.touchSlop
            if (isStarted) {
                val center = event.calculateCentroid(useCurrent = false)
                if (center.isSpecified) onChange(center, event.calculatePan(), event.calculateZoom())
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        }
    } while (event.changes.any { it.pressed })
}
