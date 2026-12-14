/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.telemetry

import android.os.SystemClock
import androidx.databinding.Observable
import androidx.databinding.ObservableList
import com.wireguard.android.Application
import com.wireguard.android.BR
import com.wireguard.android.backend.Tunnel
import com.wireguard.android.model.ObservableTunnel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

/**
 * Puente entre el modelo heredado (ObservableList + BaseObservable de data binding) y Flows.
 * No toca TunnelManager: solo observa y llama a sus APIs públicas.
 */
object TunnelRepository {
    private val manager get() = Application.getTunnelManager()

    suspend fun find(name: String): ObservableTunnel? = manager.getTunnels()[name]

    /** Lista de túneles; ignora deliberadamente BR.statistics para no reemitir en cada sondeo. */
    val tunnels: Flow<List<TunnelUi>> = callbackFlow {
        val list = manager.getTunnels()
        val watched = HashSet<ObservableTunnel>()
        fun emitSnapshot() { trySend(list.map { it.toUi() }) }
        val propCb = object : Observable.OnPropertyChangedCallback() {
            override fun onPropertyChanged(sender: Observable?, propertyId: Int) {
                if (propertyId == BR.state || propertyId == BR.name || propertyId == BR.config || propertyId == 0)
                    emitSnapshot()
            }
        }
        fun rewatch() {
            val now = list.toHashSet()
            (watched - now).forEach { it.removeOnPropertyChangedCallback(propCb); watched.remove(it) }
            (now - watched).forEach { it.addOnPropertyChangedCallback(propCb); watched.add(it) }
        }
        val listCb = object : ObservableList.OnListChangedCallback<ObservableList<ObservableTunnel>>() {
            override fun onChanged(sender: ObservableList<ObservableTunnel>?) { rewatch(); emitSnapshot() }
            override fun onItemRangeChanged(s: ObservableList<ObservableTunnel>?, a: Int, b: Int) = onChanged(s)
            override fun onItemRangeInserted(s: ObservableList<ObservableTunnel>?, a: Int, b: Int) = onChanged(s)
            override fun onItemRangeMoved(s: ObservableList<ObservableTunnel>?, a: Int, b: Int, c: Int) = onChanged(s)
            override fun onItemRangeRemoved(s: ObservableList<ObservableTunnel>?, a: Int, b: Int) = onChanged(s)
        }
        list.addOnListChangedCallback(listCb)
        rewatch(); emitSnapshot()
        awaitClose {
            list.removeOnListChangedCallback(listCb)
            watched.forEach { it.removeOnPropertyChangedCallback(propCb) }
        }
    }.flowOn(Dispatchers.Main.immediate).conflate().distinctUntilChanged()

    /** Sondea las estadísticas del túnel principal cada [periodMs]. Solo corre mientras haya suscriptores. */
    fun liveStats(periodMs: Long = 1000): Flow<LiveStats> = flow {
        var state = LiveStats()
        var prevRx = -1L; var prevTx = -1L; var prevT = 0L
        while (true) {
            val primary = pickPrimary()
            if (primary == null) {
                if (state.active) state = LiveStats()
                prevRx = -1
            } else {
                val stats = runCatching { manager.getTunnelStatistics(primary) }.getOrNull()
                if (primary.name != state.tunnelName) {
                    state = LiveStats(tunnelName = primary.name, upSinceElapsedMillis = SystemClock.elapsedRealtime())
                    prevRx = -1
                }
                if (stats != null) {
                    val now = SystemClock.elapsedRealtime()
                    val rx = stats.totalRx(); val tx = stats.totalTx()
                    var rxM = 0f; var txM = 0f
                    if (prevRx >= 0 && now > prevT) {
                        val dt = (now - prevT) / 1000f
                        rxM = ((rx - prevRx).coerceAtLeast(0) * 8f / dt / 1_000_000f)
                        txM = ((tx - prevTx).coerceAtLeast(0) * 8f / dt / 1_000_000f)
                    }
                    prevRx = rx; prevTx = tx; prevT = now
                    val hs = stats.peers().maxOfOrNull { stats.peer(it)?.latestHandshakeEpochMillis ?: 0L } ?: 0L
                    state = state.copy(
                        rxMbps = state.rxMbps.push(rxM), txMbps = state.txMbps.push(txM),
                        rxTotalBytes = rx, txTotalBytes = tx, lastHandshakeEpochMillis = hs,
                    )
                }
            }
            emit(state)
            delay(periodMs)
        }
    }.flowOn(Dispatchers.Main.immediate)

    /**
     * Latencia por túnel (ms). Reacciona a cambios en la lista (túneles añadidos o cuyo endpoint cambia
     * se miden de inmediato) y refresca cada [periodMs].
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun latencies(tunnels: Flow<List<TunnelUi>>, periodMs: Long = 20_000): Flow<Map<String, Int?>> =
        tunnels.map { list -> list.mapNotNull { t -> t.endpointHost?.let { t.name to it } } }
            .distinctUntilChanged()
            .flatMapLatest { targets ->
                flow {
                    if (targets.isEmpty()) { emit(emptyMap()); return@flow }
                    while (true) {
                        emit(coroutineScope { targets.map { (n, h) -> async { n to LatencyProber.probe(h) } }.awaitAll() }.toMap())
                        delay(periodMs)
                    }
                }
            }

    private suspend fun pickPrimary(): ObservableTunnel? {
        val last = manager.lastUsedTunnel
        if (last != null && last.state == Tunnel.State.UP) return last
        return manager.getTunnels().firstOrNull { it.state == Tunnel.State.UP }
    }

    private fun ObservableTunnel.toUi(): TunnelUi {
        val cfg = config // el getter lanza la carga perezosa; BR.config reemitirá al completarse
        val peer = cfg?.peers?.firstOrNull()
        val ep = peer?.endpoint?.orElse(null)
        return TunnelUi(
            name = name,
            isUp = state == Tunnel.State.UP,
            address = cfg?.`interface`?.addresses?.firstOrNull()?.toString(),
            peerCount = cfg?.peers?.size ?: 0,
            endpoint = ep?.toString(), // maneja IPv6 con corchetes
            endpointHost = ep?.host,
        )
    }
}
