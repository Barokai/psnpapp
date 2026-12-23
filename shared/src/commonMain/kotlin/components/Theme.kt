package components

import AppSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material.AppBarDefaults
import androidx.compose.material.Colors
import androidx.compose.material.LocalElevationOverlay
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.material.primarySurface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

enum class ThemeChoice(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val isDark = when (AppSettings.theme) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
    }
    MaterialTheme(if (isDark) darkColors() else lightColors(background = Color(0xFFFAFAFA))) {
        SystemAppearance(isDark)
        Surface(color = MaterialTheme.colors.background) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().background(appBarColor()).windowInsetsTopHeight(WindowInsets.safeDrawing))
                // Keeps clear of the navigation bar, the keyboard and, in landscape, the camera.
                val edges = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                Box(Modifier.weight(1f).windowInsetsPadding(edges)) { content() }
            }
        }
    }
}

/** The colour the app bar really has: in dark mode it is lighter than the surface. */
@Composable
private fun appBarColor(): Color {
    val color = MaterialTheme.colors.primarySurface
    return LocalElevationOverlay.current?.apply(color, AppBarDefaults.TopAppBarElevation) ?: color
}

private fun Colors.pick(light: Long, dark: Long) = Color(if (isLight) light else dark)

/** For text next to more important text. */
val Colors.secondaryText get() = pick(0xFF444444, 0xFFCCCCCC)

/** For labels and details. */
val Colors.mutedText get() = pick(0xFF888888, 0xFFA0A0A0)
val Colors.outline get() = pick(0xFFCCCCCC, 0xFF5A5A5A)

/** At the edge of what scrolls sideways. A black shadow would not show on a dark background. */
val Colors.scrollEdge get() = if (isLight) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.3f)

val Colors.card get() = pick(0xFFFFFFFF, 0xFF242424)
val Colors.cardBorder get() = pick(0xFFEEEEEE, 0xFF3C3C3C)
val Colors.sectionHeader get() = pick(0xFF1A237E, 0xFF283593)
val Colors.table get() = pick(0xFFF9F9F9, 0xFF1C1C1C)
val Colors.scrollHint get() = pick(0xFFEDE7F6, 0xFF332A47)

/** Behind text that was searched for. */
val Colors.searchMatch get() = pick(0xFFFFE082, 0xFF7A5C00)

val Colors.earnedCard get() = pick(0xFFE8F5E9, 0xFF1B3320)
val Colors.earnedCardBorder get() = pick(0xFFC8E6C9, 0xFF35603C)
val Colors.earnedTitle get() = pick(0xFF2E7D32, 0xFF81C784)
val Colors.earnedText get() = pick(0xFF4CAF50, 0xFF81C784)

val Colors.progressCard get() = pick(0xFFE8F0FE, 0xFF1D2A3D)
val Colors.progressName get() = pick(0xFF1976D2, 0xFF90CAF9)
val Colors.progressTrack get() = pick(0xFFBBDEFB, 0xFF38506B)
