package com.psnp.app

import GameListRow
import GamesPage
import ProfileOverview
import RefreshProblem
import Session
import android.app.job.JobScheduler
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.psnp.app.widget.GamesWidget
import com.psnp.app.widget.ProfileWidget
import com.psnp.app.widget.TrophiesWidget
import java.io.ByteArrayOutputStream
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import lastProfile
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** What the widgets show and what their buttons do. All content here is made up. */
class WidgetTest : AppTest() {
    private val manager = AppWidgetManager.getInstance(app)

    private fun profile(games: Int = 5) = ProfileOverview(
        psnId = "farmer_1",
        profileUrl = "/farmer_1",
        games = GamesPage(
            List(games) {
                val picture = "https://example.com/$it.png"
                GameListRow("Farm $it", "PS5", "25%", "", "/trophies/$it-farm", picture, "5", "20", false)
            },
            hasMore = false
        ),
        barStats = listOf("Total: 900", "Plat: 3", "Gold: 41"),
        avatarUrl = null
    )

    @Before
    fun storeProfile() = lastProfile.store(profile())

    private fun add(widget: Class<out AppWidgetProvider>, layout: Int, height: Int = 300): Int {
        val id = shadowOf(manager).createWidget(widget, layout)
        // Without this, the manager does not know which widgets belong to the app.
        val name = ComponentName(app, widget)
        if (id !in manager.getAppWidgetIds(name)) manager.bindAppWidgetIdIfAllowed(id, name)
        resize(id, height)
        return id
    }

    private fun resize(id: Int, height: Int) {
        val options = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height) }
        manager.updateAppWidgetOptions(id, options)
        GamesWidget().takeIf { manager.getAppWidgetIds(ComponentName(app, GamesWidget::class.java)).contains(id) }
            ?.onAppWidgetOptionsChanged(app, manager, id, options)
    }

    private fun gamesWidget(height: Int = 300) = add(GamesWidget::class.java, R.layout.widget_games, height)

    private fun <T : View> view(id: Int, name: Int): T = shadowOf(manager).getViewFor(id).findViewById(name)
    private fun text(id: Int, name: Int) = view<TextView>(id, name).text.toString()
    private fun games(id: Int) = view<ViewGroup>(id, R.id.widget_games)

    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "Waited too long" }
            shadowOf(app.mainLooper).idle()
            Thread.sleep(20)
        }
    }

    @Test
    fun showsAsManyGamesAsFit() {
        val id = gamesWidget(height = 60 + 2 * 52 + 10)
        assertEquals("farmer_1", text(id, R.id.widget_name))
        assertContains(text(id, R.id.widget_status), "Updated ")
        assertEquals(2, games(id).childCount)
        val first = games(id).getChildAt(0)
        assertEquals("Farm 0", first.findViewById<TextView>(R.id.game_title).text.toString())
        assertEquals("5 of 20 · PS5", first.findViewById<TextView>(R.id.game_details).text.toString())
        assertEquals("25%", first.findViewById<TextView>(R.id.game_percent).text.toString())
        resize(id, 10)
        assertEquals(1, games(id).childCount)
    }

    @Test
    fun aGameOpensInTheApp() {
        val id = gamesWidget()
        games(id).getChildAt(1).findViewById<View>(R.id.game).performClick()
        val opened = shadowOf(app).nextStartedActivity
        assertEquals("Farm 1" to "/trophies/1-farm", opened.getStringExtra("title") to opened.getStringExtra("href"))
    }

    @Test
    fun countsTheTrophies() {
        val id = add(TrophiesWidget::class.java, R.layout.widget_trophies)
        val counts = listOf(R.id.trophies_total, R.id.trophies_platinum, R.id.trophies_gold, R.id.trophies_silver)
        assertEquals(listOf("900", "3", "41", "–"), counts.map { text(id, it) })
    }

    @Test
    fun saysWhatToDoWithoutAProfile() {
        val id = gamesWidget()
        lastProfile.onChange = { ProfileWidget.onProfileChanged(app) }
        lastProfile.clear()
        waitFor { text(id, R.id.widget_status) == "Nothing loaded yet" }
        assertEquals("PSNPapp", text(id, R.id.widget_name))
        refresh()
        waitFor { text(id, R.id.widget_status) == "Could not load. Try again later." }
        Session.forget()
        lastProfile.clear()
        waitFor { text(id, R.id.widget_status) == "Tap to sign in" }
    }

    private fun refresh() =
        app.sendBroadcast(Intent(app, GamesWidget::class.java).setAction("com.psnp.app.action.REFRESH_WIDGETS"))

    @Test
    fun theButtonLoadsTheProfileWithItsPictures() {
        val id = gamesWidget()
        site = { path ->
            when {
                path == "/" -> """<a class="dropdown-toggle" href="/farmer_2">farmer_2</a>""".encodeToByteArray()

                path == "/farmer_2" -> """<table class="zebra"><tr><td><img src="https://example.com/new.png"></td>
                    <td><a class="title" href="/trophies/9-new">New Farm</a></td></tr></table>""".encodeToByteArray()

                path.endsWith("new.png") -> ByteArrayOutputStream().also {
                    Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
                }.toByteArray()

                else -> null
            }
        }
        refresh()
        // The views change on another thread, so wait for the last thing that appears.
        fun picture() = games(id).getChildAt(0)?.findViewById<ImageView>(R.id.game_image)?.drawable as? BitmapDrawable
        waitFor { text(id, R.id.widget_name) == "farmer_2" && picture() != null }
        assertEquals(160 to 80, picture()?.bitmap?.run { width to height })
        waitFor { view<View>(id, R.id.widget_refreshing).visibility == View.GONE }
        assertEquals(1, games(id).childCount)
    }

    @Test
    fun aFailedRefreshKeepsTheOldGames() {
        val id = gamesWidget()
        refresh()
        waitFor { text(id, R.id.widget_status).startsWith("Refresh failed") }
        assertEquals("farmer_1", text(id, R.id.widget_name))
        assertEquals(RefreshProblem.FAILED, lastProfile.problem)
        Session.forget()
        refresh()
        waitFor { text(id, R.id.widget_status).startsWith("Sign in again") }
    }

    @Test
    fun updatesByItselfWhileThereAreWidgets() {
        val jobs = app.getSystemService(JobScheduler::class.java)
        assertNull(jobs.getPendingJob(1))
        gamesWidget()
        assertEquals(3 * 60 * 60 * 1000L, jobs.getPendingJob(1)?.intervalMillis)
    }
}
