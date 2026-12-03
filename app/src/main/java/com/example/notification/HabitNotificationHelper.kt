package com.example.notification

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
import com.example.model.Habit
import java.util.Calendar
import kotlin.math.abs

object HabitNotificationHelper {
    const val CHANNEL_ID = "evo_habit_daily_reminders"
    const val TIMER_CHANNEL_ID = "evo_habit_goal_timers"
    const val NOTIFICATION_ID = 1001
    private const val ALARM_REQUEST_CODE = 2001
    private const val PREFS_NAME = "evo_habit_notification_prefs"

    const val ACTION_DAILY_HABIT_REMINDER = "com.example.ACTION_DAILY_HABIT_REMINDER"
    const val ACTION_GOAL_DAILY_REMINDER = "com.example.ACTION_GOAL_DAILY_REMINDER"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_TITLE = "extra_habit_title"
    const val EXTRA_HABIT_SUBTITLE = "extra_habit_subtitle"
    const val EXTRA_HABIT_TIMER_MINS = "extra_habit_timer_mins"

    fun ensureChannelCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val dailyChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(dailyChannel)

            val timerChannel = NotificationChannel(
                TIMER_CHANNEL_ID,
                "Goal Focus Timer Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts and countdown timer notifications for individual daily goals"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(timerChannel)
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

    private fun goalRequestCode(habitId: String): Int {
        return 3000 + (abs(habitId.hashCode()) % 50000)
    }

    const val EXTRA_REMINDER_HOUR = "extra_reminder_hour"
    const val EXTRA_REMINDER_MINUTE = "extra_reminder_minute"

    fun scheduleGoalReminder(context: Context, habit: Habit) {
        ensureChannelCreated(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val safeHour = habit.reminderHour.coerceIn(0, 23)
        val safeMinute = habit.reminderMinute.coerceIn(0, 59)

        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ACTION_GOAL_DAILY_REMINDER
            putExtra(EXTRA_HABIT_ID, habit.id)
            putExtra(EXTRA_HABIT_TITLE, habit.title)
            putExtra(EXTRA_HABIT_SUBTITLE, habit.subtitle)
            putExtra(EXTRA_HABIT_TIMER_MINS, habit.timerMinutes)
            putExtra(EXTRA_REMINDER_HOUR, safeHour)
            putExtra(EXTRA_REMINDER_MINUTE, safeMinute)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            goalRequestCode(habit.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!habit.reminderEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                60_000L,
                pendingIntent
            )
        } catch (_: Exception) {
            try {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            } catch (_: Exception) {
                // Ignore if restricted
            }
        }
    }

    fun cancelGoalReminder(context: Context, habitId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ACTION_GOAL_DAILY_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            goalRequestCode(habitId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun syncAllGoalReminders(context: Context, habits: List<Habit>) {
        habits.forEach { habit ->
            scheduleGoalReminder(context, habit)
        }
    }

    fun scheduleDailyReminder(
        context: Context,
        enabled: Boolean,
        hourOfDay: Int,
        minute: Int
    ) {
        ensureChannelCreated(context)
        val safeHour = hourOfDay.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("enabled", enabled)
            .putInt("hour", safeHour)
            .putInt("minute", safeMinute)
            .apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ACTION_DAILY_HABIT_REMINDER
            putExtra(EXTRA_REMINDER_HOUR, safeHour)
            putExtra(EXTRA_REMINDER_MINUTE, safeMinute)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                60_000L,
                pendingIntent
            )
        } catch (_: Exception) {
            try {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            } catch (_: Exception) {
                // Ignore if restricted
            }
        }
    }

    fun restoreScheduleAfterBoot(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("enabled", true)
        val hour = prefs.getInt("hour", 20)
        val minute = prefs.getInt("minute", 0)
        if (enabled) {
            scheduleDailyReminder(context, true, hour, minute)
        }
    }

    fun sendGoalTimerStartedNotification(
        context: Context,
        habit: Habit,
        remainingFormatted: String
    ): Boolean {
        ensureChannelCreated(context)
        if (!hasNotificationPermission(context)) return false

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            goalRequestCode(habit.id),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "\u23F1 Goal Timer Running: ${habit.title}"
        val body = "${habit.subtitle.ifBlank { "Focus session in progress" }} • $remainingFormatted remaining (${habit.timerMinutes}m goal)"

        val builder = NotificationCompat.Builder(context, TIMER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        return try {
            NotificationManagerCompat.from(context).notify(goalRequestCode(habit.id), builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelGoalTimerNotification(context: Context, habitId: String) {
        try {
            NotificationManagerCompat.from(context).cancel(goalRequestCode(habitId))
        } catch (_: Exception) {
            // Ignore
        }
    }

    fun sendGoalTimerFinishedNotification(
        context: Context,
        habitTitle: String,
        habitId: String,
        timerMinutes: Int
    ): Boolean {
        ensureChannelCreated(context)
        if (!hasNotificationPermission(context)) return false

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            goalRequestCode(habitId),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "\uD83C\uDF89 Goal Timer Complete: $habitTitle!"
        val body = "Awesome work! Your ${timerMinutes}m timer for \"$habitTitle\" is complete and logged for today."

        val builder = NotificationCompat.Builder(context, TIMER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        return try {
            NotificationManagerCompat.from(context).notify(goalRequestCode(habitId), builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun sendGoalReminderNotification(
        context: Context,
        habitId: String,
        habitTitle: String,
        habitSubtitle: String,
        timerMinutes: Int
    ): Boolean {
        ensureChannelCreated(context)
        if (!hasNotificationPermission(context)) return false

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            goalRequestCode(habitId),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "\u23F0 Time for Daily Goal: $habitTitle"
        val sub = habitSubtitle.ifBlank { "Daily consistency goal" }
        val body = "$sub • Start your ${timerMinutes}m focus timer or check off your daily goal!"

        val builder = NotificationCompat.Builder(context, TIMER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        return try {
            NotificationManagerCompat.from(context).notify(goalRequestCode(habitId), builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun sendHabitReminderNotification(
        context: Context,
        title: String = "Keep Your Evo Habit Streak Alive! \uD83D\uDD25",
        body: String = "Tap to log today's daily goals and maintain your streak flow."
    ): Boolean {
        ensureChannelCreated(context)
        if (!hasNotificationPermission(context)) return false

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
