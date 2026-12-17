/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import com.prauga.pvot.designsystem.theme.PvotAppTheme
import org.prauga.calendar.ui.settings.ExtraCalendarsScreen
import org.prauga.calendar.ui.settings.QuickResponsesScreen
import org.prauga.calendar.ui.settings.SettingsPagesActions
import org.prauga.calendar.ui.settings.SettingsPagesEvent
import org.prauga.calendar.ui.settings.SettingsPagesViewModel
import org.prauga.calendar.ui.settings.WorkingHoursScreen

class SettingsPageActivity : PvotBaseActivity() {

    enum class Page {
        WorkingHours,
        ExtraCalendars,
        QuickResponses,
    }

    private val viewModel: SettingsPagesViewModel by viewModels()

    private val contacts =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.onEvent(SettingsPagesEvent.Birthdays(true))
        }

    private val tasks =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result.values.any { it }) viewModel.onEvent(SettingsPagesEvent.Tasks(true))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page =
            Page.entries.getOrNull(intent.getIntExtra(EXTRA_PAGE, -1))
                ?: run {
                    finish()
                    return
                }
        val actions =
            SettingsPagesActions(
                onWorkingHoursEnabled = {
                    viewModel.onEvent(SettingsPagesEvent.WorkingHoursEnabled(it))
                },
                onWorkingHoursStart = {
                    viewModel.onEvent(SettingsPagesEvent.WorkingHoursStart(it))
                },
                onWorkingHoursEnd = { viewModel.onEvent(SettingsPagesEvent.WorkingHoursEnd(it)) },
                onWorkingDays = { viewModel.onEvent(SettingsPagesEvent.WorkingDays(it)) },
                onBirthdays = ::setBirthdays,
                onHolidayCountries = { viewModel.onEvent(SettingsPagesEvent.HolidayCountries(it)) },
                onAlternateCalendar = {
                    viewModel.onEvent(SettingsPagesEvent.AlternateCalendar(it))
                },
                onTasks = ::setTasks,
                onQuickResponse = { index, text ->
                    viewModel.onEvent(SettingsPagesEvent.QuickResponse(index, text))
                },
            )
        setPvotContent {
            PvotAppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                when (page) {
                    Page.WorkingHours -> WorkingHoursScreen(state, ::finish, actions)
                    Page.ExtraCalendars -> ExtraCalendarsScreen(state, ::finish, actions)
                    Page.QuickResponses -> QuickResponsesScreen(state, ::finish, actions)
                }
            }
        }
    }

    private fun setBirthdays(value: Boolean) {
        if (value && !granted(Manifest.permission.READ_CONTACTS)) {
            contacts.launch(Manifest.permission.READ_CONTACTS)
        } else {
            viewModel.onEvent(SettingsPagesEvent.Birthdays(value))
        }
    }

    private fun setTasks(value: Boolean) {
        val missing = viewModel.tasksPermissions().filterNot(::granted)
        if (value && missing.isNotEmpty()) tasks.launch(missing.toTypedArray())
        else viewModel.onEvent(SettingsPagesEvent.Tasks(value))
    }

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        const val EXTRA_PAGE = "page"
    }
}
