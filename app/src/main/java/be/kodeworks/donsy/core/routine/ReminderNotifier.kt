// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.core.routine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import be.kodeworks.donsy.MainActivity
import be.kodeworks.donsy.R
import be.kodeworks.donsy.core.locale.withAppLanguage
import be.kodeworks.donsy.domain.model.Task
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import javax.inject.Inject

/** One notification per routine, with a "Done" action, and one per task with a due time. */
interface ReminderNotifier {
    fun showRoutine(task: Task)

    /** The heads-up before [task]'s due time. */
    fun showDue(task: Task)

    /** Removes routine notifications for every task not in [routineIds], and due-time ones not in [dueIds]. */
    fun retainOnly(routineIds: Set<Long>, dueIds: Set<Long>)
}

class AndroidReminderNotifier @Inject constructor(
    @ApplicationContext private val appContext: Context,
) : ReminderNotifier {

    private val manager = NotificationManagerCompat.from(appContext)

    override fun showRoutine(task: Task) {
        if (!manager.areNotificationsEnabled()) return
        val context = appContext.withAppLanguage()
        ensureChannels(context)
        val time = task.dueTime?.let { formatTime(context, it) }
        val notification = NotificationCompat.Builder(context, CHANNEL_ROUTINES)
            .setSmallIcon(R.drawable.ic_stat_routine)
            .setContentTitle(task.title)
            .apply { if (time != null) setContentText(context.getString(R.string.notification_routine_text, time)) }
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openTasks(task.id))
            .addAction(0, context.getString(R.string.action_routine_done), markDone(task.id))
            .build()
        notify(TAG_ROUTINE, task.id, notification)
    }

    override fun showDue(task: Task) {
        if (!manager.areNotificationsEnabled()) return
        val time = task.dueTime ?: return
        val context = appContext.withAppLanguage()
        ensureChannels(context)
        val at = formatTime(context, time)
        val estimate = task.estimateMinutes
        val text = if (estimate == null) {
            context.getString(R.string.notification_due_text, at)
        } else {
            context.getString(R.string.notification_due_text_estimate, at, estimateText(context, estimate))
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_DUE)
            .setSmallIcon(R.drawable.ic_stat_due)
            .setContentTitle(task.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openTasks(task.id))
            .build()
        notify(TAG_DUE, task.id, notification)
    }

    private fun notify(tag: String, taskId: Long, notification: Notification) {
        try {
            manager.notify(tag, taskId.toInt(), notification)
        } catch (_: SecurityException) {
            // Notifications were switched off between the check and here.
        }
    }

    override fun retainOnly(routineIds: Set<Long>, dueIds: Set<Long>) {
        appContext.getSystemService(NotificationManager::class.java).activeNotifications
            .filter { (it.tag == TAG_ROUTINE && it.id.toLong() !in routineIds) || (it.tag == TAG_DUE && it.id.toLong() !in dueIds) }
            .forEach { manager.cancel(it.tag, it.id) }
    }

    /** Channel names follow the app language, so the channels are (re)created with current strings. */
    private fun ensureChannels(context: Context) {
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_ROUTINES, context.getString(R.string.notification_channel_routines), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = context.getString(R.string.notification_channel_routines_description) },
        )
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_DUE, context.getString(R.string.notification_channel_due), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = context.getString(R.string.notification_channel_due_description) },
        )
    }

    /** As the editor shows it: the longest choice reads "1 hour or more". */
    private fun estimateText(context: Context, minutes: Int): String =
        if (minutes >= 60) {
            context.getString(R.string.estimate_hour_plus)
        } else {
            context.resources.getQuantityString(R.plurals.estimate_minutes, minutes, minutes)
        }

    /** Locale-aware and following the phone's 12/24-hour setting. */
    private fun formatTime(context: Context, time: LocalTime): String {
        val today = time.atDate(LocalDate.now()).atZone(ZoneId.systemDefault()).toInstant()
        return DateFormat.getTimeFormat(context).format(Date.from(today))
    }

    private fun openTasks(taskId: Long): PendingIntent = PendingIntent.getActivity(
        appContext,
        taskId.toInt(),
        Intent(appContext, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_TASKS, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun markDone(taskId: Long): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        taskId.toInt(),
        Intent(appContext, RoutineAlarmReceiver::class.java)
            .setAction(RoutineAlarmReceiver.ACTION_DONE)
            .putExtra(RoutineAlarmReceiver.EXTRA_TASK_ID, taskId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val CHANNEL_ROUTINES = "routines"
        const val CHANNEL_DUE = "due_times"
        const val TAG_ROUTINE = "routine"
        const val TAG_DUE = "due"
    }
}
