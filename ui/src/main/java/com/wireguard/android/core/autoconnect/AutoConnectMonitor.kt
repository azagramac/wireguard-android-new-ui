/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.autoconnect

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.wireguard.android.Application
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.android.core.theme.UiPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Automatización opcional (no existe en upstream): reacciona a cambios de red física y sube/baja el
 * último túnel usado. Solo actúa en transiciones (no pelea con los toggles manuales) y nunca pide el
 * permiso de VPN: si GoBackend no está preparado, no hace nada. Vive mientras viva el proceso, que con
 * un túnel activo es siempre (VpnService corre en el mismo proceso).
 */
object AutoConnectMonitor {
    private const val TAG = "WireGuard/AutoConnect"
    private val nets = HashMap<Network, NetworkCapabilities>()
    private var lastKey: String? = null
    private var pending: Job? = null
    private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val cb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            object : ConnectivityManager.NetworkCallback(ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO) { override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) = changed(context, n, c) ; override fun onLost(n: Network) = lost(context, n) }
        else
            object : ConnectivityManager.NetworkCallback() { override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) = changed(context, n, c) ; override fun onLost(n: Network) = lost(context, n) }
        cm.registerNetworkCallback(request, cb)
    }

    @Synchronized private fun changed(ctx: Context, n: Network, c: NetworkCapabilities) { nets[n] = c; schedule(ctx) }
    @Synchronized private fun lost(ctx: Context, n: Network) { nets.remove(n); schedule(ctx) }

    private fun schedule(ctx: Context) {
        pending?.cancel()
        pending = Application.getCoroutineScope().launch {
            delay(3_000) // debounce de traspasos Wi-Fi ↔ móvil
            evaluate(ctx)
        }
    }

    @Suppress("DEPRECATION")
    private fun currentSsid(ctx: Context, caps: NetworkCapabilities): String? {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) caps.transportInfo as? WifiInfo
        else ctx.applicationContext.getSystemService(WifiManager::class.java)?.connectionInfo
        return info?.ssid?.removeSurrounding("\"")?.takeUnless { it == WifiManager.UNKNOWN_SSID || it.isBlank() }
    }

    private suspend fun evaluate(ctx: Context) {
        val prefs = UiPreferences.prefs.first()
        if (!prefs.autoConnectUntrustedWifi && !prefs.autoConnectCellular) return
        val snapshot = synchronized(this) { nets.values.toList() }
        val wifi = snapshot.firstOrNull { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) }
        val cell = snapshot.firstOrNull { it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) }
        val ssid = wifi?.let { currentSsid(ctx, it) }
        val key = when {
            wifi != null -> "wifi:${ssid ?: "?"}"
            cell != null -> "cell"
            else -> "none"
        }
        if (key == lastKey) return
        lastKey = key
        val want: Boolean? = when {
            wifi != null && ssid != null && ssid in prefs.trustedSsids -> false
            wifi != null && ssid != null -> if (prefs.autoConnectUntrustedWifi) true else null
            wifi == null && cell != null -> if (prefs.autoConnectCellular) true else null
            else -> null // SSID desconocido (sin permiso de ubicación): no decidir
        }
        if (want == null) return
        try {
            val manager = Application.getTunnelManager()
            val tunnel = manager.lastUsedTunnel ?: manager.getTunnels().firstOrNull() ?: return
            if (want && Application.getBackend() is GoBackend && GoBackend.VpnService.prepare(ctx) != null) return
            tunnel.setStateAsync(Tunnel.State.of(want))
        } catch (e: Throwable) {
            Log.w(TAG, "No se pudo aplicar la regla automática", e)
        }
    }
}
