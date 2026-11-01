// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.core.routine

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** What Android still has to allow before reminders come on time; notifications matter most. */
enum class MissingReminderPermission { NOTIFICATIONS, ALARMS }

/**
 * Notifications and exact alarms, both asked for in Settings only (Settings → Permissions). Both
 * can be given or withdrawn in Android's settings at any moment, so callers check again when their
 * screen resumes.
 */
interface ReminderPermissions {
    /** Null when everything is allowed; otherwise the most important thing still missing. */
    fun missing(): MissingReminderPermission? = when {
        !notificationsAllowed() -> MissingReminderPermission.NOTIFICATIONS
        !alarmsAllowed() -> MissingReminderPermission.ALARMS
        else -> null
    }

    /** Covers both the Android 13+ runtime permission and notifications switched off by the user. */
    fun notificationsAllowed(): Boolean

    /** Exact alarms; before Android 12 they need no permission. */
    fun alarmsAllowed(): Boolean
}

class AndroidReminderPermissions @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderPermissions {

    private val alarmManager: AlarmManager = checkNotNull(context.getSystemService())

    override fun notificationsAllowed(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    override fun alarmsAllowed(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
}
