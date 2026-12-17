/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.prauga.calendar.R
import org.prauga.calendar.common.tryOrLog
import org.prauga.calendar.persistence.Calendar
import org.prauga.calendar.persistence.ICalendarRepository

private const val TAG = "SettingsViewModel"

data class CalendarAccount(
    val name: String,
    val type: String,
    val calendars: List<Calendar>,
)

data class SettingsState(val accounts: List<CalendarAccount> = emptyList()) {
    companion object {
        fun from(calendars: List<Calendar>): SettingsState =
            SettingsState(
                calendars
                    .groupBy { it.accountName to it.accountType }
                    .map { (account, own) ->
                        CalendarAccount(
                            name = account.first,
                            type = account.second,
                            calendars =
                                own.sortedWith(
                                    compareBy({ !it.isPrimary }, { it.displayName?.lowercase() })
                                ),
                        )
                    }
                    .sortedBy { account -> account.calendars.none { it.isLocal } }
            )
    }
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ICalendarRepository.get(application)
    private val _addFailed = Channel<Unit>(Channel.BUFFERED)
    val addFailed: Flow<Unit> = _addFailed.receiveAsFlow()

    val state: StateFlow<SettingsState> =
        repository
            .getCalendarsOrderedByAccount()
            .map(SettingsState::from)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SettingsState())

    fun addOfflineCalendar(name: String) {
        val account = getApplication<Application>().getString(R.string.offline_account_name)
        viewModelScope.launch {
            val added =
                withContext(Dispatchers.IO) {
                    tryOrLog(TAG, "add the calendar", null) {
                        repository.addLocalCalendar(account, name)
                    }
                }
            if (added == null) _addFailed.send(Unit)
        }
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}
