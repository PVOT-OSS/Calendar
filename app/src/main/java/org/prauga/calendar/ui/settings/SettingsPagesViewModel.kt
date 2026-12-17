/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.prauga.calendar.common.tryOrLog
import org.prauga.calendar.settings.ExtraCalendarsSettings
import org.prauga.calendar.settings.ExtraCalendarsStore
import org.prauga.calendar.settings.WorkingHoursSettings
import org.prauga.calendar.settings.WorkingHoursStore

private const val TAG = "SettingsPagesViewModel"

data class SettingsPagesState(
    val workingHours: WorkingHoursSettings,
    val extra: ExtraCalendarsSettings,
    val countries: List<String>,
    val quickResponses: List<String>,
)

sealed interface SettingsPagesEvent {
    data class WorkingHoursEnabled(val value: Boolean) : SettingsPagesEvent

    data class WorkingHoursStart(val minutes: Int) : SettingsPagesEvent

    data class WorkingHoursEnd(val minutes: Int) : SettingsPagesEvent

    data class WorkingDays(val days: Set<Int>) : SettingsPagesEvent

    data class Birthdays(val value: Boolean) : SettingsPagesEvent

    data class HolidayCountries(val codes: Set<String>) : SettingsPagesEvent

    data class AlternateCalendar(val type: String) : SettingsPagesEvent

    data class Tasks(val value: Boolean) : SettingsPagesEvent

    data class QuickResponse(val index: Int, val text: String) : SettingsPagesEvent
}

class SettingsPagesViewModel(application: Application) : AndroidViewModel(application) {

    private val hours = WorkingHoursStore(application)
    private val extra = ExtraCalendarsStore(application)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<SettingsPagesState> = _state.asStateFlow()

    fun reload() {
        _state.value = read()
    }

    fun tasksPermissions(): List<String> = extra.tasksPermissions()

    fun onEvent(event: SettingsPagesEvent) {
        when (event) {
            is SettingsPagesEvent.WorkingHoursEnabled -> hours.setWorkingHoursEnabled(event.value)
            is SettingsPagesEvent.WorkingHoursStart -> hours.setWorkingHoursStart(event.minutes)
            is SettingsPagesEvent.WorkingHoursEnd -> hours.setWorkingHoursEnd(event.minutes)
            is SettingsPagesEvent.WorkingDays -> hours.setWorkingDays(event.days)
            is SettingsPagesEvent.AlternateCalendar -> extra.setAlternateCalendar(event.type)
            is SettingsPagesEvent.Tasks -> extra.setTasks(event.value)
            is SettingsPagesEvent.QuickResponse -> extra.setQuickResponse(event.index, event.text)
            is SettingsPagesEvent.Birthdays ->
                return background("change birthdays") { extra.setBirthdays(event.value) }
            is SettingsPagesEvent.HolidayCountries ->
                return background("sync holidays") { extra.setHolidayCountries(event.codes) }
        }
        reload()
    }

    private fun background(action: String, block: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { tryOrLog(TAG, action, Unit, block) }
            reload()
        }
    }

    private fun read() =
        SettingsPagesState(
            workingHours = hours.workingHours(),
            extra = extra.extraCalendars(),
            countries = extra.holidayCountries(),
            quickResponses = extra.quickResponses(),
        )
}
