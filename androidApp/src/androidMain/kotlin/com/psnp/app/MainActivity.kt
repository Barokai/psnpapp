package com.psnp.app

import MainView
import ScreenRequest
import SnapshotGame
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import com.psnp.app.widget.ProfileWidget
import initFilesPath
import lastProfile

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext
        initFilesPath(app)
        lastProfile.onChange = { ProfileWidget.onProfileChanged(app) }
        // Opened again from the list of recent apps, the activity gets its old intent once more.
        val isFromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !isFromRecents) open(intent)

        setContent {
            MainView()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    private fun open(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) return ScreenRequest.openLink(intent.dataString.orEmpty())
        ScreenRequest.openGame(
            intent.getStringExtra(EXTRA_TITLE) ?: return,
            intent.getStringExtra(EXTRA_HREF) ?: return
        )
    }

    companion object {
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_HREF = "href"

        /** Brings the app to the front, or starts it like its icon does. */
        fun intent(context: Context): Intent = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        /** Opens [game]. The data only keeps Android from mixing up the intents of several games. */
        fun gameIntent(context: Context, game: SnapshotGame): Intent = Intent(context, MainActivity::class.java)
            .setData("psnp-widget:${game.href}".toUri())
            .putExtra(EXTRA_TITLE, game.title)
            .putExtra(EXTRA_HREF, game.href)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
