/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.settings

import android.accounts.AccountManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import com.prauga.pvot.designsystem.theme.PvotAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.prauga.calendar.R
import org.prauga.calendar.alerts.channelId
import org.prauga.calendar.icalendar.IcalExporter
import org.prauga.calendar.ui.settings.CalendarSettingsEffect
import org.prauga.calendar.ui.settings.CalendarSettingsScreen
import org.prauga.calendar.ui.settings.CalendarSettingsViewModel

class CalendarSettingsActivity : PvotBaseActivity() {

    private val viewModel: CalendarSettingsViewModel by viewModels()

    private val export =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
            if (uri != null) export(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            viewModel.effects.flowWithLifecycle(lifecycle).collect {
                when (it) {
                    CalendarSettingsEffect.Closed -> finish()
                    CalendarSettingsEffect.Failed -> toast(R.string.ui_save_failed)
                }
            }
        }
        setPvotContent {
            PvotAppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val accountType = state.calendar?.accountType
                val accountApp = remember(accountType) { accountType?.let(::accountApp) }
                CalendarSettingsScreen(
                    state = state,
                    accountApp = accountApp?.first,
                    onBack = ::finish,
                    onVisible = viewModel::setVisible,
                    onNotifications = ::openNotifications,
                    onColor = viewModel::setColor,
                    onRename = viewModel::rename,
                    onReminder = viewModel::setReminder,
                    onExport = {
                        val name =
                            state.calendar?.displayName?.takeIf { it.isNotBlank() } ?: "calendar"
                        export.launch(name.replace("\\W+".toRegex(), "_") + ".ics")
                    },
                    onConfigure = { accountApp?.second?.let(::startActivity) },
                    onDelete = viewModel::delete,
                )
            }
        }
    }

    private fun openNotifications() {
        val id = intent.getLongExtra(CalendarSettingsViewModel.EXTRA_CALENDAR_ID, -1)
        startActivity(
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channelId(id))
        )
    }

    private fun export(uri: Uri) {
        val id = intent.getLongExtra(CalendarSettingsViewModel.EXTRA_CALENDAR_ID, -1)
        lifecycleScope.launch {
            val done =
                withContext(Dispatchers.IO) { IcalExporter(applicationContext).exportTo(id, uri) }
            toast(if (done) R.string.cal_export_success else R.string.cal_export_error)
        }
    }

    private fun accountApp(accountType: String): Pair<String, Intent?>? =
        AccountManager.get(this)
            .authenticatorTypes
            .firstOrNull { it.type == accountType }
            ?.let { description ->
                try {
                    val label =
                        packageManager
                            .getResourcesForApplication(description.packageName)
                            .getString(description.labelId)
                    label to packageManager.getLaunchIntentForPackage(description.packageName)
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            }

    private fun toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
