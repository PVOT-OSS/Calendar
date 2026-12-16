/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ics

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.prauga.calendar.persistence.CalendarTarget
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class IcsImporterTest {

    @Test
    fun changedOccurrenceThatIsNotSavedCountsAsFailed() {
        Robolectric.setupContentProvider(
            RejectingProvider::class.java,
            CalendarContract.AUTHORITY,
        )
        val calendar =
            IcsCalendar.parse(
                """
                BEGIN:VCALENDAR
                BEGIN:VEVENT
                UID:series
                RECURRENCE-ID:20260701T100000Z
                DTSTART:20260701T120000Z
                DTEND:20260701T130000Z
                END:VEVENT
                END:VCALENDAR
                """
                    .trimIndent(),
                "UTC",
            )
        val result =
            IcsImporter(RuntimeEnvironment.getApplication().contentResolver)
                .import(calendar.events, calendar.method, TARGET)
        assertEquals(ImportResult(added = 0, updated = 0, deleted = 0, failed = 1), result)
    }

    class RejectingProvider : ContentProvider() {
        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<String>?,
            sortOrder: String?,
        ): Cursor =
            MatrixCursor(projection.orEmpty()).apply {
                if (selection?.contains(Events.ORIGINAL_INSTANCE_TIME) != true)
                    addRow(projection.orEmpty().map { 1L })
            }

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<String>?,
        ) = 0

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

        override fun getType(uri: Uri): String? = null
    }

    private companion object {
        val TARGET = CalendarTarget(1L, "Test", "test", "com.example", 0)
    }
}
