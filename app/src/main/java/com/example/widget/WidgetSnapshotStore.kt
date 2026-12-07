package com.example.widget

import android.content.Context
import com.example.data.HomeworkItem
import com.example.data.Lesson
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_NAME = "doska_dz_widget_prefs"
private const val KEY_LESSONS = "lessons_json"
private const val KEY_HOMEWORKS = "homeworks_json"

object WidgetSnapshotStore {

    fun saveSnapshot(context: Context, lessons: List<Lesson>, homeworks: List<HomeworkItem>) {
        val lessonsArray = JSONArray()
        lessons.forEach { lesson ->
            lessonsArray.put(
                JSONObject().apply {
                    put("id", lesson.id)
                    put("dayOfWeek", lesson.dayOfWeek)
                    put("orderIndex", lesson.orderIndex)
                    put("subject", lesson.subject)
                    put("startTime", lesson.startTime)
                    put("endTime", lesson.endTime)
                    put("room", lesson.room)
                }
            )
        }

        val hwArray = JSONArray()
        homeworks.forEach { hw ->
            hwArray.put(
                JSONObject().apply {
                    put("id", hw.id)
                    put("subject", hw.subject)
                    put("title", hw.title)
                    put("sourceType", hw.sourceType)
                    put("targetDayOfWeek", hw.targetDayOfWeek)
                    put("completed", hw.completed)
                }
            )
        }

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LESSONS, lessonsArray.toString())
            .putString(KEY_HOMEWORKS, hwArray.toString())
            .apply()

        StudyWidgetProvider.updateAllWidgets(context.applicationContext)
    }

    fun loadLessons(context: Context): List<Lesson> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LESSONS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                Lesson(
                    id = obj.optString("id"),
                    dayOfWeek = obj.optLong("dayOfWeek", 1L),
                    orderIndex = obj.optLong("orderIndex", 1L),
                    subject = obj.optString("subject"),
                    startTime = obj.optString("startTime", "09:00"),
                    endTime = obj.optString("endTime", "09:45"),
                    room = obj.optString("room")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadHomeworks(context: Context): List<HomeworkItem> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HOMEWORKS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                HomeworkItem(
                    id = obj.optString("id"),
                    subject = obj.optString("subject"),
                    title = obj.optString("title"),
                    sourceType = obj.optString("sourceType", "manual"),
                    targetDayOfWeek = obj.optLong("targetDayOfWeek", 0L),
                    completed = obj.optBoolean("completed", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearSnapshot(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        StudyWidgetProvider.updateAllWidgets(context.applicationContext)
    }
}
