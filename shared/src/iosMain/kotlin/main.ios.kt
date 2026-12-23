@file:Suppress("ktlint:standard:filename", "ktlint:standard:function-naming")

import androidx.compose.ui.window.ComposeUIViewController

actual fun getPlatformName(): String = "iOS"

fun MainViewController() = ComposeUIViewController { App() }
