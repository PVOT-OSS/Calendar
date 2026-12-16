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
import android.provider.CalendarContract.Events
import android.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.prauga.calendar.ui.details.DetailsActivity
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
    fun respondLinkOpensTheEventWithoutAnswering() {
        grantCalendar()
        val activity = open("abc me@example.com")
        shadowOf(app.mainLooper).idle()
        val started = shadowOf(activity).nextStartedActivity
        assertEquals(DetailsActivity::class.java.name, started.component?.className)
        assertEquals("7", started.data?.lastPathSegment)
        assertEquals(0, provider.updates)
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
        var updates = 0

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
        ): Int = ++updates

        override fun getType(uri: Uri): String? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    }

    private companion object {
        val VALUES = mapOf(Events._ID to 7L, Events.DTSTART to 1000L, Events.DTEND to 2000L)
    }
}
