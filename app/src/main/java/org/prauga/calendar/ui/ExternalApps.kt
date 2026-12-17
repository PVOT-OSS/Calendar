/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.prauga.calendar.R

object ExternalApps {

    fun join(context: Context, url: String) = view(context, Uri.parse(url))

    fun map(context: Context, location: String) =
        view(context, Uri.parse("geo:0,0?q=" + Uri.encode(location)))

    private fun view(context: Context, uri: Uri) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            noApp(context)
        }
    }

    fun noApp(context: Context) =
        Toast.makeText(context, R.string.ui_no_app, Toast.LENGTH_SHORT).show()
}
