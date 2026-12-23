package components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Shows at the edge of a scrollable row or table that there is more on that side. */
@Composable
internal fun BoxScope.EdgeShadow(toRight: Boolean) {
    val colors = listOf(Color.Transparent, MaterialTheme.colors.scrollEdge)
    Box(Modifier.matchParentSize(), contentAlignment = if (toRight) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(
            Modifier.fillMaxHeight().width(16.dp)
                .background(Brush.horizontalGradient(if (toRight) colors else colors.reversed()))
        )
    }
}
