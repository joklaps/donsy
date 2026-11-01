// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.testing

import be.kodeworks.donsy.core.routine.MissingReminderPermission
import be.kodeworks.donsy.core.routine.ReminderPermissions
import be.kodeworks.donsy.core.routine.ReminderAlarmScheduler
import be.kodeworks.donsy.core.routine.ReminderNotifier
import be.kodeworks.donsy.domain.model.Task
import java.time.Instant

/** [missing] is the one thing not allowed; null when everything is. */
class FakeReminderPermissions(var missing: MissingReminderPermission? = null) : ReminderPermissions {
    override fun notificationsAllowed(): Boolean = missing != MissingReminderPermission.NOTIFICATIONS

    override fun alarmsAllowed(): Boolean = missing != MissingReminderPermission.ALARMS
}

class FakeReminderAlarmScheduler : ReminderAlarmScheduler {
    /** The pending alarm; null when cancelled. */
    var scheduled: Instant? = null

    override fun schedule(at: Instant) {
        scheduled = at
    }

    override fun cancel() {
        scheduled = null
    }
}

class FakeReminderNotifier : ReminderNotifier {
    /** Task ids of the routine notifications on screen. */
    val showing = mutableSetOf<Long>()

    /** Every routine reminder shown, in order. */
    val shown = mutableListOf<Long>()

    /** Task ids of the due-time notifications on screen. */
    val dueShowing = mutableSetOf<Long>()

    /** Every due-time reminder shown, in order. */
    val dueShown = mutableListOf<Long>()

    override fun showRoutine(task: Task) {
        showing += task.id
        shown += task.id
    }

    override fun showDue(task: Task) {
        dueShowing += task.id
        dueShown += task.id
    }

    override fun retainOnly(routineIds: Set<Long>, dueIds: Set<Long>) {
        showing.retainAll(routineIds)
        dueShowing.retainAll(dueIds)
    }
}
