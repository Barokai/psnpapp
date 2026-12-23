package com.psnp.app.widget

import ProfileSnapshot
import RefreshProblem
import Session
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.text.format.DateUtils
import android.view.View
import android.widget.RemoteViews
import com.psnp.app.MainActivity
import com.psnp.app.R
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import lastProfile

private const val ACTION_REFRESH = "com.psnp.app.action.REFRESH_WIDGETS"
private const val HEIGHT_IN_PORTRAIT = AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
private const val HEIGHT_IN_LANDSCAPE = AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
private const val IMAGES_TIMEOUT = 5_000L

private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val isRefreshing = AtomicBoolean(false)

/** A widget with a header that says when the data was loaded, and a refresh button for all widgets. */
abstract class ProfileWidget(private val layout: Int) : AppWidgetProvider() {

    /** Fills the part below the header. [heightDp] is the height of the whole widget. */
    protected abstract fun RemoteViews.showContent(context: Context, snapshot: ProfileSnapshot?, heightDp: Int)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) refresh(context) else super.onReceive(context, intent)
    }

    /** Android calls this when a widget is added, and after a restart of the phone or an update of the app. */
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { show(context, manager, it) }
        RefreshJob.schedule(context)
        if (lastProfile.isOld && Session.isStored) refresh(context, isAutomatic = true)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        show(context, manager, id)

    override fun onDisabled(context: Context) {
        if (!hasWidgets(context)) RefreshJob.cancel(context)
    }

    /** Android keeps the app alive until the result is finished. */
    private fun refresh(context: Context, isAutomatic: Boolean = false) {
        val result = goAsync()
        scope.launch {
            try {
                refreshAll(context, isAutomatic)
            } finally {
                result.finish()
            }
        }
    }

    internal fun show(context: Context, manager: AppWidgetManager, id: Int) {
        val snapshot = lastProfile.snapshot
        val options = manager.getAppWidgetOptions(id)
        val isPortrait = context.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        val height = options.getInt(if (isPortrait) HEIGHT_IN_PORTRAIT else HEIGHT_IN_LANDSCAPE)
        val views = RemoteViews(context.packageName, layout).apply {
            setTextViewText(R.id.widget_name, snapshot?.psnId ?: context.getString(R.string.app_name))
            setTextViewText(R.id.widget_status, status(context, snapshot))
            setViewVisibility(R.id.widget_refresh_icon, if (isRefreshing.get()) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.widget_refreshing, if (isRefreshing.get()) View.VISIBLE else View.GONE)
            setOnClickPendingIntent(R.id.widget_refresh, refreshIntent(context))
            setOnClickPendingIntent(android.R.id.background, openIntent(context, MainActivity.intent(context)))
            showContent(context, snapshot, height)
        }
        manager.updateAppWidget(id, views)
    }

    private fun status(context: Context, snapshot: ProfileSnapshot?): String {
        val problem = lastProfile.problem
        if (snapshot == null) {
            return context.getString(
                when {
                    isRefreshing.get() -> R.string.widget_loading
                    !Session.isStored || problem == RefreshProblem.SIGNED_OUT -> R.string.widget_empty_signed_out
                    problem == RefreshProblem.FAILED -> R.string.widget_empty_failed
                    else -> R.string.widget_empty
                }
            )
        }
        val flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL
        val text = when (problem) {
            RefreshProblem.SIGNED_OUT -> R.string.widget_signed_out
            RefreshProblem.FAILED -> R.string.widget_failed
            null -> R.string.widget_updated
        }
        return context.getString(text, DateUtils.formatDateTime(context, snapshot.updatedAt, flags))
    }

    private fun refreshIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, javaClass).setAction(ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        private val widgets get() = listOf(GamesWidget(), TrophiesWidget())

        internal fun openIntent(context: Context, intent: Intent): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        private fun hasWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return widgets.any { manager.getAppWidgetIds(ComponentName(context, it.javaClass)).isNotEmpty() }
        }

        internal suspend fun refreshAll(context: Context, isAutomatic: Boolean) {
            if (!isRefreshing.compareAndSet(false, true)) return
            try {
                showAll(context)
                lastProfile.refresh(isAutomatic = isAutomatic)
                withTimeoutOrNull(IMAGES_TIMEOUT) { GameImages.load(context, lastProfile.snapshot) }
            } finally {
                isRefreshing.set(false)
                showAll(context)
            }
        }

        private fun showAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            for (widget in widgets) {
                manager.getAppWidgetIds(ComponentName(context, widget.javaClass))
                    .forEach { widget.show(context, manager, it) }
            }
        }

        /** Shows what the app has just loaded. */
        fun onProfileChanged(context: Context) {
            if (!hasWidgets(context)) return
            scope.launch {
                showAll(context)
                withTimeoutOrNull(IMAGES_TIMEOUT) { GameImages.load(context, lastProfile.snapshot) }
                showAll(context)
            }
        }
    }
}
