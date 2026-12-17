/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotBottomSheet
import com.prauga.pvot.designsystem.components.PvotChoiceSheet
import com.prauga.pvot.designsystem.components.PvotSearchField
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import org.prauga.calendar.R
import org.prauga.calendar.event.EventViewUtils
import org.prauga.calendar.settings.GeneralPreferences
import org.prauga.calendar.settings.GeneralSettings
import org.prauga.calendar.settings.GeneralSettingsStore

enum class GeneralChoice(val key: String, val title: Int) {
    Theme(GeneralPreferences.KEY_THEME_PREF, R.string.preferences_theme),
    WeekStart(GeneralPreferences.KEY_WEEK_START_DAY, R.string.preferences_week_start_day_title),
    Duration(
        GeneralPreferences.KEY_DEFAULT_EVENT_DURATION,
        R.string.preferences_default_event_duration_title,
    ),
    Snooze(
        GeneralPreferences.KEY_DEFAULT_SNOOZE_DELAY,
        R.string.preferences_default_snooze_delay_title,
    ),
    Reminder(GeneralPreferences.KEY_DEFAULT_REMINDER, R.string.preferences_default_reminder_title),
    Skip(
        GeneralPreferences.KEY_OTHER_REMINDERS_RESPONDED,
        R.string.preferences_reminders_responded_label,
    ),
}

class GeneralSettingsActions(
    val onBack: () -> Unit,
    val onChoice: (GeneralChoice, String) -> Unit,
    val onPureBlack: (Boolean) -> Unit,
    val onRealEventColors: (Boolean) -> Unit,
    val onHideDeclined: (Boolean) -> Unit,
    val onHomeTimeZoneEnabled: (Boolean) -> Unit,
    val onHomeTimeZone: (String) -> Unit,
    val onLoadTimeZones: () -> Unit,
    val onAskSnoozeDelay: (Boolean) -> Unit,
    val onWorkingHours: () -> Unit,
    val onExtraCalendars: () -> Unit,
    val onClearSearchHistory: () -> Unit,
    val onNotifications: () -> Unit,
    val onQuickResponses: () -> Unit,
)

@Composable
fun GeneralSettingsScreen(
    state: GeneralSettingsState,
    actions: GeneralSettingsActions,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    var choice by rememberSaveable { mutableStateOf<GeneralChoice?>(null) }
    var zones by rememberSaveable { mutableStateOf(false) }
    PvotSubScreen(stringResource(R.string.preferences_list_general), actions.onBack, modifier) {
        item { ViewGroup(settings, actions) { choice = it } }
        item { MoreGroup(settings, actions) { zones = true } }
        item { RemindersGroup(settings, actions) { choice = it } }
        item {
            PvotListGroup(title = stringResource(R.string.preferences_experimental_category)) {
                item { ChoiceRow(GeneralChoice.Skip, settings) { choice = it } }
            }
        }
    }
    val open = choice
    val options = open?.let { options(it) }
    PvotChoiceSheet(
        visible = open != null,
        title = open?.let { stringResource(it.title) }.orEmpty(),
        entries = options?.map { it.second }.orEmpty(),
        selected =
            options?.indexOfFirst { it.first == open?.let { c -> value(c, settings) } } ?: -1,
        onDismiss = { choice = null },
        onSelect = { index ->
            choice = null
            if (open != null && options != null) actions.onChoice(open, options[index].first)
        },
    )
    TimeZoneSheet(
        visible = zones,
        state = state,
        onLoad = actions.onLoadTimeZones,
        onDismiss = { zones = false },
        onSelect = {
            zones = false
            actions.onHomeTimeZone(it)
        },
    )
}

@Composable
private fun ViewGroup(
    settings: GeneralSettings,
    actions: GeneralSettingsActions,
    onChoice: (GeneralChoice) -> Unit,
) {
    PvotListGroup(title = stringResource(R.string.preferences_general_title)) {
        item { ChoiceRow(GeneralChoice.Theme, settings, onChoice) }
        if (settings.theme != GeneralSettingsStore.THEME_LIGHT) {
            item {
                Switch(
                    R.string.preferences_pure_black_night_mode,
                    settings.pureBlack,
                    actions.onPureBlack,
                )
            }
        }
        item {
            Switch(
                R.string.preferences_real_event_colors,
                settings.realEventColors,
                actions.onRealEventColors,
            )
        }
        item {
            Switch(
                R.string.preferences_hide_declined_title,
                settings.hideDeclined,
                actions.onHideDeclined,
            )
        }
        item { ChoiceRow(GeneralChoice.WeekStart, settings, onChoice) }
        item { ChoiceRow(GeneralChoice.Duration, settings, onChoice) }
    }
}

@Composable
private fun MoreGroup(
    settings: GeneralSettings,
    actions: GeneralSettingsActions,
    onTimeZone: () -> Unit,
) {
    val zoneName = remember(settings.homeTimeZone) { zoneLabel(settings.homeTimeZone) }
    PvotListGroup {
        item {
            PvotSwitchRow(
                title = stringResource(R.string.preferences_use_home_tz_title),
                summary = stringResource(R.string.preferences_use_home_tz_descrip),
                checked = settings.homeTimeZoneEnabled,
                onCheckedChange = actions.onHomeTimeZoneEnabled,
            )
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.preferences_home_tz_title),
                summary = zoneName,
                onClick = onTimeZone,
                enabled = settings.homeTimeZoneEnabled,
                showChevron = false,
            )
        }
        item {
            Link(
                R.string.working_hours_title,
                R.string.working_hours_enable_summary,
                actions.onWorkingHours,
            )
        }
        item {
            Link(
                R.string.extra_calendars_title,
                R.string.extra_calendars_summary,
                actions.onExtraCalendars,
            )
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.preferences_clear_search_history_title),
                summary = stringResource(R.string.preferences_clear_search_history_summary),
                onClick = actions.onClearSearchHistory,
                showChevron = false,
            )
        }
    }
}

@Composable
private fun RemindersGroup(
    settings: GeneralSettings,
    actions: GeneralSettingsActions,
    onChoice: (GeneralChoice) -> Unit,
) {
    PvotListGroup(title = stringResource(R.string.preferences_reminder_title)) {
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.preferences_alerts_title),
                onClick = actions.onNotifications,
            )
        }
        item {
            PvotSwitchRow(
                title = stringResource(R.string.preferences_alerts_custom_snooze_delay_title),
                summary =
                    stringResource(
                        if (settings.askSnoozeDelay)
                            R.string.preferences_alerts_custom_snooze_delay_summary_on
                        else R.string.preferences_alerts_custom_snooze_delay_summary_off
                    ),
                checked = settings.askSnoozeDelay,
                onCheckedChange = actions.onAskSnoozeDelay,
                enabled = (settings.snoozeDelay.toIntOrNull() ?: 0) >= 0,
            )
        }
        item { ChoiceRow(GeneralChoice.Snooze, settings, onChoice) }
        item { ChoiceRow(GeneralChoice.Reminder, settings, onChoice) }
        item {
            Link(
                R.string.quick_response_settings,
                R.string.quick_response_settings_summary,
                actions.onQuickResponses,
            )
        }
    }
}

@Composable
private fun ChoiceRow(
    choice: GeneralChoice,
    settings: GeneralSettings,
    onChoice: (GeneralChoice) -> Unit,
) {
    val current = value(choice, settings)
    PvotPreferenceRow(
        title = stringResource(choice.title),
        onClick = { onChoice(choice) },
        value = options(choice).firstOrNull { it.first == current }?.second,
        showChevron = false,
    )
}

@Composable
private fun Switch(title: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    PvotSwitchRow(title = stringResource(title), checked = checked, onCheckedChange = onChange)
}

@Composable
private fun Link(title: Int, summary: Int, onClick: () -> Unit) {
    PvotPreferenceRow(
        title = stringResource(title),
        summary = stringResource(summary),
        onClick = onClick,
    )
}

@Composable
private fun TimeZoneSheet(
    visible: Boolean,
    state: GeneralSettingsState,
    onLoad: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var query by rememberSaveable(visible) { mutableStateOf("") }
    LaunchedEffect(visible) { if (visible) onLoad() }
    PvotBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.preferences_home_tz_title),
    ) {
        PvotSearchField(
            query = query,
            onQueryChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = stringResource(R.string.hint_time_zone_search),
        )
        val shown =
            remember(query, state.timeZones) {
                state.timeZones.filter {
                    query.isBlank() ||
                        it.name.contains(query, ignoreCase = true) ||
                        it.id.contains(query, ignoreCase = true)
                }
            }
        LazyColumn(Modifier.heightIn(max = 480.dp).padding(top = 8.dp)) {
            items(shown, key = { it.id }) { zone ->
                PvotListRow(
                    title = zone.name,
                    supportingText = zone.offset,
                    selected = zone.id == state.settings.homeTimeZone,
                    onClick = { onSelect(zone.id) },
                )
            }
        }
    }
}

private fun value(choice: GeneralChoice, settings: GeneralSettings): String =
    when (choice) {
        GeneralChoice.Theme -> settings.theme
        GeneralChoice.WeekStart -> settings.weekStart
        GeneralChoice.Duration -> settings.eventDuration
        GeneralChoice.Snooze -> settings.snoozeDelay
        GeneralChoice.Reminder -> settings.defaultReminder
        GeneralChoice.Skip -> settings.skipReminders
    }

@Composable
private fun options(choice: GeneralChoice): List<Pair<String, String>> {
    val context = LocalContext.current
    val snooze = stringArrayResource(R.array.preferences_default_snooze_delay_values)
    val reminder = stringArrayResource(R.array.preferences_default_reminder_values)
    fun reminders(values: Array<String>) = values.map {
        it to EventViewUtils.constructReminderLabel(context, it.toInt(), false)
    }
    return when (choice) {
        GeneralChoice.Theme ->
            stringArrayResource(R.array.pref_theme_values)
                .zip(stringArrayResource(R.array.pref_theme_entries))
        GeneralChoice.WeekStart -> {
            val days = DateFormatSymbols.getInstance(LocalConfiguration.current.locales[0]).weekdays
            stringArrayResource(R.array.preferences_week_start_day_values).map {
                it to
                    if (it == GeneralPreferences.WEEK_START_DEFAULT)
                        stringResource(R.string.week_start_locale_default)
                    else days[it.toIntOrNull() ?: Calendar.SUNDAY]
            }
        }
        GeneralChoice.Duration ->
            stringArrayResource(R.array.preferences_default_duration_values)
                .zip(stringArrayResource(R.array.preferences_default_duration_labels))
        GeneralChoice.Snooze -> reminders(snooze)
        GeneralChoice.Reminder -> reminders(reminder)
        GeneralChoice.Skip ->
            stringArrayResource(R.array.preferences_skip_reminders_values)
                .zip(stringArrayResource(R.array.preferences_skip_reminders_labels))
    }
}

private fun zoneLabel(id: String): String =
    TimeZone.getTimeZone(id).getDisplayName(Locale.getDefault())
