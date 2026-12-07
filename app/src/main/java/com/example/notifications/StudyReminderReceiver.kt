package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Время проверить ДЗ!"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "Открой Доску ДЗ и проверь уроки на завтра."
        StudyNotificationHelper.showReminderNotification(context, title, body)
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
    }
}
