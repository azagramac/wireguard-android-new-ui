/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wireguard.android.Application
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.WgQuickBackend
import com.wireguard.android.core.telemetry.LiveStats
import com.wireguard.android.core.telemetry.TunnelRepository
import com.wireguard.android.core.telemetry.TunnelUi
import com.wireguard.android.core.theme.UiPreferences
import com.wireguard.android.core.theme.UiPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Estado compartido por móvil y TV. Flujos separados a propósito:
 *  - [tunnels] cambia rara vez (estado/config) → recompone la lista.
 *  - [live] cambia cada segundo → solo lo leen las tarjetas métricas y las sparklines.
 *  - [latency] cada 20 s → solo los badges de ms.
 * WhileSubscribed(5 s): el sondeo se detiene al salir de pantalla y sobrevive a rotaciones.
 */
class WireGuardViewModel : ViewModel() {
    private val sharing = SharingStarted.WhileSubscribed(5_000)

    val prefs: StateFlow<UiPrefs> = UiPreferences.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, UiPrefs())
    val tunnels: StateFlow<List<TunnelUi>> = TunnelRepository.tunnels.stateIn(viewModelScope, sharing, emptyList())
    val live: StateFlow<LiveStats> = TunnelRepository.liveStats().stateIn(viewModelScope, sharing, LiveStats())
    val latency: StateFlow<Map<String, Int?>> =
        TunnelRepository.latencies(TunnelRepository.tunnels).stateIn(viewModelScope, sharing, emptyMap())

    /** `restore_on_boot` solo funciona con el backend de kernel (BootShutdownReceiver); con GoBackend lo cubre «VPN siempre activa». */
    private val _kernelBackend = MutableStateFlow(false)
    val isKernelBackend = _kernelBackend.asStateFlow()

    private val _backendInfo = MutableStateFlow("…")
    val backendInfo = _backendInfo.asStateFlow()

    init {
        viewModelScope.launch {
            val backend = Application.getBackend()
            val kind = when (backend) {
                is WgQuickBackend -> "Kernel (wg-quick)"
                is GoBackend -> "Userspace (wireguard-go)"
                else -> backend.javaClass.simpleName
            }
            _kernelBackend.value = backend is WgQuickBackend
            _backendInfo.value = runCatching { "$kind ${backend.version}" }.getOrDefault(kind)
        }
    }

    fun update(block: suspend UiPreferences.() -> Unit) { viewModelScope.launch { UiPreferences.block() } }
}
