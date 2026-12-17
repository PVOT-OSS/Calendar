/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui.details

import android.content.Intent
import android.os.Bundle
import android.provider.CalendarContract
import android.provider.CalendarContract.Attendees
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import com.prauga.pvot.designsystem.theme.PvotAppTheme
import kotlinx.coroutines.launch
import org.prauga.calendar.DeleteEventHelper
import org.prauga.calendar.R
import org.prauga.calendar.ui.ExternalApps
import org.prauga.calendar.ui.edit.EditorActivity

class DetailsActivity : PvotBaseActivity() {

    private val viewModel: DetailsViewModel by viewModels()
    private var eventId = -1L
    private var begin = 0L
    private var end = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        begin = intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0L)
        end = intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0L)
        val segments = intent.data?.pathSegments.orEmpty()
        eventId = segments.getOrNull(1)?.toLongOrNull() ?: -1L
        if (segments.size > 4 && segments[2] == "EventTime") {
            begin = segments[3].toLongOrNull() ?: begin
            end = segments[4].toLongOrNull() ?: end
        }
        viewModel.respondOnLoad(
            intent.getIntExtra(Attendees.ATTENDEE_STATUS, Attendees.ATTENDEE_STATUS_NONE)
        )
        if (eventId < 0) {
            finish()
            return
        }
        viewModel.start(eventId, begin, end)
        lifecycleScope.launch {
            viewModel.replyFailed.flowWithLifecycle(lifecycle).collect {
                Toast.makeText(
                        this@DetailsActivity,
                        R.string.ui_reply_failed,
                        Toast.LENGTH_SHORT,
                    )
                    .show()
            }
        }
        setPvotContent {
            PvotAppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                DetailsScreen(
                    state = state,
                    onBack = ::finish,
                    onEdit = ::edit,
                    onDuplicate = {
                        viewModel.duplicate { ok ->
                            Toast.makeText(
                                    this,
                                    if (ok) R.string.ui_duplicated else R.string.ui_save_failed,
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                    },
                    onDelete = {
                        val s = viewModel.state.value
                        DeleteEventHelper(this, this, true).delete(s.begin, s.end, eventId, -1)
                    },
                    onJoin = { ExternalApps.join(this, it) },
                    onMap = { ExternalApps.map(this, it) },
                    onRespond = { status, onlyThis -> viewModel.respond(status, onlyThis) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
    }

    private fun edit() {
        val state = viewModel.state.value
        startActivity(
            Intent(this, EditorActivity::class.java)
                .putExtra(EditorActivity.EXTRA_EVENT_ID, eventId)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, state.begin)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, state.end)
        )
    }
}
