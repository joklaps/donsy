// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.core.di

import be.kodeworks.donsy.core.routine.AndroidReminderAlarmScheduler
import be.kodeworks.donsy.core.routine.AndroidReminderNotifier
import be.kodeworks.donsy.core.routine.AndroidReminderPermissions
import be.kodeworks.donsy.core.routine.ReminderAlarmScheduler
import be.kodeworks.donsy.core.routine.ReminderNotifier
import be.kodeworks.donsy.core.routine.ReminderPermissions
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RoutineModule {

    @Binds
    abstract fun bindPermissions(impl: AndroidReminderPermissions): ReminderPermissions

    @Binds
    abstract fun bindAlarmScheduler(impl: AndroidReminderAlarmScheduler): ReminderAlarmScheduler

    @Binds
    abstract fun bindNotifier(impl: AndroidReminderNotifier): ReminderNotifier
}
