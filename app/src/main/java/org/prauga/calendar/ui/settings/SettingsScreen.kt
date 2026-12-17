/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import com.prauga.pvot.designsystem.components.list.PvotRowIconStyle
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import org.prauga.calendar.R
import org.prauga.calendar.persistence.Calendar

@Composable
fun SettingsScreen(
    state: SettingsState,
    onBack: () -> Unit,
    onGeneral: () -> Unit,
    onCalendar: (Long) -> Unit,
    onAddOffline: (String) -> Unit,
    onAddCalDav: () -> Unit,
    onAddEteSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    PvotSubScreen(stringResource(R.string.preferences_title), onBack, modifier) {
        item {
            PvotListGroup {
                item {
                    ActionRow(
                        R.string.preferences_list_general,
                        R.drawable.outline_settings,
                        onGeneral,
                        opensScreen = true,
                    )
                }
            }
        }
        items(state.accounts, key = { "${it.type}/${it.name}" }) { account ->
            PvotListGroup(title = account.name) {
                account.calendars.forEach { calendar ->
                    item { CalendarRow(calendar, onClick = { onCalendar(calendar.id) }) }
                }
            }
        }
        item {
            PvotListGroup {
                item {
                    ActionRow(
                        R.string.preferences_list_add_offline,
                        R.drawable.ic_ui_add,
                        { adding = true },
                    )
                }
                item {
                    ActionRow(
                        R.string.preferences_list_add_remote,
                        R.drawable.ic_ui_add,
                        onAddCalDav,
                    )
                }
                item {
                    ActionRow(
                        R.string.preferences_list_add_remote_etesync,
                        R.drawable.ic_ui_add,
                        onAddEteSync,
                    )
                }
            }
        }
    }
    AddOfflineDialog(
        visible = adding,
        onDismiss = { adding = false },
        onAdd = {
            adding = false
            onAddOffline(it)
        },
    )
}

@Composable
private fun ActionRow(
    title: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    opensScreen: Boolean = false,
) {
    PvotPreferenceRow(
        title = stringResource(title),
        onClick = onClick,
        icon = { Icon(painterResource(icon), null) },
        iconStyle = PvotRowIconStyle.Plain,
        showChevron = opensScreen,
    )
}

@Composable
private fun CalendarRow(calendar: Calendar, onClick: () -> Unit) {
    val (icon, summary) =
        when {
            !calendar.syncEvents ->
                R.drawable.ic_sync_off_light to R.string.preferences_list_calendar_summary_sync_off
            !calendar.visible ->
                R.drawable.circle_outline to R.string.preferences_list_calendar_summary_invisible
            else -> R.drawable.circle to null
        }
    PvotPreferenceRow(
        title =
            calendar.displayName?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.preferences_calendar_no_display_name),
        onClick = onClick,
        summary = summary?.let { stringResource(it) },
        icon = { Icon(painterResource(icon), null, tint = Color(calendar.color)) },
        iconStyle = PvotRowIconStyle.Plain,
    )
}

@Composable
private fun AddOfflineDialog(visible: Boolean, onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var name by rememberSaveable(visible) { mutableStateOf("") }
    var missing by rememberSaveable(visible) { mutableStateOf(false) }
    PvotDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.preferences_list_add_offline_title),
        message = stringResource(R.string.preferences_list_add_offline_message),
        content = {
            PvotTextField(
                value = name,
                onValueChange = {
                    name = it
                    missing = false
                },
                label = stringResource(R.string.preferences_list_add_offline_name),
                supportingText =
                    if (missing) stringResource(R.string.preferences_list_add_offline_error_empty)
                    else null,
                isError = missing,
                singleLine = true,
            )
        },
    ) {
        PvotDialogAction(
            label = stringResource(R.string.preferences_list_add_offline_button),
            onClick = { if (name.isBlank()) missing = true else onAdd(name.trim()) },
        )
        PvotDialogAction(
            label = stringResource(R.string.preferences_list_add_offline_cancel),
            onClick = onDismiss,
            style = PvotDialogActionStyle.Neutral,
        )
    }
}
