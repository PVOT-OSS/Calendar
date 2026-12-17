/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui

import android.app.Activity
import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.prauga.calendar.R
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class ExternalAppsTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private val activity = Robolectric.buildActivity(Activity::class.java).get()

    @Before
    fun setUp() {
        shadowOf(app).checkActivities(true)
    }

    @Test
    fun saysSoWhenNoAppOpensTheMap() {
        ExternalApps.map(activity, "Connaught Place")
        assertEquals(app.getString(R.string.ui_no_app), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun saysSoWhenNoAppJoinsTheMeeting() {
        ExternalApps.join(activity, "https://meet.example.com/abc")
        assertEquals(app.getString(R.string.ui_no_app), ShadowToast.getTextOfLatestToast())
    }
}
