package com.psnp.app

import SnapshotGame
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.net.toUri
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/** Which screen the app shows, depending on how it was opened. */
class MainActivityTest : AppTest() {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val game = MainActivity.gameIntent(
        app,
        SnapshotGame("Farm 1", "PS5", 25, "5", "20", "/trophies/1-farm", "https://example.com/1.png")
    )

    private fun isShown(title: String) {
        compose.onNodeWithText(title).assertIsDisplayed()
    }

    @Test
    fun theIconOpensTheProfile() {
        ActivityScenario.launch<MainActivity>(MainActivity.intent(app)).use { isShown("PSNPapp") }
    }

    @Test
    fun aGameInTheWidgetOpensItsPage() {
        ActivityScenario.launch<MainActivity>(game).use { isShown("Farm 1") }
    }

    @Test
    fun aGuideLinkOpensTheGuide() {
        val link = Intent(app, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
            .setData("https://psnprofiles.com/guide/1-farm".toUri())
        ActivityScenario.launch<MainActivity>(link).use { isShown("Trophy guide") }
    }

    @Test
    fun theOpenAppGoesToTheGameToo() {
        ActivityScenario.launch<MainActivity>(MainActivity.intent(app)).use { scenario ->
            isShown("PSNPapp")
            scenario.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, game) }
            isShown("Farm 1")
        }
    }

    @Test
    fun fromTheRecentAppsTheOldGameDoesNotOpenAgain() {
        val recent = Intent(game).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        ActivityScenario.launch<MainActivity>(recent).use { isShown("PSNPapp") }
    }
}
