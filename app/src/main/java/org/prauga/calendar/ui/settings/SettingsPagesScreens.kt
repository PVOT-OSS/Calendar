/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.R as PvotR
import com.prauga.pvot.designsystem.components.PvotBottomSheet
import com.prauga.pvot.designsystem.components.PvotChoiceSheet
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import java.text.DateFormatSymbols
import java.util.Calendar
import org.prauga.calendar.AlternateCalendar
import org.prauga.calendar.R
import org.prauga.calendar.holidays.HolidaySync
import org.prauga.calendar.settings.ExtraCalendarsSettings
import org.prauga.calendar.settings.WorkingHoursSettings
import org.prauga.calendar.settings.WorkingHoursStore

private val Times = (0..WorkingHoursStore.DAY step WorkingHoursStore.STEP).toList()

@Composable
fun WorkingHoursScreen(
    state: SettingsPagesState,
    onBack: () -> Unit,
    actions: SettingsPagesActions,
    modifier: Modifier = Modifier,
) {
    val hours = state.workingHours
    var open by rememberSaveable { mutableStateOf("") }
    val symbols = DateFormatSymbols.getInstance(LocalConfiguration.current.locales[0])
    val labels = Times.map { timeLabel(it) }
    PvotSubScreen(stringResource(R.string.working_hours_title), onBack, modifier) {
        item { WorkingHoursGroup(hours, symbols, actions) { open = it } }
    }
    val pickingStart = open == "start"
    PvotChoiceSheet(
        visible = pickingStart || open == "end",
        title =
            stringResource(
                if (pickingStart) R.string.working_hours_start else R.string.working_hours_end
            ),
        entries = labels,
        selected = Times.indexOf(if (pickingStart) hours.start else hours.end),
        onDismiss = { open = "" },
        onSelect = {
            open = ""
            if (pickingStart) actions.onWorkingHoursStart(Times[it])
            else actions.onWorkingHoursEnd(Times[it])
        },
    )
    MultiChoiceSheet(
        visible = open == "days",
        title = stringResource(R.string.working_hours_days),
        choices =
            Choices(
                WorkingHoursStore.WEEK.map { it.toString() to symbols.weekdays[it] },
                hours.days.map { it.toString() }.toSet(),
            ),
        onDismiss = { open = "" },
        onDone = { actions.onWorkingDays(it.mapNotNull { day -> day.toIntOrNull() }.toSet()) },
    )
}

@Composable
fun ExtraCalendarsScreen(
    state: SettingsPagesState,
    onBack: () -> Unit,
    actions: SettingsPagesActions,
    modifier: Modifier = Modifier,
) {
    val extra = state.extra
    var open by rememberSaveable { mutableStateOf("") }
    val types = listOf(AlternateCalendar.NONE) + AlternateCalendar.TYPES
    val typeLabels = types.map {
        if (it == AlternateCalendar.NONE) stringResource(R.string.alternate_calendar_none)
        else AlternateCalendar.displayName(it)
    }
    PvotSubScreen(stringResource(R.string.extra_calendars_title), onBack, modifier) {
        item {
            ExtraCalendarsGroup(
                extra,
                typeLabels[types.indexOf(extra.alternateCalendar).coerceAtLeast(0)],
                actions,
            ) {
                open = it
            }
        }
    }
    PvotChoiceSheet(
        visible = open == "alternate",
        title = stringResource(R.string.alternate_calendar_pref_title),
        entries = typeLabels,
        selected = types.indexOf(extra.alternateCalendar),
        onDismiss = { open = "" },
        onSelect = {
            open = ""
            actions.onAlternateCalendar(types[it])
        },
    )
    MultiChoiceSheet(
        visible = open == "holidays",
        title = stringResource(R.string.holidays_pref_title),
        choices =
            Choices(
                state.countries.map { it to HolidaySync.countryName(it) },
                extra.holidayCountries,
            ),
        onDismiss = { open = "" },
        onDone = actions.onHolidayCountries,
    )
}

@Composable
fun QuickResponsesScreen(
    state: SettingsPagesState,
    onBack: () -> Unit,
    actions: SettingsPagesActions,
    modifier: Modifier = Modifier,
) {
    var editing by rememberSaveable { mutableStateOf(-1) }
    PvotSubScreen(stringResource(R.string.quick_response_settings), onBack, modifier) {
        item {
            PvotListGroup {
                state.quickResponses.forEachIndexed { index, response ->
                    item {
                        PvotPreferenceRow(
                            title = response,
                            onClick = { editing = index },
                            showChevron = false,
                        )
                    }
                }
            }
        }
    }
    var text by
        rememberSaveable(editing) {
            mutableStateOf(state.quickResponses.getOrNull(editing).orEmpty())
        }
    PvotDialog(
        visible = editing >= 0,
        onDismissRequest = { editing = -1 },
        title = stringResource(R.string.quick_response_settings_edit_title),
        content = { PvotTextField(value = text, onValueChange = { text = it }) },
    ) {
        PvotDialogAction(
            label = stringResource(R.string.ui_done),
            onClick = {
                if (text.isNotBlank()) actions.onQuickResponse(editing, text.trim())
                editing = -1
            },
            enabled = text.isNotBlank(),
        )
        PvotDialogAction(
            label = stringResource(R.string.ui_cancel),
            onClick = { editing = -1 },
            style = PvotDialogActionStyle.Neutral,
        )
    }
}

@Composable
private fun WorkingHoursGroup(
    hours: WorkingHoursSettings,
    symbols: DateFormatSymbols,
    actions: SettingsPagesActions,
    onOpen: (String) -> Unit,
) {
    PvotListGroup {
        item {
            PvotSwitchRow(
                title = stringResource(R.string.working_hours_enable),
                summary = stringResource(R.string.working_hours_enable_summary),
                checked = hours.enabled,
                onCheckedChange = actions.onWorkingHoursEnabled,
            )
        }
        item {
            ValueRow(R.string.working_hours_start, timeLabel(hours.start), hours.enabled) {
                onOpen("start")
            }
        }
        item {
            ValueRow(R.string.working_hours_end, timeLabel(hours.end), hours.enabled) {
                onOpen("end")
            }
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.working_hours_days),
                summary =
                    WorkingHoursStore.WEEK.filter { it in hours.days }
                        .joinToString(", ") { symbols.shortWeekdays[it] },
                onClick = { onOpen("days") },
                enabled = hours.enabled,
                showChevron = false,
            )
        }
    }
}

@Composable
private fun ExtraCalendarsGroup(
    extra: ExtraCalendarsSettings,
    alternateLabel: String,
    actions: SettingsPagesActions,
    onOpen: (String) -> Unit,
) {
    PvotListGroup {
        item {
            PvotSwitchRow(
                title = stringResource(R.string.birthdays_pref_title),
                summary = stringResource(R.string.birthdays_pref_summary),
                checked = extra.birthdays,
                onCheckedChange = actions.onBirthdays,
            )
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.holidays_pref_title),
                summary =
                    extra.holidayCountries
                        .map { HolidaySync.countryName(it) }
                        .sorted()
                        .joinToString(", ")
                        .ifEmpty { stringResource(R.string.holidays_pref_summary) },
                onClick = { onOpen("holidays") },
                showChevron = false,
            )
        }
        item {
            ValueRow(
                R.string.alternate_calendar_pref_title,
                alternateLabel,
            ) {
                onOpen("alternate")
            }
        }
        item {
            PvotSwitchRow(
                title = stringResource(R.string.tasks_pref_title),
                summary =
                    stringResource(
                        if (extra.tasksAvailable) R.string.tasks_pref_summary
                        else R.string.tasks_pref_summary_none
                    ),
                checked = extra.tasks,
                onCheckedChange = actions.onTasks,
                enabled = extra.tasksAvailable || extra.tasks,
            )
        }
    }
}

@Immutable
private data class Choices(val entries: List<Pair<String, String>>, val selected: Set<String>)

class SettingsPagesActions(
    val onWorkingHoursEnabled: (Boolean) -> Unit,
    val onWorkingHoursStart: (Int) -> Unit,
    val onWorkingHoursEnd: (Int) -> Unit,
    val onWorkingDays: (Set<Int>) -> Unit,
    val onBirthdays: (Boolean) -> Unit,
    val onHolidayCountries: (Set<String>) -> Unit,
    val onAlternateCalendar: (String) -> Unit,
    val onTasks: (Boolean) -> Unit,
    val onQuickResponse: (Int, String) -> Unit,
)

@Composable
private fun ValueRow(title: Int, value: String, enabled: Boolean = true, onClick: () -> Unit) {
    PvotPreferenceRow(
        title = stringResource(title),
        value = value,
        onClick = onClick,
        enabled = enabled,
        showChevron = false,
    )
}

@Composable
private fun MultiChoiceSheet(
    visible: Boolean,
    title: String,
    choices: Choices,
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit,
) {
    val selected = choices.selected
    var chosen by rememberSaveable(visible) { mutableStateOf(selected.toList()) }
    PvotBottomSheet(
        visible = visible,
        onDismissRequest = {
            if (chosen.toSet() != selected) onDone(chosen.toSet())
            onDismiss()
        },
        title = title,
    ) {
        LazyColumn(Modifier.heightIn(max = SheetMaxHeight)) {
            items(choices.entries, key = { it.first }) { (value, label) ->
                val on = value in chosen
                PvotListRow(
                    title = label,
                    selected = on,
                    trailing =
                        if (on) {
                            { Icon(painterResource(PvotR.drawable.pvot_ic_check), null) }
                        } else {
                            null
                        },
                    onClick = { chosen = if (on) chosen - value else chosen + value },
                )
            }
        }
    }
}

private val SheetMaxHeight = 480.dp

@Composable
private fun timeLabel(minutes: Int): String {
    val context = LocalContext.current
    if (minutes == WorkingHoursStore.DAY) return stringResource(R.string.working_hours_midnight)
    val time =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            add(Calendar.MINUTE, minutes)
        }
    return DateFormat.getTimeFormat(context).format(time.time)
}
