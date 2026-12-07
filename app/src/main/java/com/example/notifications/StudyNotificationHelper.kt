package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

data class NotificationSettings(
    val focusOnLessonEnabled: Boolean = true,
    val eveningHomeworkReminder: Boolean = true,
    val breakMotivationEnabled: Boolean = true,
    val tamagotchiAlertsEnabled: Boolean = true
)

object StudyNotificationHelper {
    private const val CHANNEL_FOCUS = "lesson_focus_channel"
    private const val CHANNEL_REMINDERS = "study_reminders_channel"
    private const val CHANNEL_PET = "tamagotchi_pet_channel"
    private const val PREFS_NAME = "doska_dz_notification_prefs"

    private const val ID_FOCUS_LESSON = 2001
    private const val ID_REMINDER = 2002
    private const val ID_PET = 2003
    private const val REQ_EVENING_REMINDER = 3001

    private var lastFocusNotifyMs: Long = 0L
    private var lastPetNotifyMs: Long = 0L

    fun loadSettings(context: Context): NotificationSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return NotificationSettings(
            focusOnLessonEnabled = prefs.getBoolean("focus_on_lesson", true),
            eveningHomeworkReminder = prefs.getBoolean("evening_hw", true),
            breakMotivationEnabled = prefs.getBoolean("break_motivation", true),
            tamagotchiAlertsEnabled = prefs.getBoolean("tamagotchi_alerts", true)
        )
    }

    fun saveSettings(context: Context, settings: NotificationSettings) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("focus_on_lesson", settings.focusOnLessonEnabled)
            .putBoolean("evening_hw", settings.eveningHomeworkReminder)
            .putBoolean("break_motivation", settings.breakMotivationEnabled)
            .putBoolean("tamagotchi_alerts", settings.tamagotchiAlertsEnabled)
            .apply()

        if (settings.eveningHomeworkReminder) {
            scheduleEveningHomeworkReminder(context)
        } else {
            cancelEveningHomeworkReminder(context)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                "Фокус на уроке",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Напоминания не отвлекаться в телефоне во время урока"
            }
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Напоминания о ДЗ и учёбе",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Вечерние напоминания о домашнем задании и расписании"
            }
            val petChannel = NotificationChannel(
                CHANNEL_PET,
                "Тамагочи-питомец",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Уведомления о голоде, усталости и настроении школьного питомца"
            }
            nm.createNotificationChannel(focusChannel)
            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(petChannel)
        }
    }

    fun showLessonFocusNotification(
        context: Context,
        subject: String,
        minutesRemaining: Int?,
        force: Boolean = false
    ): Boolean {
        val settings = loadSettings(context)
        if (!force && !settings.focusOnLessonEnabled) return false
        if (!hasNotificationPermission(context)) return false

        val now = System.currentTimeMillis()
        if (!force && now - lastFocusNotifyMs < 180_000L) {
            return false
        }
        lastFocusNotifyMs = now

        ensureChannels(context)
        val phrases = listOf(
            "Занимайся уроком «$subject», а не в телефоне сиди 😉",
            "Сейчас идёт «$subject»! Убери телефон и послушай учителя 📚",
            "На уроке «$subject» внимание на доску — поиграешь на перемене 😉"
        )
        val body = phrases[(now % phrases.size).toInt()] +
            (minutesRemaining?.let { " До звонка $it мин." } ?: "")

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            ID_FOCUS_LESSON,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Идёт урок: $subject")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(ID_FOCUS_LESSON, notif)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showTamagotchiNotification(
        context: Context,
        petName: String,
        petEmoji: String,
        statusMsg: String,
        force: Boolean = false
    ): Boolean {
        val settings = loadSettings(context)
        if (!force && !settings.tamagotchiAlertsEnabled) return false
        if (!hasNotificationPermission(context)) return false

        val now = System.currentTimeMillis()
        if (!force && now - lastPetNotifyMs < 1_800_000L) {
            return false
        }
        lastPetNotifyMs = now

        ensureChannels(context)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            ID_PET,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = "$petEmoji Твой питомец $petName: $statusMsg Загляни в Тамагочи и покорми за баллы!"
        val notif = NotificationCompat.Builder(context, CHANNEL_PET)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$petEmoji $petName ждёт внимания")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(ID_PET, notif)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showReminderNotification(context: Context, title: String, body: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            ID_REMINDER,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(ID_REMINDER, notif)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun scheduleEveningHomeworkReminder(context: Context, hour: Int = 18, minute: Int = 30) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(StudyReminderReceiver.EXTRA_TITLE, "Проверь расписание и ДЗ на завтра 🎒")
            putExtra(StudyReminderReceiver.EXTRA_BODY, "Собери портфель и посмотри, во сколько заводить будильник.")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_EVENING_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    fun cancelEveningHomeworkReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_EVENING_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}
