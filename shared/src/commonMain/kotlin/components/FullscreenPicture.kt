package components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.kamel.core.getOrNull
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource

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

/** Shows a picture on the whole screen: pinch or double-tap to zoom, tap or go back to close. */
@Composable
fun FullscreenPicture(url: String, onClose: () -> Unit) {
    OnBack(enabled = true, onClose)
    val resource = asyncPainterResource(data = url)
    val pictureSize by rememberUpdatedState(resource.getOrNull()?.intrinsicSize)
    val close by rememberUpdatedState(onClose)
    var zoom by remember(url) { mutableStateOf(PictureZoom()) }

    fun update(screen: Size, change: PictureZoom.(picture: Size) -> PictureZoom) {
        val size = pictureSize?.takeIf { it.isSpecified && it.minDimension > 0f } ?: return
        zoom = zoom.change(size.fittedInto(screen))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color.Black.copy(alpha = 0.95f))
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
                detectTransformGestures { center, pan, factor, _ ->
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
