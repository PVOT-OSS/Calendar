/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.persistence

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Colors
import android.provider.CalendarContract.Events

data class CalendarSettings(
    val id: Long,
    val displayName: String?,
    val color: Int,
    val visible: Boolean,
    val accountName: String,
    val accountType: String,
    val events: Long,
) {
    val isLocal: Boolean
        get() = accountType == CalendarContract.ACCOUNT_TYPE_LOCAL
}

data class CalendarColor(val color: Int, val key: String?)

class CalendarSettingsStore(private val resolver: ContentResolver) {

    fun load(id: Long): CalendarSettings? = calendar(id)?.copy(events = countEvents(id))

    private fun calendar(id: Long): CalendarSettings? =
        resolver
            .query(
                uri(id),
                arrayOf(
                    Calendars.CALENDAR_DISPLAY_NAME,
                    Calendars.CALENDAR_COLOR,
                    Calendars.VISIBLE,
                    Calendars.ACCOUNT_NAME,
                    Calendars.ACCOUNT_TYPE,
                ),
                null,
                null,
                null,
            )
            ?.use {
                if (!it.moveToFirst()) null
                else
                    CalendarSettings(
                        id = id,
                        displayName =
                            it.getString(it.getColumnIndexOrThrow(Calendars.CALENDAR_DISPLAY_NAME)),
                        color = it.getInt(it.getColumnIndexOrThrow(Calendars.CALENDAR_COLOR)),
                        visible = it.getInt(it.getColumnIndexOrThrow(Calendars.VISIBLE)) == 1,
                        accountName =
                            it.getString(it.getColumnIndexOrThrow(Calendars.ACCOUNT_NAME))
                                .orEmpty(),
                        accountType =
                            it.getString(it.getColumnIndexOrThrow(Calendars.ACCOUNT_TYPE))
                                .orEmpty(),
                        events = 0,
                    )
            }

    private fun countEvents(id: Long): Long =
        resolver
            .query(
                Events.CONTENT_URI,
                arrayOf(Events._ID),
                "${Events.CALENDAR_ID}=? AND ${Events.DELETED}=0",
                arrayOf(id.toString()),
                null,
            )
            ?.use { it.count.toLong() } ?: 0

    fun accountColors(accountName: String, accountType: String): List<CalendarColor> =
        resolver
            .query(
                Colors.CONTENT_URI,
                arrayOf(Colors.COLOR, Colors.COLOR_KEY),
                "${Colors.ACCOUNT_NAME}=? AND ${Colors.ACCOUNT_TYPE}=? AND ${Colors.COLOR_TYPE}=?",
                arrayOf(accountName, accountType, Colors.TYPE_CALENDAR.toString()),
                null,
            )
            ?.use {
                buildList {
                    while (it.moveToNext()) add(CalendarColor(it.getInt(0), it.getString(1)))
                }
            }
            .orEmpty()

    fun setVisible(id: Long, visible: Boolean): Boolean =
        update(id, ContentValues().apply { put(Calendars.VISIBLE, if (visible) 1 else 0) })

    fun setColor(id: Long, color: CalendarColor): Boolean =
        update(
            id,
            ContentValues().apply {
                if (color.key != null) put(Calendars.CALENDAR_COLOR_KEY, color.key)
                else put(Calendars.CALENDAR_COLOR, color.color)
            },
        )

    fun rename(id: Long, name: String): Boolean =
        update(id, ContentValues().apply { put(Calendars.CALENDAR_DISPLAY_NAME, name) })

    private fun update(id: Long, values: ContentValues): Boolean =
        resolver.update(uri(id), values, null, null) > 0

    private fun uri(id: Long) = ContentUris.withAppendedId(Calendars.CONTENT_URI, id)
}
