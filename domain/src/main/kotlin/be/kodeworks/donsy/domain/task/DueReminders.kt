// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.domain.task

import be.kodeworks.donsy.domain.model.Task
import be.kodeworks.donsy.domain.model.TaskStatus
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * Rules for the heads-up before a task with a due time (see docs/spec.md, "Reminders"). It comes
 * at the due time minus the estimate, so there is still time to do it; without an estimate, at the
 * due time itself. A due date without a time ("before midnight") never reminds, nor does a task
 * whose bell was turned off ([Task.dueReminder]).
 */
object DueReminders {

    /** When [task] reminds, or null when it doesn't: only active ordinary tasks with a due time and the bell on do. */
    fun reminderAt(task: Task, zone: ZoneId): Instant? {
        val date = task.dueDate ?: return null
        val time = task.dueTime ?: return null
        if (task.isRoutine || task.status != TaskStatus.ACTIVE || !task.dueReminder) return null
        val due = date.atTime(time).atZone(zone).toInstant()
        return due.minus(Duration.ofMinutes(task.estimateMinutes?.toLong() ?: 0))
    }

    /** The first reminder strictly after [now], over all [tasks]; null when there is none. */
    fun nextReminder(tasks: List<Task>, now: Instant, zone: ZoneId): Instant? =
        tasks.mapNotNull { reminderAt(it, zone) }.filter { it.isAfter(now) }.minOrNull()

    /**
     * Tasks whose reminder fell in ([after], [now]]. A task created or edited after its reminder
     * time doesn't remind for it: its due time is close enough to be in mind already.
     */
    fun remindersDue(tasks: List<Task>, after: Instant, now: Instant, zone: ZoneId): List<Task> =
        tasks.filter { task ->
            val at = reminderAt(task, zone)
            at != null && at.isAfter(after) && !at.isAfter(now) && task.updatedAt.isBefore(at)
        }

    /** Tasks whose reminder may stay on screen: still active, and their reminder time has come. */
    fun stillApplying(tasks: List<Task>, now: Instant, zone: ZoneId): List<Task> =
        tasks.filter { task -> reminderAt(task, zone)?.let { !it.isAfter(now) } == true }
}
