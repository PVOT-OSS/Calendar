/*
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.prauga.calendar.common

import android.util.Log
import java.io.IOException

@Suppress("TooGenericExceptionCaught")
fun <T> tryOrLog(tag: String, action: String, fallback: T, block: () -> T): T =
    try {
        block()
    } catch (e: RuntimeException) {
        Log.w(tag, "Failed to $action", e)
        fallback
    } catch (e: IOException) {
        Log.w(tag, "Failed to $action", e)
        fallback
    }
