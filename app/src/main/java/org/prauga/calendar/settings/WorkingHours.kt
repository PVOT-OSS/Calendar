/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.settings

import android.content.Context

object WorkingHours {
    const val PREF_ENABLED = "preferences_working_hours"
    const val PREF_START = "preferences_working_hours_start"
    const val PREF_END = "preferences_working_hours_end"
    const val PREF_DAYS = "preferences_working_days"

    val DEFAULT_DAYS = setOf("2", "3", "4", "5", "6")

    data class Hours(val startMinute: Int, val endMinute: Int, val days: Set<Int>)

    fun get(context: Context): Hours? {
        val prefs = GeneralPreferences.getSharedPreferences(context)
        if (!prefs.getBoolean(PREF_ENABLED, false)) return null
        val start = prefs.getString(PREF_START, "540")?.toIntOrNull() ?: 540
        val end = prefs.getString(PREF_END, "1020")?.toIntOrNull() ?: 1020
        val days =
            (prefs.getStringSet(PREF_DAYS, DEFAULT_DAYS) ?: DEFAULT_DAYS)
                .mapNotNull { it.toIntOrNull() }
                .toSet()
        return Hours(start, maxOf(start, end), days)
    }
}
