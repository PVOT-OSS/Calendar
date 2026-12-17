/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotBottomSheet
import com.prauga.pvot.designsystem.components.PvotChoiceSheet
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import com.prauga.pvot.designsystem.components.list.PvotRowIconStyle
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import org.prauga.calendar.R
import org.prauga.calendar.event.EventViewUtils
import org.prauga.calendar.persistence.CalendarColor
import org.prauga.calendar.persistence.CalendarSettings
import org.prauga.calendar.settings.CalendarDefaults
import org.prauga.calendar.settings.GeneralPreferences
import org.prauga.calendar.settings.allDayReminderLabel

private enum class Open {
    None,
    Color,
    Name,
    Timed,
    AllDay,
    Delete,
}

@Composable
fun CalendarSettingsScreen(
    state: CalendarSettingsState,
    accountApp: String?,
    onBack: () -> Unit,
    onVisible: (Boolean) -> Unit,
    onNotifications: () -> Unit,
    onColor: (CalendarColor) -> Unit,
    onRename: (String) -> Unit,
    onReminder: (allDay: Boolean, minutes: Int) -> Unit,
    onExport: () -> Unit,
    onConfigure: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val calendar = state.calendar
    var open by rememberSaveable { mutableStateOf(Open.None) }
    val title =
        calendar?.displayName?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.preferences_calendar_no_display_name)
    PvotSubScreen(title, onBack, modifier) {
        if (calendar == null) return@PvotSubScreen
        item { MainGroup(calendar, onVisible, onNotifications, { open = it }) }
        item { RemindersGroup(state, { open = it }) }
        item { ActionsGroup(calendar, accountApp, onExport, onConfigure, { open = Open.Delete }) }
        item { Information(calendar, accountApp) }
    }
    ColorSheet(
        visible = open == Open.Color,
        state = state,
        onDismiss = { open = Open.None },
        onSelect = {
            open = Open.None
            onColor(it)
        },
    )
    RenameDialog(
        visible = open == Open.Name,
        current = calendar?.displayName.orEmpty(),
        onDismiss = { open = Open.None },
        onRename = {
            open = Open.None
            onRename(it)
        },
    )
    ReminderSheet(
        visible = open == Open.Timed || open == Open.AllDay,
        allDay = open == Open.AllDay,
        selected = if (open == Open.AllDay) state.allDayReminder else state.timedReminder,
        onDismiss = { open = Open.None },
        onSelect = { allDay, minutes ->
            open = Open.None
            onReminder(allDay, minutes)
        },
    )
    DeleteDialog(open == Open.Delete, { open = Open.None }, onDelete)
}

@Composable
private fun MainGroup(
    calendar: CalendarSettings,
    onVisible: (Boolean) -> Unit,
    onNotifications: () -> Unit,
    onOpen: (Open) -> Unit,
) {
    PvotListGroup {
        item {
            PvotSwitchRow(
                title = stringResource(R.string.preferences_calendar_visible),
                checked = calendar.visible,
                onCheckedChange = onVisible,
            )
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.preferences_manage_notifications),
                onClick = onNotifications,
            )
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.preferences_calendar_color),
                onClick = { onOpen(Open.Color) },
                icon = { Swatch(calendar.color, RowSwatch) },
                iconStyle = PvotRowIconStyle.Plain,
                showChevron = false,
            )
        }
        if (calendar.isLocal) {
            item {
                PvotPreferenceRow(
                    title = stringResource(R.string.preferences_calendar_display_name),
                    onClick = { onOpen(Open.Name) },
                    showChevron = false,
                )
            }
        }
    }
}

@Composable
private fun RemindersGroup(state: CalendarSettingsState, onOpen: (Open) -> Unit) {
    PvotListGroup(title = stringResource(R.string.calendar_default_notifications)) {
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.calendar_default_reminder_timed),
                onClick = { onOpen(Open.Timed) },
                value = reminderLabel(state.timedReminder, allDay = false),
                showChevron = false,
            )
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.calendar_default_reminder_allday),
                onClick = { onOpen(Open.AllDay) },
                value = reminderLabel(state.allDayReminder, allDay = true),
                showChevron = false,
            )
        }
    }
}

@Composable
private fun ActionsGroup(
    calendar: CalendarSettings,
    accountApp: String?,
    onExport: () -> Unit,
    onConfigure: () -> Unit,
    onDelete: () -> Unit,
) {
    PvotListGroup {
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.cal_export_calendar_title),
                summary = stringResource(R.string.cal_export_calendar_summary),
                onClick = onExport,
                showChevron = false,
            )
        }
        if (!calendar.isLocal && accountApp != null) {
            item {
                PvotPreferenceRow(
                    title =
                        stringResource(R.string.preferences_calendar_configure_account, accountApp),
                    onClick = onConfigure,
                )
            }
        }
        if (calendar.isLocal) {
            item {
                PvotPreferenceRow(
                    title = stringResource(R.string.preferences_calendar_delete),
                    onClick = onDelete,
                    showChevron = false,
                )
            }
        }
    }
}

@Composable
private fun Information(calendar: CalendarSettings, accountApp: String?) {
    PvotListGroup(title = stringResource(R.string.preferences_calendar_info_category)) {
        item {
            PvotListRow(
                title =
                    stringResource(R.string.preferences_calendar_number_of_events, calendar.events)
            )
        }
        if (calendar.isLocal) {
            item {
                PvotListRow(
                    title = stringResource(R.string.preferences_calendar_account_local),
                    supportingText = stringResource(R.string.preferences_list_add_offline_message),
                )
            }
        } else if (accountApp != null) {
            item {
                PvotListRow(
                    title = stringResource(R.string.preferences_calendar_account, accountApp),
                    supportingText = calendar.accountName,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSheet(
    visible: Boolean,
    state: CalendarSettingsState,
    onDismiss: () -> Unit,
    onSelect: (CalendarColor) -> Unit,
) {
    PvotBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.preferences_calendar_color),
    ) {
        if (!state.accountColors && state.calendar?.isLocal == false) {
            Text(
                text = stringResource(R.string.preferences_calendar_color_warning_message),
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val current = state.calendar?.color
            val label = stringResource(R.string.preferences_calendar_color)
            state.colors.forEach { option ->
                Box(
                    Modifier.semantics {
                            contentDescription = label
                            selected = option.color == current
                        }
                        .clickable(role = Role.RadioButton) { onSelect(option) }
                ) {
                    Swatch(option.color, SheetSwatch, selected = option.color == current)
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Int, size: Dp, selected: Boolean = false) {
    Box(
        Modifier.size(size).background(Color(color), CircleShape).let {
            if (selected) it.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else it
        }
    )
}

@Composable
private fun RenameDialog(
    visible: Boolean,
    current: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
) {
    var name by rememberSaveable(visible) { mutableStateOf(current) }
    PvotDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.preferences_calendar_display_name),
        content = {
            PvotTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.preferences_list_add_offline_name),
                singleLine = true,
            )
        },
    ) {
        PvotDialogAction(
            label = stringResource(R.string.ui_done),
            onClick = { if (name.isNotBlank()) onRename(name.trim()) },
            enabled = name.isNotBlank(),
        )
        PvotDialogAction(
            label = stringResource(R.string.ui_cancel),
            onClick = onDismiss,
            style = PvotDialogActionStyle.Neutral,
        )
    }
}

@Composable
private fun ReminderSheet(
    visible: Boolean,
    allDay: Boolean,
    selected: Int,
    onDismiss: () -> Unit,
    onSelect: (Boolean, Int) -> Unit,
) {
    val values =
        listOf(CalendarDefaults.INHERIT) +
            if (allDay) CalendarDefaults.ALL_DAY_REMINDERS.toList()
            else stringArrayResource(R.array.preferences_default_reminder_values).map { it.toInt() }
    val labels = values.map { reminderLabel(it, allDay) }
    PvotChoiceSheet(
        visible = visible,
        title =
            stringResource(
                if (allDay) R.string.calendar_default_reminder_allday
                else R.string.calendar_default_reminder_timed
            ),
        entries = labels,
        selected = values.indexOf(selected),
        onDismiss = onDismiss,
        onSelect = { onSelect(allDay, values[it]) },
    )
}

@Composable
private fun reminderLabel(minutes: Int, allDay: Boolean): String {
    val context = LocalContext.current
    return when {
        minutes == CalendarDefaults.INHERIT ->
            stringResource(
                if (allDay) R.string.calendar_default_reminder_same
                else R.string.calendar_default_reminder_inherit
            )
        minutes == GeneralPreferences.NO_REMINDER || !allDay ->
            EventViewUtils.constructReminderLabel(context, minutes, false)
        else -> allDayReminderLabel(context, minutes)
    }
}

private val RowSwatch = 24.dp
private val SheetSwatch = 44.dp

@Composable
private fun DeleteDialog(visible: Boolean, onDismiss: () -> Unit, onDelete: () -> Unit) {
    PvotDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.preferences_calendar_delete),
        message = stringResource(R.string.preferences_calendar_delete_message),
        destructive = true,
    ) {
        PvotDialogAction(
            label = stringResource(R.string.preferences_calendar_delete_delete),
            onClick = {
                onDismiss()
                onDelete()
            },
            style = PvotDialogActionStyle.Destructive,
        )
        PvotDialogAction(
            label = stringResource(R.string.preferences_calendar_delete_cancel),
            onClick = onDismiss,
            style = PvotDialogActionStyle.Neutral,
        )
    }
}
