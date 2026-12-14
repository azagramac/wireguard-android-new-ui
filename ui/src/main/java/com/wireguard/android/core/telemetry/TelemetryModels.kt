/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.telemetry

import androidx.compose.runtime.Immutable

/** Vista inmutable de un túnel para la UI; se reemite solo cuando cambia nombre, estado o configuración. */
@Immutable
data class TunnelUi(
    val name: String,
    val isUp: Boolean,
    val address: String?,      // p. ej. 10.0.0.2/32
    val peerCount: Int,
    val endpoint: String?,     // host:puerto del primer peer
    val endpointHost: String?,
)

/** Historial circular de muestras (Mbps). Copia inmutable por tick: barata (60 floats). */
@Immutable
class Series(val values: FloatArray) {
    val last: Float get() = values.lastOrNull() ?: 0f
    fun push(v: Float, capacity: Int = CAPACITY): Series {
        val n = minOf(values.size + 1, capacity)
        val out = FloatArray(n)
        val keep = n - 1
        System.arraycopy(values, values.size - keep, out, 0, keep)
        out[n - 1] = v
        return Series(out)
    }
    companion object {
        const val CAPACITY = 60
        val EMPTY = Series(FloatArray(0))
    }
}

/** Telemetría en vivo del túnel principal (el último usado si está activo; si no, el primero activo). */
@Immutable
data class LiveStats(
    val tunnelName: String? = null,
    val rxMbps: Series = Series.EMPTY,
    val txMbps: Series = Series.EMPTY,
    val rxTotalBytes: Long = 0,
    val txTotalBytes: Long = 0,
    val lastHandshakeEpochMillis: Long = 0,
    /** Momento en que esta sesión de UI vio el túnel subir (aproximación, el backend no expone uptime). */
    val upSinceElapsedMillis: Long = 0,
) {
    val active: Boolean get() = tunnelName != null
}
