package io.github.zzpby.tickcount.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.widget.RemoteViews
import io.github.zzpby.tickcount.MainActivity
import io.github.zzpby.tickcount.R
import io.github.zzpby.tickcount.data.CountdownEvent
import io.github.zzpby.tickcount.data.SettingsStore
import io.github.zzpby.tickcount.domain.daysFromToday
import java.time.LocalDate

private const val TAG = "TickCountWidget"

private const val HEADER_TEXT_SP = 14f
private const val EMPTY_TEXT_SP = 12f

/**
 * The list widget: what is coming next, one row each, scrolling.
 *
 * Where the other widget follows a single countdown to the second, this one answers the
 * other question a home screen asks — what have I got coming — and answers it in whole
 * days, which is all a row has room for and all that changes overnight. Nothing here ticks
 * by itself, so the half-hourly update the framework already provides is enough.
 *
 * The rows are a collection fed by [UpcomingWidgetService], so the widget scrolls up and
 * down over everything coming rather than clipping at however many fixed rows fit.
 */
object UpcomingWidgets {

    /** The quieter text: the heading and the empty message. */
    private val headerIds = intArrayOf(
        R.id.upcoming_header_project,
        R.id.upcoming_header_note,
        R.id.upcoming_header_days,
    )

    /** Every placed instance, for when the app's own data changed underneath. */
    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, UpcomingWidgetProvider::class.java)
        )
        ids.forEach { update(context, it) }
    }

    fun update(context: Context, appWidgetId: Int, options: Bundle? = null) {
        try {
            draw(context, appWidgetId)
        } catch (error: RuntimeException) {
            // Same reasoning as the other widget: one bad draw must not leave the receiver
            // dead for every later callback.
            Log.w(TAG, "could not draw list widget $appWidgetId", error)
        }
    }

    private fun draw(context: Context, appWidgetId: Int) {
        val manager = AppWidgetManager.getInstance(context)
        val settings = SettingsStore(context).load()

        val views = RemoteViews(context.packageName, R.layout.widget_upcoming_v7)
        views.applyPalette(
            palette = widgetPalette(context, settings.widgetPanel),
            panelId = R.id.upcoming_root,
            primaryIds = intArrayOf(),
            secondaryIds = headerIds + intArrayOf(R.id.upcoming_empty),
        )

        val scale = settings.widgetTextSize.scale
        headerIds.forEach {
            views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, HEADER_TEXT_SP * scale)
        }
        views.setTextViewTextSize(
            R.id.upcoming_empty,
            TypedValue.COMPLEX_UNIT_SP,
            EMPTY_TEXT_SP * scale,
        )

        val service = Intent(context, UpcomingWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        views.setRemoteAdapter(R.id.upcoming_list, service)
        views.setEmptyView(R.id.upcoming_list, R.id.upcoming_empty)
        // The template the rows' fill-in intents complete; mutable, because the
        // countdown each row opens is filled in per row.
        views.setPendingIntentTemplate(
            R.id.upcoming_list,
            PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            ),
        )

        views.setOnClickPendingIntent(R.id.upcoming_header_project, openApp(context, 900000 + appWidgetId, null))
        manager.updateAppWidget(appWidgetId, views)
        manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.upcoming_list)
    }

    /**
     * "12 days left", "Tomorrow", or the word for today — and the time of day after it when
     * the countdown names one.
     *
     * A row has no clock of its own, so the time of day is the only way it can say that a
     * countdown is set to half past nine rather than to the whole day.
     */
    internal fun daysLabel(context: Context, event: CountdownEvent, today: LocalDate): String {
        val days = daysFromToday(event.date, today)
        if (days < 0L) {
            val overdue = -days
            return context.resources.getQuantityString(
                R.plurals.widget_days_overdue,
                overdue.toInt(),
                overdue.toInt(),
            )
        }
        val day = when (days) {
            0L -> context.getString(R.string.widget_today)
            1L -> context.getString(R.string.widget_tomorrow)
            else -> context.resources.getQuantityString(
                R.plurals.widget_days_left,
                days.toInt(),
                days.toInt(),
            )
        }

        val time = event.time ?: return day
        return context.getString(
            R.string.text_with_time,
            day,
            time.format(widgetFormatter(context, R.string.time_format)),
        )
    }
}
