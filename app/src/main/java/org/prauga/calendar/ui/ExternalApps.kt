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

    const val DAVX5 = "at.bitfire.davdroid"
    const val ETESYNC = "com.etesync.syncadapter"
    const val ICSX5 = "at.bitfire.icsdroid"

    fun join(context: Context, url: String) = link(context, url)

    fun map(context: Context, location: String) = link(context, "geo:0,0?q=" + Uri.encode(location))

    fun link(context: Context, url: String) {
        if (!start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))) noApp(context)
    }

    fun addCalDavAccount(context: Context) {
        val login = Intent().setClassName(DAVX5, "$DAVX5.ui.setup.LoginActivity")
        if (!start(context, login)) openOrInstall(context, DAVX5)
    }

    fun openOrInstall(context: Context, packageName: String) {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null || !start(context, launch)) install(context, packageName)
    }

    fun install(context: Context, packageName: String) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        if (!start(context, market)) link(context, "https://f-droid.org/packages/$packageName/")
    }

    fun noApp(context: Context) =
        Toast.makeText(context, R.string.ui_no_app, Toast.LENGTH_SHORT).show()

    private fun start(context: Context, intent: Intent): Boolean =
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
}
