package com.psnp.app.widget

import ProfileSnapshot
import SnapshotGame
import android.content.Context
import android.widget.RemoteViews
import com.psnp.app.MainActivity
import com.psnp.app.R

private const val HEADER_HEIGHT = 60
private const val GAME_HEIGHT = 52

/** The last played games, as many as fit. Tapping one opens it in the app. */
class GamesWidget : ProfileWidget(R.layout.widget_games) {

    override fun RemoteViews.showContent(context: Context, snapshot: ProfileSnapshot?, heightDp: Int) {
        val count = ((heightDp - HEADER_HEIGHT) / GAME_HEIGHT).coerceAtLeast(1)
        removeAllViews(R.id.widget_games)
        snapshot?.games.orEmpty().take(count).forEach { addView(R.id.widget_games, row(context, it)) }
    }

    private fun row(context: Context, game: SnapshotGame) =
        RemoteViews(context.packageName, R.layout.widget_game).apply {
            setTextViewText(R.id.game_title, game.title)
            setTextViewText(
                R.id.game_details,
                context.getString(R.string.widget_game_details, game.earned, game.total, game.platform)
            )
            setTextViewText(R.id.game_percent, context.getString(R.string.widget_percent, game.percent))
            setProgressBar(R.id.game_progress, 100, game.percent, false)
            GameImages.read(context, game)?.let { setImageViewBitmap(R.id.game_image, it) }
            setOnClickPendingIntent(R.id.game, openIntent(context, MainActivity.gameIntent(context, game)))
        }
}
