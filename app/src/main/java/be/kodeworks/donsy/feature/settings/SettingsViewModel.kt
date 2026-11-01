// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.kodeworks.donsy.core.routine.ReminderPermissions
import be.kodeworks.donsy.data.preferences.UserPreferencesRepository
import be.kodeworks.donsy.domain.archive.AutoArchive
import be.kodeworks.donsy.domain.focus.FocusDurations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    /** Android lets Donsy send notifications. */
    val notificationsAllowed: Boolean = false,
    /** Android lets Donsy set exact alarms ("Alarms & reminders"); always true before Android 12. */
    val alarmsAllowed: Boolean = false,
    /** Precise alerts are on only when chosen and allowed by Android. */
    val preciseEndAlerts: Boolean = false,
    /** Session lengths offered on the Focus screen, in minutes. */
    val focusDurations: List<Int> = FocusDurations.DEFAULT_CHOICES,
    val focusDefaultMinutes: Int = FocusDurations.DEFAULT_MINUTES,
    /** Days until done tasks are archived by themselves; [AutoArchive.NEVER] is off. */
    val archiveAfterDays: Int = AutoArchive.DEFAULT_DAYS,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val permissions: ReminderPermissions,
) : ViewModel() {

    private data class Allowed(val notifications: Boolean, val alarms: Boolean)

    /** Re-read when the screen resumes, since permissions are given or withdrawn in Android's settings. */
    private val allowed = MutableStateFlow(readAllowed())

    val notificationPermissionAsked: Flow<Boolean> = preferences.notificationPermissionAsked

    val uiState: StateFlow<SettingsUiState> =
        combine(
            preferences.preciseEndAlerts,
            allowed,
            preferences.focusDurations,
            preferences.focusDefaultMinutes,
            preferences.archiveAfterDays,
        ) { chosen, allowed, durations, defaultMinutes, archiveAfterDays ->
            SettingsUiState(
                notificationsAllowed = allowed.notifications,
                alarmsAllowed = allowed.alarms,
                preciseEndAlerts = chosen && allowed.alarms,
                focusDurations = durations,
                focusDefaultMinutes = defaultMinutes,
                archiveAfterDays = archiveAfterDays,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /** Returns true when Android's permission screen should be opened to finish enabling it. */
    fun setPreciseEndAlerts(enabled: Boolean): Boolean {
        viewModelScope.launch { preferences.setPreciseEndAlerts(enabled) }
        return enabled && !allowed.value.alarms
    }

    fun setFocusDurationOffered(minutes: Int, offered: Boolean) {
        viewModelScope.launch { preferences.setFocusDurationOffered(minutes, offered) }
    }

    fun setFocusDefaultMinutes(minutes: Int) {
        viewModelScope.launch { preferences.setFocusDefaultMinutes(minutes) }
    }

    fun setArchiveAfterDays(days: Int) {
        viewModelScope.launch { preferences.setArchiveAfterDays(days) }
    }

    /** Android's in-app notification dialog is shown once; after that its settings screen opens. */
    fun markNotificationPermissionAsked() {
        viewModelScope.launch { preferences.markNotificationPermissionAsked() }
    }

    fun refresh() {
        allowed.value = readAllowed()
    }

    private fun readAllowed() = Allowed(notifications = permissions.notificationsAllowed(), alarms = permissions.alarmsAllowed())
}
