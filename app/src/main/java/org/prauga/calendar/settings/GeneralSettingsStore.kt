/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.settings

import android.app.backup.BackupManager
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.provider.CalendarContract.CalendarCache
import java.util.TimeZone
import org.prauga.calendar.Utils
import org.prauga.calendar.settings.GeneralPreferences.Companion.EVENT_DURATION_DEFAULT
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_DEFAULT_EVENT_DURATION
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_DEFAULT_REMINDER
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_DEFAULT_SNOOZE_DELAY
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_HIDE_DECLINED
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_OTHER_REMINDERS_RESPONDED
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_PURE_BLACK_NIGHT_MODE
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_REAL_EVENT_COLORS
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_THEME_PREF
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_USE_CUSTOM_SNOOZE_DELAY
import org.prauga.calendar.settings.GeneralPreferences.Companion.KEY_WEEK_START_DAY
import org.prauga.calendar.settings.GeneralPreferences.Companion.WEEK_START_DEFAULT

data class GeneralSettings(
    val theme: String,
    val pureBlack: Boolean,
    val realEventColors: Boolean,
    val hideDeclined: Boolean,
    val weekStart: String,
    val eventDuration: String,
    val homeTimeZoneEnabled: Boolean,
    val homeTimeZone: String,
    val askSnoozeDelay: Boolean,
    val snoozeDelay: String,
    val defaultReminder: String,
    val skipReminders: String,
)

class GeneralSettingsStore(private val context: Context) {

    private val prefs = GeneralPreferences.getSharedPreferences(context)

    fun load(): GeneralSettings =
        GeneralSettings(
            theme = string(KEY_THEME_PREF, THEME_DEFAULT),
            pureBlack = prefs.getBoolean(KEY_PURE_BLACK_NIGHT_MODE, false),
            realEventColors = prefs.getBoolean(KEY_REAL_EVENT_COLORS, false),
            hideDeclined = prefs.getBoolean(KEY_HIDE_DECLINED, false),
            weekStart = string(KEY_WEEK_START_DAY, WEEK_START_DEFAULT),
            eventDuration = string(KEY_DEFAULT_EVENT_DURATION, EVENT_DURATION_DEFAULT),
            homeTimeZoneEnabled = prefs.getBoolean(KEY_HOME_TZ_ENABLED, false),
            homeTimeZone = string(KEY_HOME_TZ, TimeZone.getDefault().id),
            askSnoozeDelay = prefs.getBoolean(KEY_USE_CUSTOM_SNOOZE_DELAY, false),
            snoozeDelay = string(KEY_DEFAULT_SNOOZE_DELAY, SNOOZE_DEFAULT),
            defaultReminder = string(KEY_DEFAULT_REMINDER, REMINDER_DEFAULT),
            skipReminders = string(KEY_OTHER_REMINDERS_RESPONDED, SKIP_DEFAULT),
        )

    fun setTheme(value: String) {
        put(KEY_THEME_PREF, value)
        Utils.sendUpdateWidgetIntent(context)
    }

    fun setDisplayFlag(key: String, value: Boolean) {
        put(key, value)
        Utils.sendUpdateWidgetIntent(context)
    }

    fun setHideDeclined(value: Boolean) {
        put(KEY_HIDE_DECLINED, value)
        context.sendBroadcast(
            Intent(Utils.getWidgetScheduledUpdateAction(context))
                .setDataAndType(CalendarContract.CONTENT_URI, Utils.APPWIDGET_DATA_TYPE)
        )
    }

    fun setHomeTimeZoneEnabled(value: Boolean) {
        Utils.setTimeZone(
            context,
            if (value) load().homeTimeZone else CalendarCache.TIMEZONE_TYPE_AUTO,
        )
        BackupManager.dataChanged(context.packageName)
    }

    fun setHomeTimeZone(id: String) {
        Utils.setTimeZone(context, id)
        BackupManager.dataChanged(context.packageName)
    }

    fun setAskSnoozeDelay(value: Boolean) = put(KEY_USE_CUSTOM_SNOOZE_DELAY, value)

    fun setString(key: String, value: String) = put(key, value)

    private fun string(key: String, default: String) = prefs.getString(key, default) ?: default

    private fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
        BackupManager.dataChanged(context.packageName)
    }

    private fun put(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
        BackupManager.dataChanged(context.packageName)
    }

    companion object {
        const val KEY_HOME_TZ_ENABLED = "preferences_home_tz_enabled"
        const val KEY_HOME_TZ = "preferences_home_tz"
        const val THEME_DEFAULT = "light"
        const val THEME_LIGHT = "light"
        const val SNOOZE_DEFAULT = "5"
        const val REMINDER_DEFAULT = "10"
        const val SKIP_DEFAULT = "declined"
    }
}
