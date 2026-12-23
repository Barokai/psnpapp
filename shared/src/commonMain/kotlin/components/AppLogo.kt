package components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// The same shapes as in the app icon, ic_launcher_foreground.xml, on a canvas of 108 x 108.
private const val CANVAS_SIZE = 108f
private val purple = Color(0xFF4A1FB8)
private val gold = Color(0xFFFFC83D)
private val handles = path("M35,34H26V40C26,49 31,54 39,55M73,34H82V40C82,49 77,54 69,55")
private val cup = path("M34,26H74V46C74,60 66,68 54,68C42,68 34,60 34,46Z")
private val stand = path("M50,66H58V77H65.5A3.5,3.5 0 0 1 65.5,84H42.5A3.5,3.5 0 0 1 42.5,77H50Z")
private val check = path("M44,46L52,54L65,38")

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

/** The app's logo, whose check mark is drawn again and again while something is loading. */
@Composable
fun LoadingLogo(modifier: Modifier = Modifier) {
    val drawn by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 1800
                0f at 200
                1f at 900
            }
        )
    )
    Canvas(modifier.aspectRatio(1f).background(purple, RoundedCornerShape(24))) {
        scale(size.width / CANVAS_SIZE, pivot = Offset.Zero) {
            drawPath(handles, gold, style = line(5f))
            drawPath(cup, Color.White)
            drawPath(stand, Color.White)
            drawPath(check.start(drawn), purple, style = line(6f))
        }
    }
}

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** The first part of this line; [share] is between 0 and 1. */
private fun Path.start(share: Float): Path {
    val measure = PathMeasure().also { it.setPath(this, forceClosed = false) }
    return Path().also { measure.getSegment(0f, measure.length * share, it) }
}
