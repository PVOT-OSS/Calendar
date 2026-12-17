/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.settings

import android.content.Context
import java.util.Calendar
import org.prauga.calendar.AlternateCalendar
import org.prauga.calendar.Utils
import org.prauga.calendar.birthdays.BirthdaySync
import org.prauga.calendar.birthdays.BirthdayWorker
import org.prauga.calendar.holidays.HolidaySync
import org.prauga.calendar.tasks.TasksRepository

data class WorkingHoursSettings(
    val enabled: Boolean,
    val start: Int,
    val end: Int,
    val days: Set<Int>,
)

data class ExtraCalendarsSettings(
    val birthdays: Boolean,
    val holidayCountries: Set<String>,
    val alternateCalendar: String,
    val tasks: Boolean,
    val tasksAvailable: Boolean,
)

class WorkingHoursStore(context: Context) {

    private val prefs = GeneralPreferences.getSharedPreferences(context)

    fun workingHours(): WorkingHoursSettings =
        WorkingHoursSettings(
            enabled = prefs.getBoolean(WorkingHours.PREF_ENABLED, false),
            start = minutes(WorkingHours.PREF_START, DEFAULT_START),
            end = minutes(WorkingHours.PREF_END, DEFAULT_END),
            days =
                (prefs.getStringSet(WorkingHours.PREF_DAYS, WorkingHours.DEFAULT_DAYS)
                        ?: WorkingHours.DEFAULT_DAYS)
                    .mapNotNull { it.toIntOrNull() }
                    .toSet(),
        )

    fun setWorkingHoursEnabled(value: Boolean) =
        prefs.edit().putBoolean(WorkingHours.PREF_ENABLED, value).apply()

    fun setWorkingHoursStart(minutes: Int) =
        prefs.edit().putString(WorkingHours.PREF_START, minutes.toString()).apply()

    fun setWorkingHoursEnd(minutes: Int) =
        prefs.edit().putString(WorkingHours.PREF_END, minutes.toString()).apply()

    fun setWorkingDays(days: Set<Int>) =
        prefs
            .edit()
            .putStringSet(WorkingHours.PREF_DAYS, days.map { it.toString() }.toSet())
            .apply()

    private fun minutes(key: String, default: Int) =
        prefs.getString(key, default.toString())?.toIntOrNull() ?: default

    companion object {
        const val DEFAULT_START = 540
        const val DEFAULT_END = 1020
        const val STEP = 30
        const val DAY = 24 * 60
        val WEEK =
            listOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY,
                Calendar.SATURDAY,
                Calendar.SUNDAY,
            )
    }
}

class ExtraCalendarsStore(private val context: Context) {

    private val prefs = GeneralPreferences.getSharedPreferences(context)

    fun extraCalendars(): ExtraCalendarsSettings {
        val available = TasksRepository.installedProviders(context).isNotEmpty()
        return ExtraCalendarsSettings(
            birthdays = prefs.getBoolean(BirthdayWorker.PREF_ENABLED, false),
            holidayCountries = HolidaySync.selectedCountries(context),
            alternateCalendar = AlternateCalendar.type(context),
            tasks = prefs.getBoolean(TasksRepository.PREF_ENABLED, false),
            tasksAvailable = available,
        )
    }

    fun setBirthdays(value: Boolean) {
        prefs.edit().putBoolean(BirthdayWorker.PREF_ENABLED, value).commit()
        if (value) {
            BirthdayWorker.schedule(context)
        } else {
            BirthdayWorker.cancel(context)
            BirthdaySync.remove(context)
        }
    }

    fun setHolidayCountries(codes: Set<String>): Boolean {
        prefs.edit().putStringSet(HolidaySync.PREF_COUNTRIES, codes).commit()
        return HolidaySync.sync(context)
    }

    fun setAlternateCalendar(type: String) {
        prefs.edit().putString(AlternateCalendar.PREF, type).apply()
        AlternateCalendar.invalidate()
    }

    fun setTasks(value: Boolean) =
        prefs.edit().putBoolean(TasksRepository.PREF_ENABLED, value).apply()

    fun tasksPermissions(): List<String> =
        TasksRepository.installedProviders(context).flatMap {
            listOf(it.readPermission, it.writePermission)
        }

    fun quickResponses(): List<String> = Utils.getQuickResponses(context).sorted()

    fun setQuickResponse(index: Int, text: String) {
        val responses = quickResponses().toMutableList()
        if (index !in responses.indices) return
        responses[index] = text
        Utils.setSharedPreference(context, Utils.KEY_QUICK_RESPONSES, responses.toTypedArray())
    }

    fun holidayCountries(): List<String> =
        HolidaySync.availableCountries(context).sortedBy { HolidaySync.countryName(it) }
}
