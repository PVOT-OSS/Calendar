/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.calendar.persistence.Calendar

class SettingsStateTest {

    @Test
    fun offlineAccountsComeFirstAndPrimaryCalendarsLeadTheirAccount() {
        val state =
            SettingsState.from(
                listOf(
                    calendar(1, "me@example.com", "Work"),
                    calendar(2, "me@example.com", "birthdays"),
                    calendar(3, "me@example.com", "me@example.com", primary = true),
                    calendar(4, "Offline", "Home", local = true),
                )
            )
        assertEquals(listOf("Offline", "me@example.com"), state.accounts.map { it.name })
        assertEquals(listOf(3L, 2L, 1L), state.accounts[1].calendars.map { it.id })
    }

    private fun calendar(
        id: Long,
        account: String,
        name: String,
        primary: Boolean = false,
        local: Boolean = false,
    ) =
        Calendar(
            id = id,
            accountName = account,
            accountType = if (local) "LOCAL" else "com.example",
            name = name,
            displayName = name,
            color = 0,
            visible = true,
            syncEvents = true,
            isPrimary = primary,
            isLocal = local,
        )
}
