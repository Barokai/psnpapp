package components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** More than fit on a screen; what is too much is cut off. */
private const val ROWS = 12

@Composable
fun GamesPlaceholder(text: String = "Loading your games…") = LoadingPlaceholder(text) {
    repeat(ROWS) { ListRow(imageSize = 44.dp) }
}

@Composable
fun TrophiesPlaceholder() = LoadingPlaceholder("Loading trophies…") {
    Shape(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(180.dp))
    repeat(ROWS) { ListRow(imageSize = 38.dp) }
}

@Composable
fun GuidePlaceholder() = LoadingPlaceholder("Loading guide…") {
    repeat(ROWS / 3) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Line(0.5f, height = 20.dp)
            Line(1f)
            Line(0.95f)
            Line(1f)
            Line(0.6f)
        }
    }
}

/** The logo and what is loading, above grey, pulsing [shapes] that stand where the content will be. */
@Composable
private fun LoadingPlaceholder(text: String, shapes: @Composable ColumnScope.() -> Unit) {
    val alpha by rememberInfiniteTransition().animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse)
    )
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LoadingLogo(Modifier.size(44.dp))
            Text(text, style = MaterialTheme.typography.subtitle1)
        }
        Column(
            modifier = Modifier.graphicsLayer { this.alpha = alpha }
                .clipToBounds().wrapContentHeight(Alignment.Top, unbounded = true),
            content = shapes
        )
    }
}

@Composable
private fun ListRow(imageSize: Dp) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Shape(Modifier.size(imageSize))
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Line(0.7f, height = 16.dp)
            Line(0.4f)
        }
        Shape(Modifier.width(32.dp).height(16.dp))
    }
    Divider(startIndent = 16.dp)
}

@Composable
private fun Line(width: Float, height: Dp = 12.dp) = Shape(Modifier.fillMaxWidth(width).height(height))

@Composable
private fun Shape(modifier: Modifier) =
    Box(modifier.background(MaterialTheme.colors.onSurface.copy(alpha = 0.12f), RoundedCornerShape(4.dp)))
