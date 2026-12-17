/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.prauga.calendar.ui.ExternalApps

class WebcalActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent?.data
        if (uri == null) {
            finish()
            return
        }
        val forward = Intent(Intent.ACTION_VIEW, uri).setPackage(ExternalApps.ICSX5)
        if (forward.resolveActivity(packageManager) != null) {
            startActivity(forward)
            finish()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.webcal_title)
            .setMessage(getString(R.string.webcal_message, uri.toString()))
            .setPositiveButton(R.string.webcal_get_icsx5) { _, _ ->
                ExternalApps.install(this, ExternalApps.ICSX5)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .setOnDismissListener { finish() }
            .show()
    }
}
