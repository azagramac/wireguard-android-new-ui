/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.tv

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wireguard.android.R
import com.wireguard.android.activity.LogViewerActivity
import com.wireguard.android.activity.TvMainActivity
import com.wireguard.android.core.components.LatencyBadge
import com.wireguard.android.core.components.Sparkline
import com.wireguard.android.core.components.StatusPill
import com.wireguard.android.core.components.TunnelActions
import com.wireguard.android.core.components.WireGuardLogo
import com.wireguard.android.core.components.durationLabel
import com.wireguard.android.core.components.peersLabel
import com.wireguard.android.core.components.rememberTunnelActions
import com.wireguard.android.core.telemetry.Fmt
import com.wireguard.android.core.telemetry.LiveStats
import com.wireguard.android.core.telemetry.Series
import com.wireguard.android.core.telemetry.TunnelUi
import com.wireguard.android.core.theme.WireGuardRed
import com.wireguard.android.core.theme.dynamicColorAvailable
import com.wireguard.android.core.theme.tabular
import com.wireguard.android.ui.WireGuardViewModel
import kotlinx.coroutines.delay

private enum class Section { Tunnels, Live, Settings }

@Composable
fun TvApp(vm: WireGuardViewModel) {
    val ctx = LocalContext.current
    val actions = rememberTunnelActions { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show() }
    val tunnels by vm.tunnels.collectAsStateWithLifecycle()
    val latency by vm.latency.collectAsStateWithLifecycle()
    val live = vm.live.collectAsStateWithLifecycle()
    var section by rememberSaveable { mutableStateOf(Section.Tunnels) }
    // Mismo criterio que la telemetría (LiveStats.tunnelName); derivedStateOf evita recomponer cada segundo.
    val liveName by remember { androidx.compose.runtime.derivedStateOf { live.value.tunnelName } }
    val active = tunnels.firstOrNull { it.name == liveName } ?: tunnels.firstOrNull { it.isUp }

    // Márgenes de overscan recomendados para 10-foot UI (48 dp horizontal, 27 dp vertical).
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 48.dp, vertical = 27.dp)) {
        TvTopBar(active != null, ctx)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            NavRail(section) { section = it }
            when (section) {
                Section.Tunnels -> {
                    StatusPanel(active, tunnels.firstOrNull(), live, actions, big = false, Modifier.weight(1.1f))
                    TunnelsPanel(tunnels, latency, actions, Modifier.weight(1f))
                }
                Section.Live -> StatusPanel(active, tunnels.firstOrNull(), live, actions, big = true, Modifier.weight(1f))
                Section.Settings -> TvSettings(vm, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TvTopBar(vpnUp: Boolean, ctx: Context) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) { value = System.currentTimeMillis(); delay(1000L * (60 - (value / 1000) % 60)) }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).background(WireGuardRed, CircleShape), contentAlignment = Alignment.Center) {
            WireGuardLogo(height = 34.dp, tint = Color.White)
        }
        Spacer(Modifier.width(16.dp))
        Text(stringResource(R.string.cx_app_name_tv), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.width(24.dp))
        StatusPill(vpnUp, stringResource(if (vpnUp) R.string.cx_vpn_active else R.string.cx_vpn_inactive))
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.Schedule, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(DateFormat.getTimeFormat(ctx).format(now), style = MaterialTheme.typography.headlineSmall.tabular)
        Spacer(Modifier.width(24.dp))
        RoundAction(Icons.Outlined.ViewList, stringResource(R.string.cx_tv_manage)) {
            startSafe(ctx, Intent(ctx, TvMainActivity::class.java))
        }
        Spacer(Modifier.width(12.dp))
        RoundAction(Icons.Outlined.Article, stringResource(R.string.cx_s_logs)) {
            startSafe(ctx, Intent(ctx, LogViewerActivity::class.java))
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, onClick: () -> Unit) =
    TvCard(onClick, Modifier.size(52.dp), shape = CircleShape, container = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Icon(icon, label, Modifier.align(Alignment.Center))
    }

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun NavRail(section: Section, onSelect: (Section) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.width(132.dp).fillMaxHeight()
            .background(cs.surfaceContainerLow, MaterialTheme.shapes.extraLarge)
            .border(1.dp, cs.outlineVariant, MaterialTheme.shapes.extraLarge)
            .focusRestorer() // al volver al rail, el foco regresa a la sección activa
            .focusGroup()
            .padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RailItem(Icons.Rounded.VpnLock, stringResource(R.string.cx_tunnels), section == Section.Tunnels) { onSelect(Section.Tunnels) }
        RailItem(Icons.Outlined.MonitorHeart, stringResource(R.string.cx_live), section == Section.Live) { onSelect(Section.Live) }
        RailItem(Icons.Outlined.Settings, stringResource(R.string.cx_settings), section == Section.Settings) { onSelect(Section.Settings) }
    }
}

@Composable
private fun RailItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TvCard(
            onClick, Modifier.size(76.dp), shape = MaterialTheme.shapes.large, selected = selected,
            container = if (selected) cs.primaryContainer else Color.Transparent,
            onFocus = onClick, // en TV, enfocar una sección la abre
        ) {
            Icon(icon, label, Modifier.align(Alignment.Center).size(34.dp),
                tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) cs.primary else cs.onSurfaceVariant)
    }
}

@Composable
private fun Panel(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxHeight()
            .background(cs.surfaceContainerLow, MaterialTheme.shapes.extraLarge)
            .border(1.dp, cs.outlineVariant, MaterialTheme.shapes.extraLarge)
            .padding(28.dp),
    ) { content() }
}

@Composable
private fun PanelTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun StatusPanel(
    active: TunnelUi?, fallback: TunnelUi?, live: State<LiveStats>, actions: TunnelActions, big: Boolean, modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Panel(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PanelTitle(stringResource(R.string.cx_connection_status))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(12.dp).background(if (active != null) cs.primary else cs.outline, CircleShape))
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(stringResource(if (active != null) R.string.cx_connected else R.string.cx_disconnected),
                style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
            (active ?: fallback)?.let { Text(it.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        if (active != null) {
            UptimeLine(live)
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth().border(1.dp, cs.outlineVariant, MaterialTheme.shapes.large).padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                TvMetric(stringResource(R.string.cx_download), Icons.Rounded.Download, cs.primary, { live.value.rxMbps },
                    { stringResource(R.string.cx_rx, Fmt.bytes(live.value.rxTotalBytes)) }, big, Modifier.weight(1f))
                TvMetric(stringResource(R.string.cx_upload), Icons.Rounded.Upload, cs.tertiary, { live.value.txMbps },
                    { stringResource(R.string.cx_tx, Fmt.bytes(live.value.txTotalBytes)) }, big, Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            Row {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Detail(stringResource(R.string.cx_endpoint), active.endpoint ?: "—")
                    Detail(stringResource(R.string.cx_peers_label), peersLabel(active.peerCount))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Detail(stringResource(R.string.cx_internal_ip), active.address ?: "—")
                    HandshakeDetail(live)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val target = active ?: fallback
        if (target != null) {
            TvCard(
                onClick = { actions.setTunnelState(target.name, active == null) },
                modifier = Modifier.fillMaxWidth().height(64.dp), shape = CircleShape,
                container = cs.primaryContainer.copy(alpha = 0.25f),
            ) {
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PowerSettingsNew, null, tint = cs.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (active != null) stringResource(R.string.cx_disconnect) else stringResource(R.string.cx_connect, target.name),
                        style = MaterialTheme.typography.titleLarge, color = cs.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun UptimeLine(live: State<LiveStats>) {
    val up = Fmt.clock(SystemClock.elapsedRealtime() - live.value.upSinceElapsedMillis)
    Text("wireguard · " + stringResource(R.string.cx_active_for, up),
        style = MaterialTheme.typography.bodyLarge.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun HandshakeDetail(live: State<LiveStats>) {
    val since = Fmt.sinceSeconds(live.value.lastHandshakeEpochMillis)
    Detail(stringResource(R.string.cx_last_handshake), since?.let { durationLabel(it) } ?: "—")
}

@Composable
private fun Detail(label: String, value: String) = Column {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.titleMedium.tabular, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun TvMetric(
    label: String, icon: ImageVector, accent: Color, series: () -> Series, total: @Composable () -> String,
    big: Boolean, modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        Text(Fmt.mbps(series().last) + " " + stringResource(R.string.cx_unit_mbps),
            style = MaterialTheme.typography.headlineSmall.tabular)
        Spacer(Modifier.height(10.dp))
        Sparkline(
            series, accent,
            Modifier.fillMaxWidth().height(if (big) 180.dp else 84.dp)
                .background(cs.surfaceContainer, MaterialTheme.shapes.medium)
                .border(1.dp, cs.outlineVariant, MaterialTheme.shapes.medium),
            grid = cs.outlineVariant.copy(alpha = 0.35f),
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = accent)
            Spacer(Modifier.width(6.dp))
            Text(total(), style = MaterialTheme.typography.bodyLarge.tabular, color = cs.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun TunnelsPanel(tunnels: List<TunnelUi>, latency: Map<String, Int?>, actions: TunnelActions, modifier: Modifier) {
    val ctx = LocalContext.current
    val first = remember { FocusRequester() }
    val hasCamera = remember { ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    LaunchedEffect(tunnels.isNotEmpty()) { runCatching { first.requestFocus() } } // foco inicial D-Pad
    Panel(modifier) {
        PanelTitle(stringResource(R.string.cx_available_tunnels))
        Spacer(Modifier.height(16.dp))
        LazyColumn(Modifier.focusRestorer(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(tunnels, key = { _, t -> t.name }) { i, t ->
                TvCard(
                    onClick = { actions.setTunnelState(t.name, !t.isUp) },
                    modifier = Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(first) else Modifier),
                    selected = t.isUp,
                    container = if (t.isUp) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(Modifier.padding(horizontal = 24.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(t.address, peersLabel(t.peerCount),
                                    stringResource(if (t.isUp) R.string.cx_badge_connected else R.string.cx_badge_off)).joinToString(" · "),
                                style = MaterialTheme.typography.bodyLarge.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (latency[t.name] != null) {
                            Icon(Icons.Outlined.SignalCellularAlt, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                        }
                        LatencyBadge(latency[t.name], t.isUp)
                        Spacer(Modifier.width(16.dp))
                        // Solo visual: el clic de la tarjeta conmuta. Así el D-Pad tiene una parada por fila.
                        Switch(checked = t.isUp, onCheckedChange = null)
                    }
                }
            }
            item(key = "add") {
                AddCard(Icons.Outlined.Add, stringResource(R.string.cx_add_tv),
                    if (tunnels.isEmpty()) Modifier.focusRequester(first) else Modifier) {
                    if (hasRealDocumentPicker(ctx)) actions.importFile()
                    else startSafe(ctx, Intent(ctx, TvMainActivity::class.java)) // navegador de archivos propio de upstream
                }
            }
            if (hasCamera) item(key = "qr") {
                AddCard(Icons.Outlined.QrCodeScanner, stringResource(R.string.cx_add_qr)) { actions.scanQr() }
            }
        }
    }
}

@Composable
private fun AddCard(icon: ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    TvCard(onClick, modifier.fillMaxWidth(), dashed = true, container = Color.Transparent) {
        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }

/** Android TV trae "stubs" de DocumentsUI que solo muestran un Toast: misma detección que TvMainActivity. */
private fun hasRealDocumentPicker(ctx: Context): Boolean {
    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
    @Suppress("DEPRECATION")
    val list = ctx.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    return list.any {
        val p = it.activityInfo.packageName
        !p.startsWith("com.google.android.tv.frameworkpackagestubs") && !p.startsWith("com.android.tv.frameworkpackagestubs")
    }
}

@Composable
private fun TvSettings(vm: WireGuardViewModel, modifier: Modifier) {
    val ctx = LocalContext.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val backend by vm.backendInfo.collectAsStateWithLifecycle()
    val isKernel by vm.isKernelBackend.collectAsStateWithLifecycle()
    Panel(modifier) {
        PanelTitle(stringResource(R.string.cx_settings))
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { TvToggle(stringResource(R.string.cx_s_amoled), stringResource(R.string.cx_s_amoled_sum), prefs.amoled) { vm.update { setAmoled(it) } } }
            item {
                TvToggle(stringResource(R.string.cx_s_dynamic),
                    stringResource(if (dynamicColorAvailable) R.string.cx_s_dynamic_sum else R.string.cx_s_dynamic_unavailable),
                    prefs.dynamicColor && dynamicColorAvailable) { if (dynamicColorAvailable) vm.update { setDynamicColor(it) } }
            }
            if (isKernel) item { TvToggle(stringResource(R.string.cx_s_boot), stringResource(R.string.cx_s_boot_sum), prefs.restoreOnBoot) { vm.update { setRestoreOnBoot(it) } } }
            item { TvLink(Icons.Outlined.ViewList, stringResource(R.string.cx_tv_manage), null) { startSafe(ctx, Intent(ctx, TvMainActivity::class.java)) } }
            item { TvLink(Icons.Outlined.Article, stringResource(R.string.cx_s_logs), null) { startSafe(ctx, Intent(ctx, LogViewerActivity::class.java)) } }
            item { TvLink(Icons.Outlined.SettingsSuggest, stringResource(R.string.cx_s_backend), backend) { } }
        }
    }
}

@Composable
private fun TvToggle(title: String, summary: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    TvCard({ onChange(!checked) }, Modifier.fillMaxWidth()) {
        Row(Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }

@Composable
private fun TvLink(icon: ImageVector, title: String, value: String?, onClick: () -> Unit) =
    TvCard(onClick, Modifier.fillMaxWidth()) {
        Row(Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            value?.let { Text(it, style = MaterialTheme.typography.bodyLarge.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }

private fun startSafe(ctx: Context, intent: Intent) {
    try { ctx.startActivity(intent) } catch (e: android.content.ActivityNotFoundException) {
        Toast.makeText(ctx, ctx.getString(R.string.cx_error_no_app), Toast.LENGTH_LONG).show()
    }
}
