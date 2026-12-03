package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.model.Habit

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                HabitNotificationHelper.restoreScheduleAfterBoot(context)
            }
            HabitNotificationHelper.ACTION_GOAL_DAILY_REMINDER -> {
                val habitId = intent.getStringExtra(HabitNotificationHelper.EXTRA_HABIT_ID) ?: "goal"
                val title = intent.getStringExtra(HabitNotificationHelper.EXTRA_HABIT_TITLE) ?: "Daily Goal"
                val subtitle = intent.getStringExtra(HabitNotificationHelper.EXTRA_HABIT_SUBTITLE) ?: ""
                val timerMins = intent.getIntExtra(HabitNotificationHelper.EXTRA_HABIT_TIMER_MINS, 25)
                val remHour = intent.getIntExtra(HabitNotificationHelper.EXTRA_REMINDER_HOUR, 20)
                val remMin = intent.getIntExtra(HabitNotificationHelper.EXTRA_REMINDER_MINUTE, 0)

                HabitNotificationHelper.sendGoalReminderNotification(
                    context = context,
                    habitId = habitId,
                    habitTitle = title,
                    habitSubtitle = subtitle,
                    timerMinutes = timerMins
                )

                // Reschedule for the same custom time tomorrow
                HabitNotificationHelper.scheduleGoalReminder(
                    context = context,
                    habit = Habit(
                        id = habitId,
                        title = title,
                        subtitle = subtitle,
                        timerMinutes = timerMins,
                        reminderEnabled = true,
                        reminderHour = remHour,
                        reminderMinute = remMin
                    )
                )
            }
            else -> {
                HabitNotificationHelper.sendHabitReminderNotification(context)
                HabitNotificationHelper.restoreScheduleAfterBoot(context)
            }
        }
    }
}
