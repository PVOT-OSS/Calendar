/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Events
import android.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class GoogleCalendarUriIntentFilterTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private lateinit var provider: FakeCalendarProvider

    @Before
    fun setUp() {
        provider =
            Robolectric.setupContentProvider(
                FakeCalendarProvider::class.java,
                CalendarContract.AUTHORITY,
            )
    }

    private fun open(eid: String): GoogleCalendarUriIntentFilter {
        val encoded = Base64.encodeToString(eid.toByteArray(), Base64.NO_WRAP)
        val uri =
            Uri.parse("https://www.google.com/calendar/event")
                .buildUpon()
                .appendQueryParameter("action", "RESPOND")
                .appendQueryParameter("rst", "1")
                .appendQueryParameter("eid", encoded)
                .build()
        return Robolectric.buildActivity(
                GoogleCalendarUriIntentFilter::class.java,
                Intent(Intent.ACTION_VIEW, uri),
            )
            .create()
            .get()
    }

    private fun grantCalendar() =
        shadowOf(app)
            .grantPermissions(
                Manifest.permission.READ_CALENDAR,
                Manifest.permission.WRITE_CALENDAR,
            )

    @Test
    fun respondLinkAnswersTheInvitation() {
        grantCalendar()
        open("abc me@example.com")
        assertTrue(provider.updated.await(5, TimeUnit.SECONDS))
        assertEquals(
            Attendees.ATTENDEE_STATUS_ACCEPTED,
            provider.update?.getAsInteger(Attendees.ATTENDEE_STATUS),
        )
        assertEquals(listOf("me@example.com", "7"), provider.updateArgs)
    }

    @Test
    fun wildcardsInTheLinkAreEscaped() {
        grantCalendar()
        open("% %_%")
        assertEquals(listOf("%\\%", "\\%\\_\\%"), provider.queries.single().second)
    }

    @Test
    fun linkTextNeverReachesTheSelection() {
        grantCalendar()
        open("x\"OR\"1\"=\"1 me@example.com")
        val (selection, args) = provider.queries.single()
        assertFalse(selection.orEmpty().contains("OR"))
        assertEquals(listOf("%x\"OR\"1\"=\"1", "me@example.com"), args)
    }

    @Test
    fun finishesWithoutCalendarPermission() {
        assertTrue(open("abc me@example.com").isFinishing)
        assertTrue(provider.queries.isEmpty())
    }

    class FakeCalendarProvider : ContentProvider() {
        val queries = mutableListOf<Pair<String?, List<String>>>()
        val updated = CountDownLatch(1)
        @Volatile var update: ContentValues? = null
        @Volatile var updateArgs = emptyList<String>()

        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<String>?,
            sortOrder: String?,
        ): Cursor {
            queries += selection to selectionArgs.orEmpty().toList()
            return MatrixCursor(projection.orEmpty()).apply {
                addRow(projection.orEmpty().map { VALUES[it] })
            }
        }

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<String>?,
        ): Int {
            update = values
            updateArgs = selectionArgs.orEmpty().toList()
            updated.countDown()
            return 1
        }

        override fun getType(uri: Uri): String? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    }

    private companion object {
        val VALUES = mapOf(Events._ID to 7L, Events.DTSTART to 1000L, Events.DTEND to 2000L)
    }
}
