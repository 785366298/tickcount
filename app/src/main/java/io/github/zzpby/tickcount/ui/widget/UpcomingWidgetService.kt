package io.github.zzpby.tickcount.ui.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import io.github.zzpby.tickcount.EXTRA_OPEN_EVENT
import io.github.zzpby.tickcount.R
import io.github.zzpby.tickcount.data.CountdownEvent
import io.github.zzpby.tickcount.data.EventStore
import io.github.zzpby.tickcount.data.SettingsStore
import io.github.zzpby.tickcount.domain.daysFromToday
import io.github.zzpby.tickcount.domain.widgetListCountdowns
import java.time.LocalDate

/**
 * Feeds the list widget's ListView, which is what lets it scroll.
 *
 * The fixed-row layout it replaces could only clip whatever did not fit; a
 * collection widget hands the rows to the launcher's own list, so a short
 * widget shows the first few and the rest are a swipe away.
 */
class UpcomingWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        UpcomingRowFactory(applicationContext)
}

private class UpcomingRowFactory(
    private val context: Context,
) : RemoteViewsService.RemoteViewsFactory {

    private var rows: List<CountdownEvent> = emptyList()
    private var today: LocalDate = LocalDate.now()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        today = LocalDate.now()
        // No cap: the list scrolls, and rows are built only as the launcher
        // asks for them, so showing everything costs nothing at this scale.
        rows = widgetListCountdowns(
            EventStore(context).load(), today, Int.MAX_VALUE,
        )
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews {
        val event = rows[position]
        val settings = SettingsStore(context).load()
        val days = daysFromToday(event.date, today)
        val tierColor = when {
            days <= 0 -> context.getColor(R.color.widget_urgent)
            days <= 3 -> context.getColor(R.color.widget_soon)
            days <= 7 -> context.getColor(R.color.widget_warning)
            else -> null
        }
        val palette = widgetPalette(context, settings.widgetPanel)
        val scale = settings.widgetTextSize.scale

        val views = RemoteViews(context.packageName, R.layout.widget_upcoming_row)
        views.setTextViewText(R.id.upcoming_title, event.title)
        views.setTextViewText(
            R.id.upcoming_days, UpcomingWidgets.daysLabel(context, event, today),
        )
        val action = event.action.trim()
        views.setTextViewText(R.id.upcoming_action, action)
        views.setViewVisibility(
            R.id.upcoming_action, if (action.isEmpty()) View.GONE else View.VISIBLE,
        )

        views.setTextViewTextSize(
            R.id.upcoming_title, TypedValue.COMPLEX_UNIT_SP, 12f * scale,
        )
        views.setTextViewTextSize(
            R.id.upcoming_action, TypedValue.COMPLEX_UNIT_SP, 12f * scale,
        )
        views.setTextViewTextSize(
            R.id.upcoming_days, TypedValue.COMPLEX_UNIT_SP, 12f * scale,
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorInt(
                R.id.upcoming_title, "setTextColor",
                tierColor ?: palette.lightTextPrimary, tierColor ?: palette.darkTextPrimary,
            )
            views.setColorInt(
                R.id.upcoming_action, "setTextColor",
                tierColor ?: palette.lightTextSecondary, tierColor ?: palette.darkTextSecondary,
            )
            views.setColorInt(
                R.id.upcoming_days, "setTextColor",
                tierColor ?: palette.lightTextSecondary, tierColor ?: palette.darkTextSecondary,
            )
        } else {
            views.setTextColor(R.id.upcoming_title, tierColor ?: palette.textPrimary)
            views.setTextColor(R.id.upcoming_action, tierColor ?: palette.textSecondary)
            views.setTextColor(R.id.upcoming_days, palette.textSecondary)
        }
        // Urgency ink, as the fixed rows had it: overdue and due-today in red,
        // a week or less in orange.
        when {
            days <= 0L -> views.setTextColor(
                R.id.upcoming_days, context.getColor(R.color.widget_urgent),
            )
            days <= 3L -> views.setTextColor(
                R.id.upcoming_days, context.getColor(R.color.widget_soon),
            )
            days <= 7L -> views.setTextColor(
                R.id.upcoming_days, context.getColor(R.color.widget_warning),
            )
        }

        // Tapping the whole row opens the detail; the header project
        // label opens the home screen instead.
        views.setOnClickFillInIntent(
            R.id.upcoming_row,
            Intent().putExtra(EXTRA_OPEN_EVENT, event.id),
        )
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long =
        rows.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
