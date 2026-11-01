// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.domain.task

import be.kodeworks.donsy.domain.model.Importance
import be.kodeworks.donsy.domain.model.RepeatDays
import be.kodeworks.donsy.domain.model.Task
import be.kodeworks.donsy.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DueRemindersTest {

    private val zone = ZoneId.of("Europe/Brussels")
    private val wednesday = LocalDate.of(2026, 10, 21)
    private var nextId = 1L

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): Instant = ZonedDateTime.of(date.atTime(hour, minute), zone).toInstant()

    private fun task(
        dueDate: LocalDate? = wednesday,
        dueTime: LocalTime? = LocalTime.of(14, 0),
        estimateMinutes: Int? = null,
        status: TaskStatus = TaskStatus.ACTIVE,
        repeatDays: RepeatDays? = null,
        dueReminder: Boolean = true,
        updatedAt: Instant = at(wednesday.minusDays(1), 12),
    ) = Task(
        id = nextId++, title = "Hand in essay", notes = "", status = status, importance = Importance.NORMAL,
        dueDate = dueDate, dueTime = dueTime, dueReminder = dueReminder, repeatDays = repeatDays, routineDoneOn = null,
        estimateMinutes = estimateMinutes, effort = null, notNowUntil = null, lastWorkedAt = null, sourceBrainDumpId = null,
        createdAt = updatedAt, updatedAt = updatedAt, completedAt = null, subtasks = emptyList(),
    )

    @Test
    fun theReminderComesTheEstimateBeforeTheDueTime() {
        assertEquals(at(wednesday, 13, 30), DueReminders.reminderAt(task(estimateMinutes = 30), zone))
        assertEquals(at(wednesday, 13), DueReminders.reminderAt(task(estimateMinutes = 60), zone))
    }

    @Test
    fun withoutAnEstimateItComesAtTheDueTime() {
        assertEquals(at(wednesday, 14), DueReminders.reminderAt(task(), zone))
    }

    @Test
    fun onlyActiveOrdinaryTasksWithADueTimeRemind() {
        assertNull(DueReminders.reminderAt(task(dueTime = null), zone))
        assertNull(DueReminders.reminderAt(task(dueDate = null), zone))
        assertNull(DueReminders.reminderAt(task(status = TaskStatus.PAUSED), zone))
        assertNull(DueReminders.reminderAt(task(status = TaskStatus.DONE), zone))
        assertNull(DueReminders.reminderAt(task(repeatDays = RepeatDays.EVERY_DAY), zone))
    }

    @Test
    fun aTaskWithItsBellOffNeverReminds() {
        val quiet = task(estimateMinutes = 30, dueReminder = false)
        assertNull(DueReminders.reminderAt(quiet, zone))
        assertNull(DueReminders.nextReminder(listOf(quiet), at(wednesday, 9), zone))
        assertTrue(DueReminders.remindersDue(listOf(quiet), at(wednesday, 9), at(wednesday, 15), zone).isEmpty())
    }

    @Test
    fun theNextReminderIsTheEarliestStillAhead() {
        val essay = task(estimateMinutes = 60)
        val call = task(dueTime = LocalTime.of(13, 30))
        val tasks = listOf(essay, call)
        assertEquals(at(wednesday, 13), DueReminders.nextReminder(tasks, at(wednesday, 12), zone))
        assertEquals(at(wednesday, 13, 30), DueReminders.nextReminder(tasks, at(wednesday, 13), zone))
        assertNull(DueReminders.nextReminder(tasks, at(wednesday, 13, 30), zone))
    }

    @Test
    fun remindersDueAreThoseInTheCheckedWindow() {
        val essay = task(estimateMinutes = 30)
        assertEquals(listOf(essay), DueReminders.remindersDue(listOf(essay), at(wednesday, 13), at(wednesday, 13, 30), zone))
        assertTrue(DueReminders.remindersDue(listOf(essay), at(wednesday, 13, 30), at(wednesday, 14), zone).isEmpty())
    }

    @Test
    fun aTaskMadeAfterItsReminderTimeDoesNotRemind() {
        // Made at 13:45, due at 14:00 with 30 minutes: the reminder time has already gone.
        val essay = task(estimateMinutes = 30, updatedAt = at(wednesday, 13, 45))
        assertTrue(DueReminders.remindersDue(listOf(essay), at(wednesday, 13), at(wednesday, 13, 50), zone).isEmpty())
    }

    @Test
    fun aReminderStaysOnlyWhileItStillApplies() {
        val essay = task(estimateMinutes = 30)
        val moved = task(dueTime = LocalTime.of(18, 0))
        val done = task(status = TaskStatus.DONE)
        assertEquals(listOf(essay), DueReminders.stillApplying(listOf(essay, moved, done), at(wednesday, 14), zone))
    }
}
