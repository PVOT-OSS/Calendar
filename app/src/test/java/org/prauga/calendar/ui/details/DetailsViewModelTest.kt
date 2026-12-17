/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.details

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Events
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class DetailsViewModelTest {

    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun reportsAReplyThatIsNotSaved() {
        Robolectric.setupContentProvider(
            ReadOnlyProvider::class.java,
            CalendarContract.AUTHORITY,
        )
        val viewModel = DetailsViewModel(app)
        val reported = CountDownLatch(1)
        val scope = CoroutineScope(Dispatchers.Unconfined)
        scope.launch { viewModel.replyFailed.collect { reported.countDown() } }
        viewModel.respondOnLoad(Attendees.ATTENDEE_STATUS_ACCEPTED)
        viewModel.start(7, 1000, 2000)
        assertTrue(awaitOnMain(reported))
        scope.cancel()
    }

    private fun awaitOnMain(latch: CountDownLatch): Boolean {
        repeat(500) {
            shadowOf(app.mainLooper).idle()
            if (latch.await(10, TimeUnit.MILLISECONDS)) return true
        }
        return false
    }

    class ReadOnlyProvider : ContentProvider() {
        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<String>?,
            sortOrder: String?,
        ): Cursor =
            MatrixCursor(projection.orEmpty()).apply {
                addRow(projection.orEmpty().map { VALUES[it] })
            }

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<String>?,
        ): Int = throw SecurityException("Read only")

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

        override fun getType(uri: Uri): String? = null
    }

    private companion object {
        val VALUES =
            mapOf(
                Events.OWNER_ACCOUNT to "me@example.com",
                Events.ORGANIZER to "boss@example.com",
                Events.DTSTART to 1000L,
                Events.DTEND to 2000L,
                Attendees.ATTENDEE_EMAIL to "me@example.com",
                Attendees.ATTENDEE_STATUS to Attendees.ATTENDEE_STATUS_INVITED,
                Attendees.ATTENDEE_RELATIONSHIP to Attendees.RELATIONSHIP_ATTENDEE,
            )
    }
}
