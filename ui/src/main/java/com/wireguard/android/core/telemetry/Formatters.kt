/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.telemetry

import java.util.Locale

object Fmt {
    fun mbps(v: Float): String = String.format(Locale.getDefault(), if (v < 10f) "%.2f" else "%.1f", v)

    fun bytes(b: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = b.toDouble()
        var i = 0
        while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
        return if (i == 0) "$b B" else String.format(Locale.getDefault(), "%.1f %s", v, units[i])
    }

    fun clock(millis: Long): String {
        val s = (millis / 1000).coerceAtLeast(0)
        return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
    }

    /** Segundos/minutos desde el último handshake; null si nunca hubo. */
    fun sinceSeconds(epochMillis: Long, now: Long = System.currentTimeMillis()): Long? =
        if (epochMillis <= 0) null else ((now - epochMillis) / 1000).coerceAtLeast(0)
}
