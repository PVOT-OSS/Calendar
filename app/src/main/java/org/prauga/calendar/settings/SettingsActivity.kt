/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.settings

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import com.prauga.pvot.designsystem.theme.PvotAppTheme
import kotlinx.coroutines.launch
import org.prauga.calendar.R
import org.prauga.calendar.ui.ExternalApps
import org.prauga.calendar.ui.settings.CalendarSettingsViewModel
import org.prauga.calendar.ui.settings.SettingsScreen
import org.prauga.calendar.ui.settings.SettingsViewModel

class SettingsActivity : PvotBaseActivity() {

    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            viewModel.addFailed.flowWithLifecycle(lifecycle).collect {
                Toast.makeText(
                        this@SettingsActivity,
                        R.string.ui_add_calendar_failed,
                        Toast.LENGTH_SHORT,
                    )
                    .show()
            }
        }
        setPvotContent {
            PvotAppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = state,
                    onBack = ::finish,
                    onGeneral = {
                        startActivity(Intent(this, GeneralSettingsActivity::class.java))
                    },
                    onCalendar = {
                        startActivity(
                            Intent(this, CalendarSettingsActivity::class.java)
                                .putExtra(CalendarSettingsViewModel.EXTRA_CALENDAR_ID, it)
                        )
                    },
                    onAddOffline = viewModel::addOfflineCalendar,
                    onAddCalDav = { ExternalApps.addCalDavAccount(this) },
                    onAddEteSync = { ExternalApps.openOrInstall(this, ExternalApps.ETESYNC) },
                )
            }
        }
    }

    private fun open(fragment: String, arguments: Bundle? = null) =
        startActivity(
            Intent(this, SettingsFragmentActivity::class.java)
                .putExtra(EXTRA_SHOW_FRAGMENT, fragment)
                .putExtra(EXTRA_FRAGMENT_ARGUMENTS, arguments)
        )
}
