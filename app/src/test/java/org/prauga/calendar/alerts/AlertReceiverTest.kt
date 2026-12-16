/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.alerts

import android.Manifest
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.telephony.TelephonyManager
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AlertReceiverTest {

    private val region = System.getProperty("user.region")

    @Before
    fun setUp() {
        System.setProperty("user.region", "US")
    }

    @After
    fun tearDown() {
        if (region == null) System.clearProperty("user.region")
        else System.setProperty("user.region", region)
    }

    @Test
    fun callAndEmailActionsOpenActivitiesDirectly() {
        Robolectric.setupContentProvider(
            FakeCalendarProvider::class.java,
            CalendarContract.AUTHORITY,
        )
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app)
            .grantPermissions(
                Manifest.permission.READ_CALENDAR,
                Manifest.permission.WRITE_CALENDAR,
            )
        shadowOf(app.getSystemService(TelephonyManager::class.java))
            .setPhoneType(TelephonyManager.PHONE_TYPE_GSM)
        val notification =
            AlertReceiver.makeExpandingNotification(
                    app,
                    "Title",
                    "",
                    null,
                    1000L,
                    2000L,
                    5L,
                    1L,
                    1,
                    0,
                )
                .mNotification
        val actions = notification.actions.map { shadowOf(it.actionIntent) }
        assertTrue(actions.none { it.isBroadcast })
        val activities = actions.filter { it.isActivity }.map { it.savedIntent }
        assertTrue(activities.any { it.action == Intent.ACTION_DIAL })
        assertTrue(
            activities.any {
                it.component?.className == QuickResponseActivity::class.java.name &&
                    it.getLongExtra(QuickResponseActivity.EXTRA_EVENT_ID, -1) == 5L
            }
        )
    }

    class FakeCalendarProvider : ContentProvider() {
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
        ): Int = 0

        override fun getType(uri: Uri): String? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    }

    private companion object {
        val VALUES =
            mapOf(
                Events.EVENT_LOCATION to "650-253-0000",
                Events.TITLE to "Title",
                Calendars.OWNER_ACCOUNT to "me@example.com",
                Calendars.ACCOUNT_NAME to "me@example.com",
                Attendees.ATTENDEE_EMAIL to "guest@example.com",
                Attendees.ATTENDEE_STATUS to Attendees.ATTENDEE_STATUS_ACCEPTED,
            )
    }
}
