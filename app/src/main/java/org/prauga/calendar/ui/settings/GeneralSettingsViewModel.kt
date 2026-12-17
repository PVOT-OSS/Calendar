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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.prauga.calendar.settings.GeneralPreferences
import org.prauga.calendar.settings.GeneralSettings
import org.prauga.calendar.settings.GeneralSettingsStore
import org.prauga.calendar.timezonepicker.TimeZoneData

data class TimeZoneOption(val id: String, val name: String, val offset: String)

data class GeneralSettingsState(
    val settings: GeneralSettings,
    val timeZones: List<TimeZoneOption> = emptyList(),
)

class GeneralSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val store = GeneralSettingsStore(application)
    private val _state = MutableStateFlow(GeneralSettingsState(store.load()))
    val state: StateFlow<GeneralSettingsState> = _state.asStateFlow()

    fun reload() = _state.update { it.copy(settings = store.load()) }

    fun setTheme(value: String) = change { store.setTheme(value) }

    fun setPureBlack(value: Boolean) = change {
        store.setDisplayFlag(GeneralPreferences.KEY_PURE_BLACK_NIGHT_MODE, value)
    }

    fun setRealEventColors(value: Boolean) = change {
        store.setDisplayFlag(GeneralPreferences.KEY_REAL_EVENT_COLORS, value)
    }

    fun setHideDeclined(value: Boolean) = change { store.setHideDeclined(value) }

    fun setHomeTimeZoneEnabled(value: Boolean) = change { store.setHomeTimeZoneEnabled(value) }

    fun setHomeTimeZone(id: String) = change { store.setHomeTimeZone(id) }

    fun setAskSnoozeDelay(value: Boolean) = change { store.setAskSnoozeDelay(value) }

    fun setString(key: String, value: String) = change { store.setString(key, value) }

    fun loadTimeZones() {
        if (_state.value.timeZones.isNotEmpty()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val zones =
                withContext(Dispatchers.IO) {
                    val data = TimeZoneData(app, _state.value.settings.homeTimeZone, 0)
                    (0 until data.size()).map {
                        val zone = data.get(it)
                        TimeZoneOption(
                            zone.mTzId,
                            zone.mDisplayName ?: zone.mTzId,
                            zone.getGmtDisplayName(app).toString(),
                        )
                    }
                }
            _state.update { it.copy(timeZones = zones) }
        }
    }

    private fun change(block: () -> Unit) {
        block()
        reload()
    }
}
