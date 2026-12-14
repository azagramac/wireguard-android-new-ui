/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.telemetry

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * WireGuard no mide latencia. Se aproxima con un ICMP echo al host del endpoint usando el `ping`
 * del sistema. Si el host bloquea ICMP, devuelve null y la UI oculta el dato.
 */
object LatencyProber {
    private val TIME = Regex("""time[=<]([\d.]+)\s*ms""")
    private val HAS_PING6 by lazy { java.io.File("/system/bin/ping6").canExecute() }

    /** `[2001:db8::1]` → `2001:db8::1` (ping no acepta corchetes). */
    fun cleanHost(host: String) = host.removePrefix("[").removeSuffix("]")

    /** El timeout es real: `waitFor(timeout)` + destroyForcibly (la salida de `ping -c 1` cabe en el pipe). */
    suspend fun probe(host: String, timeoutMs: Long = 3000): Int? = withContext(Dispatchers.IO) {
        var process: Process? = null
        try {
            val clean = cleanHost(host)
            val isV6 = clean.contains(':')
            val cmd = buildList {
                if (isV6 && HAS_PING6) add("ping6")
                else {
                    add("ping")
                    if (isV6) add("-6")
                }
                addAll(listOf("-c", "1", "-W", "2", "-n", clean))
            }
            process = ProcessBuilder(cmd).redirectErrorStream(true).start()
            if (!process.waitFor(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)) return@withContext null
            val out = process.inputStream.bufferedReader().readText()
            TIME.find(out)?.groupValues?.get(1)?.toFloatOrNull()?.let { Math.round(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        } finally {
            process?.destroyForcibly()
        }
    }
}
