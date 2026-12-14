/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.mobile

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wireguard.android.R
import com.wireguard.android.core.components.LatencyBadge
import com.wireguard.android.core.components.OutlinePill
import com.wireguard.android.core.components.Sparkline
import com.wireguard.android.core.components.StatusPill
import com.wireguard.android.core.components.TunnelActions
import com.wireguard.android.core.components.durationLabel
import com.wireguard.android.core.components.peersLabel
import com.wireguard.android.core.telemetry.Fmt
import com.wireguard.android.core.telemetry.LiveStats
import com.wireguard.android.core.telemetry.Series
import com.wireguard.android.core.telemetry.TunnelUi
import com.wireguard.android.core.theme.tabular
import com.wireguard.android.ui.WireGuardViewModel

@Composable
fun TunnelsScreen(vm: WireGuardViewModel, actions: TunnelActions, padding: PaddingValues, onAdd: () -> Unit) {
    val tunnels by vm.tunnels.collectAsStateWithLifecycle()
    val latency by vm.latency.collectAsStateWithLifecycle()
    // State sin desenvolver: solo lo leen las hojas que muestran cifras en vivo.
    val live = vm.live.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val filtered by remember(tunnels) {
        derivedStateOf { if (query.isBlank()) tunnels else tunnels.filter { it.name.contains(query.trim(), ignoreCase = true) } }
    }
    // El hero usa el MISMO criterio que la telemetría (LiveStats.tunnelName) para no mezclar túneles.
    val liveName by remember { derivedStateOf { live.value.tunnelName } }
    val hero = tunnels.firstOrNull { it.name == liveName } ?: tunnels.firstOrNull { it.isUp } ?: tunnels.firstOrNull()
    var selected by rememberSaveable { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(tunnels) { selected = selected.filter { n -> tunnels.any { it.name == n } }.toSet() }
    BackHandler(selected.isNotEmpty()) { selected = emptySet() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item(key = "hero") {
            if (hero != null) HeroCard(hero, live, onOpen = { actions.openDetails(hero.name) }) { actions.setTunnelState(hero.name, it) }
            else EmptyState(onAdd)
        }
        item(key = "header") {
            if (selected.isNotEmpty()) SelectionBar(selected.size, onClose = { selected = emptySet() }, onSelectAll = { selected = filtered.map { it.name }.toSet() }, onDelete = { confirmDelete = true })
            else Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.cx_configured_tunnels), style = MaterialTheme.typography.titleLarge)
                    Text("${tunnels.size} " + stringResource(R.string.cx_tunnels).lowercase(), style = MaterialTheme.typography.titleMedium.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    placeholder = { Text(stringResource(R.string.cx_search)) },
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1.2f),
                )
            }
        }
        if (filtered.isEmpty() && query.isNotBlank()) item(key = "nomatch") {
            Text(stringResource(R.string.cx_no_match, query), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(filtered, key = { it.name }) { t ->
            TunnelRow(
                t, latency[t.name], live, Modifier.animateItem(),
                selected = t.name in selected, selectionMode = selected.isNotEmpty(),
                onToggle = { actions.setTunnelState(t.name, it) },
                onOpen = { actions.openDetails(t.name) },
                onSelect = { selected = if (t.name in selected) selected - t.name else selected + t.name },
            )
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(pluralStringResource(R.plurals.delete_title, selected.size, selected.size)) },
        confirmButton = {
            TextButton(onClick = { actions.deleteTunnels(selected.toList()); selected = emptySet(); confirmDelete = false }) {
                Text(stringResource(R.string.cx_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cx_cancel)) } },
    )
}

@Composable
private fun SelectionBar(count: Int, onClose: () -> Unit, onSelectAll: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.large).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, stringResource(R.string.cx_close)) }
        Text(stringResource(R.string.cx_selected, count), style = MaterialTheme.typography.titleMedium.tabular, modifier = Modifier.weight(1f))
        IconButton(onClick = onSelectAll) { Icon(Icons.Outlined.SelectAll, stringResource(R.string.cx_select_all)) }
        IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.cx_delete)) }
    }
}

@Composable
private fun HeroCard(t: TunnelUi, live: State<LiveStats>, onOpen: () -> Unit, onToggle: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.5.dp, if (t.isUp) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant),
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(listOf(
                    if (t.isUp) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainer, cs.surfaceContainerLow)))
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(t.isUp, stringResource(if (t.isUp) R.string.cx_badge_connected else R.string.cx_badge_off))
                Spacer(Modifier.width(12.dp))
                Text(t.name, style = MaterialTheme.typography.titleLarge, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                OutlinePill(stringResource(R.string.cx_protocol))
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (t.isUp) R.string.cx_connected else R.string.cx_disconnected),
                    style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                // Switch expresivo grande: el componente M3 escalado conserva semántica y animaciones.
                Switch(checked = t.isUp, onCheckedChange = onToggle, modifier = Modifier.scale(1.45f).padding(end = 10.dp))
            }
            Spacer(Modifier.height(8.dp))
            t.endpoint?.let { Text(it, style = MaterialTheme.typography.titleLarge.tabular, color = cs.onSurface) }
            if (t.isUp) HandshakeLine(live)
            Text(listOfNotNull(t.address, peersLabel(t.peerCount)).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge.tabular, color = cs.onSurfaceVariant)
            if (t.isUp) {
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(stringResource(R.string.cx_download), Icons.Rounded.ArrowDownward, cs.primary,
                        { live.value.rxMbps }, Modifier.weight(1f))
                    MetricCard(stringResource(R.string.cx_upload), Icons.Rounded.ArrowUpward, cs.tertiary,
                        { live.value.txMbps }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Totals(live)
            }
        }
    }
}

@Composable
private fun HandshakeLine(live: State<LiveStats>) {
    val s = live.value
    val since = Fmt.sinceSeconds(s.lastHandshakeEpochMillis)
    val up = Fmt.clock(SystemClock.elapsedRealtime() - s.upSinceElapsedMillis)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(Icons.Outlined.Timer, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(
            (if (since == null) stringResource(R.string.cx_handshake_never)
            else stringResource(R.string.cx_handshake_ago, durationLabel(since))) + " · " +
                stringResource(R.string.cx_active_for, up),
            style = MaterialTheme.typography.bodyLarge.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Totals(live: State<LiveStats>) {
    val s = live.value
    Text(stringResource(R.string.cx_totals, Fmt.bytes(s.rxTotalBytes), Fmt.bytes(s.txTotalBytes)),
        style = MaterialTheme.typography.bodyMedium.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun MetricCard(label: String, icon: ImageVector, accent: Color, series: () -> Series, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier
            .border(1.dp, cs.outlineVariant, MaterialTheme.shapes.large)
            .background(cs.surfaceContainerLow.copy(alpha = 0.6f), MaterialTheme.shapes.large)
            .padding(14.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        LiveMbps(series)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Row(
                Modifier.background(accent.copy(alpha = 0.14f), MaterialTheme.shapes.small).padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(14.dp), tint = accent)
            }
            Spacer(Modifier.width(8.dp))
            Sparkline(series, accent, Modifier.weight(1f).height(40.dp))
        }
    }
}

/** Hoja mínima que se recompone cada tick. */
@Composable
private fun LiveMbps(series: () -> Series) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(Fmt.mbps(series().last), style = MaterialTheme.typography.headlineMedium.tabular)
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.cx_unit_mbps), style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TunnelRow(
    t: TunnelUi, latencyMs: Int?, live: State<LiveStats>, modifier: Modifier,
    selected: Boolean, selectionMode: Boolean,
    onToggle: (Boolean) -> Unit, onOpen: () -> Unit, onSelect: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraLarge
    Surface(
        shape = shape,
        color = when { selected -> cs.secondaryContainer; t.isUp -> cs.surfaceContainer; else -> cs.surfaceContainerLow },
        border = BorderStroke(if (selected) 2.dp else 1.dp,
            when { selected -> cs.primary; t.isUp -> cs.primary.copy(alpha = 0.35f); else -> cs.outlineVariant }),
        modifier = modifier.fillMaxWidth().clip(shape).combinedClickable(
            onClick = { if (selectionMode) onSelect() else onOpen() },
            onLongClick = onSelect, // pulsación larga = multiselección (como el ActionMode original)
        ),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AccountTree, null, Modifier.size(32.dp), tint = if (t.isUp) cs.primary else cs.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.name, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(10.dp))
                    LatencyBadge(latencyMs, t.isUp)
                }
                Text(listOfNotNull(t.address, peersLabel(t.peerCount)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium.tabular, color = cs.onSurfaceVariant)
                if (t.isUp) {
                    val s = live.value // solo la fila activa lee la telemetría
                    if (s.tunnelName == t.name)
                        Text(stringResource(R.string.cx_totals, Fmt.bytes(s.rxTotalBytes), Fmt.bytes(s.txTotalBytes)),
                            style = MaterialTheme.typography.bodySmall.tabular, color = cs.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = t.isUp, onCheckedChange = onToggle, enabled = !selectionMode)
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            Text(stringResource(R.string.cx_no_tunnels), style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = onAdd) { Text(stringResource(R.string.cx_add)) }
        }
    }
}
