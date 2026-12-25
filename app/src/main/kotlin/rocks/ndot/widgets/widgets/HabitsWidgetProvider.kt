package rocks.ndot.widgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.widget.RemoteViews
import rocks.ndot.widgets.MainActivity
import rocks.ndot.widgets.R
import rocks.ndot.widgets.instruments.habits.*
import java.time.LocalDate

class HabitsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { HabitsWidget.render(context, manager, it) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val edit = HabitsWidget.preferences(context).edit()
        ids.forEach { edit.remove("$it.habits").remove("$it.accent").remove("$it.opacity") }
        edit.apply()
    }
}

internal object HabitsWidget {
    fun preferences(context: Context) = context.getSharedPreferences("habits_widgets", Context.MODE_PRIVATE)

    fun selected(context: Context, id: Int): List<String> =
        preferences(context).getString("$id.habits", preferences(context).getString("0.habits","")).orEmpty().split(',').filter { it.isNotBlank() }

    fun updateAll(context: Context) {
        if (rocks.ndot.widgets.BuildConfig.IS_PAGE_TRACE) return
        val manager = AppWidgetManager.getInstance(context)
        val component = android.content.ComponentName(context, HabitsWidgetProvider::class.java)
        manager.getAppWidgetIds(component).forEach { render(context, manager, it) }
    }

    fun render(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_habits)
        val store = preferences(context)
        val accent = store.getInt("$id.accent",store.getInt("0.accent",0xFFFFBC49.toInt()))
        views.setTextColor(R.id.habits_widget_title, accent)
        views.setInt(R.id.habits_widget_card, "setBackgroundColor",
            Color.argb(store.getInt("$id.opacity",store.getInt("0.opacity",92)) * 255 / 100, 20, 21, 24))
        val launch = PendingIntent.getActivity(context, id, MainActivity.openIntent(context,"habits"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        views.setOnClickPendingIntent(R.id.habits_widget_title, launch)
        val options = manager.getAppWidgetOptions(id)
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 175)
        val slots = (minHeight / 48).coerceIn(1, 3)
        val pinned = selected(context, id).mapNotNull { key ->
            HabitMasterStore.getHabits(context).firstOrNull { it.id == key }
        }.take(slots)
        val day = HabitMasterStore.today()
        val weekday = LocalDate.ofEpochDay(day).dayOfWeek.value
        val entries = HabitMasterStore.getEntries(context)
        val layoutRows = listOf(R.id.habits_widget_row_1, R.id.habits_widget_row_2, R.id.habits_widget_row_3)
        for ((index, row) in layoutRows.withIndex()) {
            val habit = pinned.getOrNull(index)
            views.setViewVisibility(row, if (habit != null || index == 0 && pinned.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE)
            if (habit == null) {
                views.setTextViewText(row, "Choose habits")
                views.setOnClickPendingIntent(row, configure(context, id))
                continue
            }
            val logs = entries.filter { it.habitId == habit.id && it.epochDay == day }
            val due = day >= habit.startEpochDay && weekday in habit.daysOfWeek
            val rest = logs.any { it.kind == EntryKind.REST }
            val amount = HabitMasterStore.getDayTotalQuantity(context, habit.id, day)
            val done = amount >= habit.target
            val info = when {
                rest -> "Rest"
                !due -> "Off"
                habit.period != Period.DAY -> "View goal"
                habit.measure == Measure.DONE -> if (done) "✓" else "○"
                else -> (if(done) "✓ " else "") + "${display(amount)}/${display(habit.target)} ${habit.unit}"
            }
            views.setTextViewText(row, "${habit.name}  ·  $info")
            views.setTextColor(row, if (done && due && !rest) accent else Color.WHITE)
            val action = if (due && !rest && habit.measure == Measure.DONE &&
                habit.period == Period.DAY && habit.autoSource == AutoSource.NONE &&
                logs.size <= 1) {
                val data = Uri.Builder().scheme("mezura").authority("habit-check")
                    .appendPath(id.toString()).appendPath(habit.id).appendPath(day.toString())
                    .appendPath(logs.singleOrNull()?.id ?: "new").build()
                PendingIntent.getBroadcast(context, id, Intent(context, HabitWidgetActionReceiver::class.java).setData(data),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            } else launch
            views.setOnClickPendingIntent(row, action)
        }
        manager.updateAppWidget(id, views)
    }

    fun configure(context: Context, id: Int): PendingIntent =
        PendingIntent.getActivity(context, id, Intent(context, HabitsWidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun display(quantity: Double) = if (quantity % 1.0 == 0.0) quantity.toLong().toString()
        else String.format(java.util.Locale.getDefault(), "%.1f", quantity)
}

class HabitWidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val parts = intent.data?.pathSegments ?: return
        if (parts.size != 4) return
        val id = parts[0].toIntOrNull() ?: return
        val key = parts[1]
        val today = HabitMasterStore.today()
        val manager = AppWidgetManager.getInstance(context)
        val provider = android.content.ComponentName(context, HabitsWidgetProvider::class.java)
        if (id !in manager.getAppWidgetIds(provider)) return
        if (parts[2].toLongOrNull() == today && key in HabitsWidget.selected(context, id)) {
            val habit = HabitMasterStore.getHabits(context).firstOrNull { it.id == key }
            val due = habit != null && today >= habit.startEpochDay &&
                LocalDate.ofEpochDay(today).dayOfWeek.value in habit.daysOfWeek
            if (due && habit?.measure == Measure.DONE && habit.autoSource == AutoSource.NONE && habit.period == Period.DAY) {
                val rows = HabitMasterStore.getEntries(context).filter { it.habitId == key && it.epochDay == today }
                val recorded = rows.singleOrNull()
                if (parts[3] == "new" && rows.isEmpty()) HabitMasterStore.logEntry(context, key, today, 1.0)
                else if (recorded != null && recorded.id == parts[3] && recorded.kind == EntryKind.LOG) {
                    HabitMasterStore.removeEntry(context, recorded.id)
                }
            }
        }
        HabitsWidget.updateAll(context)
    }
}
