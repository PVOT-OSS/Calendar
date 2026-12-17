/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import android.app.Application
import android.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.prauga.calendar.R
import org.prauga.calendar.Utils
import org.prauga.calendar.common.tryOrLog
import org.prauga.calendar.persistence.CalendarColor
import org.prauga.calendar.persistence.CalendarSettings
import org.prauga.calendar.persistence.CalendarSettingsStore
import org.prauga.calendar.persistence.ICalendarRepository
import org.prauga.calendar.settings.CalendarDefaults
import org.prauga.calendar.settings.GeneralPreferences

private const val TAG = "CalendarSettingsVM"

data class CalendarSettingsState(
    val loading: Boolean = true,
    val calendar: CalendarSettings? = null,
    val colors: List<CalendarColor> = emptyList(),
    val accountColors: Boolean = true,
    val timedReminder: Int = CalendarDefaults.INHERIT,
    val allDayReminder: Int = CalendarDefaults.INHERIT,
)

sealed interface CalendarSettingsEffect {
    data object Closed : CalendarSettingsEffect

    data object Failed : CalendarSettingsEffect
}

class CalendarSettingsViewModel(application: Application, saved: SavedStateHandle) :
    AndroidViewModel(application) {

    private val id: Long = saved[EXTRA_CALENDAR_ID] ?: -1L
    private val store = CalendarSettingsStore(application.contentResolver)
    private val prefs = GeneralPreferences.getSharedPreferences(application)
    private val _state = MutableStateFlow(CalendarSettingsState())
    val state: StateFlow<CalendarSettingsState> = _state.asStateFlow()
    private val _effects = Channel<CalendarSettingsEffect>(Channel.BUFFERED)
    val effects: Flow<CalendarSettingsEffect> = _effects.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val calendar =
                withContext(Dispatchers.IO) {
                    tryOrLog(TAG, "load the calendar", null) { store.load(id) }
                }
            if (calendar == null) {
                _effects.send(CalendarSettingsEffect.Closed)
                return@launch
            }
            val own =
                withContext(Dispatchers.IO) {
                    tryOrLog(TAG, "load the colours", emptyList()) {
                        store.accountColors(calendar.accountName, calendar.accountType)
                    }
                }
            _state.value =
                CalendarSettingsState(
                    loading = false,
                    calendar = calendar,
                    colors = displayed(own.ifEmpty { defaultColors() }),
                    accountColors = own.isNotEmpty(),
                    timedReminder = reminder(CalendarDefaults.reminderKey(id)),
                    allDayReminder = reminder(CalendarDefaults.allDayReminderKey(id)),
                )
        }
    }

    fun setVisible(visible: Boolean) = write { store.setVisible(id, visible) }

    fun setColor(color: CalendarColor) = write { store.setColor(id, color) }

    fun rename(name: String) = write { store.rename(id, name) }

    fun delete() {
        val calendar = _state.value.calendar ?: return
        viewModelScope.launch {
            val deleted =
                withContext(Dispatchers.IO) {
                    tryOrLog(TAG, "delete the calendar", false) {
                        ICalendarRepository.get(getApplication())
                            .deleteLocalCalendar(calendar.accountName, id)
                    }
                }
            _effects.send(
                if (deleted) CalendarSettingsEffect.Closed else CalendarSettingsEffect.Failed
            )
        }
    }

    fun setReminder(allDay: Boolean, minutes: Int) {
        val key =
            if (allDay) CalendarDefaults.allDayReminderKey(id) else CalendarDefaults.reminderKey(id)
        prefs.edit().putString(key, minutes.toString()).apply()
        _state.update {
            if (allDay) it.copy(allDayReminder = minutes) else it.copy(timedReminder = minutes)
        }
    }

    private fun write(block: () -> Boolean) {
        viewModelScope.launch {
            val ok =
                withContext(Dispatchers.IO) { tryOrLog(TAG, "change the calendar", false, block) }
            if (!ok) _effects.send(CalendarSettingsEffect.Failed)
            load()
        }
    }

    private fun reminder(key: String): Int =
        prefs.getString(key, CalendarDefaults.INHERIT_STRING)?.toIntOrNull()
            ?: CalendarDefaults.INHERIT

    private fun defaultColors(): List<CalendarColor> =
        getApplication<Application>().resources.getIntArray(R.array.defaultCalendarColors).map {
            CalendarColor(it, null)
        }

    private fun displayed(colors: List<CalendarColor>): List<CalendarColor> =
        colors
            .map {
                CalendarColor(Utils.getDisplayColorFromColor(getApplication(), it.color), it.key)
            }
            .distinctBy { it.color }
            .sortedWith(compareBy({ hsv(it.color)[0] }, { -hsv(it.color)[1] }))

    companion object {
        const val EXTRA_CALENDAR_ID = "calendarId"
    }
}

private fun hsv(color: Int) = FloatArray(HSV_SIZE).also { Color.colorToHSV(color, it) }

private const val HSV_SIZE = 3
