package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.HomeworkSource
import com.example.data.ScheduleTimeUtils

class StudyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.action.REFRESH_WIDGET"
        const val EXTRA_OPEN_CAPTURE = "extra_open_capture"

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, StudyWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(componentName)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateSingleWidget(context, appWidgetManager, id)
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, StudyWidgetProvider::class.java)
            val callbackIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val successCallback = PendingIntent.getActivity(
                context,
                1001,
                callbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return appWidgetManager.requestPinAppWidget(provider, null, successCallback)
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val lessons = WidgetSnapshotStore.loadLessons(context)
            val homeworks = WidgetSnapshotStore.loadHomeworks(context)
            val status = ScheduleTimeUtils.computeLiveStatus(lessons, homeworks)

            val views = RemoteViews(context.packageName, R.layout.widget_study_board)
            views.setTextViewText(R.id.widget_day_header, "Доска ДЗ • ${status.dayLabel}")
            views.setTextViewText(R.id.widget_status_badge, status.statusBadge)

            if (status.currentLesson != null) {
                val cur = status.currentLesson
                views.setTextViewText(R.id.widget_current_lesson, cur.subject)
                val roomPart = if (cur.room.isNotBlank()) " • ${cur.room}" else ""
                val leftPart = status.minutesRemaining?.let { " • ещё $it мин" } ?: ""
                views.setTextViewText(
                    R.id.widget_current_meta,
                    "${cur.startTime}–${cur.endTime}$roomPart$leftPart"
                )
            } else {
                val mainHeadline = when {
                    lessons.isEmpty() -> "Добавьте уроки"
                    status.nextLesson != null && status.nextLessonDayLabel == "сегодня" -> "Сейчас перемена"
                    else -> "Уроков сейчас нет"
                }
                val metaHeadline = when {
                    lessons.isEmpty() -> "Откройте приложение для настройки"
                    status.minutesUntilNext != null -> "До начала урока: ${status.minutesUntilNext} мин"
                    else -> "Отдых или подготовка ДЗ"
                }
                views.setTextViewText(R.id.widget_current_lesson, mainHeadline)
                views.setTextViewText(R.id.widget_current_meta, metaHeadline)
            }

            val nextText = if (status.nextLesson != null) {
                val nxt = status.nextLesson
                val dayHint = if (status.nextLessonDayLabel != null && status.nextLessonDayLabel != "сегодня") {
                    " (${status.nextLessonDayLabel})"
                } else {
                    ""
                }
                "Дальше: ${nxt.subject} в ${nxt.startTime}$dayHint"
            } else {
                "Следующий урок не запланирован"
            }
            views.setTextViewText(R.id.widget_next_lesson, nextText)

            val hw = status.highlightedHomework
            val hwText = if (hw != null) {
                val prefix = if (HomeworkSource.fromWire(hw.sourceType) != HomeworkSource.MANUAL) "📷 " else "📝 "
                "${prefix}ДЗ (${hw.subject}): ${hw.title}"
            } else {
                "ДЗ не загружено — сфоткайте доску"
            }
            views.setTextViewText(R.id.widget_homework_text, hwText)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                2001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

            val captureIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_CAPTURE, true)
            }
            val capturePending = PendingIntent.getActivity(
                context,
                2002,
                captureIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_camera_btn, capturePending)

            val refreshIntent = Intent(context, StudyWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                2003,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
