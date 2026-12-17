/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.settings

import android.content.Intent
import android.os.Bundle
import android.provider.SearchRecentSuggestions
import android.provider.Settings
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import com.prauga.pvot.designsystem.theme.PvotAppTheme
import org.prauga.calendar.CalendarRecentSuggestionsProvider
import org.prauga.calendar.R
import org.prauga.calendar.Utils
import org.prauga.calendar.ui.settings.GeneralChoice
import org.prauga.calendar.ui.settings.GeneralSettingsActions
import org.prauga.calendar.ui.settings.GeneralSettingsScreen
import org.prauga.calendar.ui.settings.GeneralSettingsViewModel

class GeneralSettingsActivity : PvotBaseActivity() {

    private val viewModel: GeneralSettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val actions =
            GeneralSettingsActions(
                onBack = ::finish,
                onChoice = { choice, value ->
                    if (choice == GeneralChoice.Theme) viewModel.setTheme(value)
                    else viewModel.setString(choice.key, value)
                },
                onPureBlack = viewModel::setPureBlack,
                onRealEventColors = viewModel::setRealEventColors,
                onHideDeclined = viewModel::setHideDeclined,
                onHomeTimeZoneEnabled = viewModel::setHomeTimeZoneEnabled,
                onHomeTimeZone = viewModel::setHomeTimeZone,
                onLoadTimeZones = viewModel::loadTimeZones,
                onAskSnoozeDelay = viewModel::setAskSnoozeDelay,
                onWorkingHours = { open(SettingsPageActivity.Page.WorkingHours) },
                onExtraCalendars = { open(SettingsPageActivity.Page.ExtraCalendars) },
                onClearSearchHistory = ::clearSearchHistory,
                onNotifications = {
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    )
                },
                onQuickResponses = { open(SettingsPageActivity.Page.QuickResponses) },
            )
        setPvotContent {
            PvotAppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                GeneralSettingsScreen(state, actions)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.reload()
    }

    private fun open(page: SettingsPageActivity.Page) =
        startActivity(
            Intent(this, SettingsPageActivity::class.java)
                .putExtra(SettingsPageActivity.EXTRA_PAGE, page.ordinal)
        )

    private fun clearSearchHistory() {
        SearchRecentSuggestions(
                this,
                Utils.getSearchAuthority(this),
                CalendarRecentSuggestionsProvider.MODE,
            )
            .clearHistory()
        Toast.makeText(this, R.string.search_history_cleared, Toast.LENGTH_SHORT).show()
    }
}
