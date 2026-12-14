/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.mobile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wireguard.android.R
import com.wireguard.android.activity.LogViewerActivity
import com.wireguard.android.activity.SettingsActivity
import com.wireguard.android.core.components.TunnelActions
import com.wireguard.android.core.theme.dynamicColorAvailable
import com.wireguard.android.core.theme.tabular
import com.wireguard.android.ui.WireGuardViewModel
import com.wireguard.android.util.AdminKnobs

@Composable
fun SettingsScreen(vm: WireGuardViewModel, actions: TunnelActions, padding: PaddingValues) {
    val ctx = LocalContext.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val tunnels by vm.tunnels.collectAsStateWithLifecycle()
    val backend by vm.backendInfo.collectAsStateWithLifecycle()
    var editSsids by rememberSaveable { mutableStateOf(false) }
    val isKernel by vm.isKernelBackend.collectAsStateWithLifecycle()
    var pickTunnel by rememberSaveable { mutableStateOf(false) }
    val target = tunnels.firstOrNull { it.isUp } ?: tunnels.firstOrNull()

    // Wi-Fi de confianza: el SSID solo es legible con ubicación (y en segundo plano, con «Todo el tiempo»).
    val bgPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun hasFine() = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    fun enableWifiRule() {
        vm.update { setAutoConnectUntrustedWifi(true) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(ctx, ctx.getString(R.string.cx_perm_background_hint), Toast.LENGTH_LONG).show()
            bgPerm.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }
    val locationPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Si solo se concede ubicación aproximada, el SSID no es legible: el switch no se activa.
        if (hasFine()) enableWifiRule()
        else Toast.makeText(ctx, ctx.getString(R.string.cx_perm_location_denied), Toast.LENGTH_LONG).show()
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Group(stringResource(R.string.cx_s_appearance)) {
                SwitchRow(Icons.Outlined.DarkMode, stringResource(R.string.cx_s_amoled), stringResource(R.string.cx_s_amoled_sum),
                    prefs.amoled) { v -> vm.update { setAmoled(v) } }
                SwitchRow(
                    Icons.Outlined.Palette, stringResource(R.string.cx_s_dynamic),
                    stringResource(if (dynamicColorAvailable) R.string.cx_s_dynamic_sum else R.string.cx_s_dynamic_unavailable),
                    prefs.dynamicColor && dynamicColorAvailable, enabled = dynamicColorAvailable,
                ) { v -> vm.update { setDynamicColor(v) } }
            }
        }
        item {
            Group(stringResource(R.string.cx_s_auto)) {
                // Solo existe con el backend de kernel (BootShutdownReceiver); con GoBackend lo cubre «VPN siempre activa».
                if (isKernel) SwitchRow(Icons.Outlined.PowerSettingsNew, stringResource(R.string.cx_s_boot), stringResource(R.string.cx_s_boot_sum),
                    prefs.restoreOnBoot) { v -> vm.update { setRestoreOnBoot(v) } }
                SwitchRow(
                    Icons.Outlined.Wifi, stringResource(R.string.cx_s_trusted),
                    stringResource(R.string.cx_s_trusted_sum) + "\n" + stringResource(R.string.cx_s_trusted_list, prefs.trustedSsids.size),
                    prefs.autoConnectUntrustedWifi, onClick = { editSsids = true },
                ) { v ->
                    when {
                        !v -> vm.update { setAutoConnectUntrustedWifi(false) }
                        hasFine() -> enableWifiRule()
                        else -> locationPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }
                SwitchRow(Icons.Outlined.SignalCellularAlt, stringResource(R.string.cx_s_cellular), stringResource(R.string.cx_s_cellular_sum),
                    prefs.autoConnectCellular) { v -> vm.update { setAutoConnectCellular(v) } }
            }
        }
        item {
            Group(stringResource(R.string.cx_s_security)) {
                LinkRow(Icons.Outlined.Shield, stringResource(R.string.cx_s_killswitch), stringResource(R.string.cx_s_killswitch_sum)) {
                    actions.startSafely(Intent(Settings.ACTION_VPN_SETTINGS))
                }
                LinkRow(
                    Icons.Outlined.Apps, stringResource(R.string.cx_s_split),
                    if (tunnels.size == 1) stringResource(R.string.cx_s_split_sum, tunnels[0].name)
                    else if (tunnels.isEmpty()) stringResource(R.string.cx_s_split_none) else stringResource(R.string.cx_choose_tunnel),
                    enabled = tunnels.isNotEmpty(),
                ) { if (tunnels.size == 1) actions.openEditor(tunnels[0].name) else pickTunnel = true }
                if (!AdminKnobs.disableConfigExport)
                    LinkRow(Icons.Outlined.Unarchive, stringResource(R.string.cx_s_export), stringResource(R.string.cx_s_export_sum)) {
                        actions.exportZip()
                    }
            }
        }
        item {
            Group(stringResource(R.string.cx_s_diag)) {
                LinkRow(Icons.Outlined.Article, stringResource(R.string.cx_s_logs), stringResource(R.string.cx_s_logs_sum)) {
                    actions.startSafely(Intent(ctx, LogViewerActivity::class.java))
                }
                LinkRow(Icons.Outlined.SettingsSuggest, stringResource(R.string.cx_s_advanced), stringResource(R.string.cx_s_advanced_sum)) {
                    actions.startSafely(Intent(ctx, SettingsActivity::class.java))
                }
                InfoRow(Icons.Outlined.Info, stringResource(R.string.cx_s_backend), backend)
            }
        }
    }
    if (pickTunnel) AlertDialog(
        onDismissRequest = { pickTunnel = false },
        title = { Text(stringResource(R.string.cx_choose_tunnel)) },
        text = {
            Column {
                tunnels.forEach { t ->
                    ListItem(
                        headlineContent = { Text(t.name) },
                        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        modifier = Modifier.clickable { pickTunnel = false; actions.openEditor(t.name) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { pickTunnel = false }) { Text(stringResource(R.string.cx_cancel)) } },
    )
    if (editSsids) TrustedSsidDialog(prefs.trustedSsids, onDismiss = { editSsids = false }) { set ->
        vm.update { setTrustedSsids(set) }; editSsids = false
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(vertical = 6.dp)) { content() }
        }
    }
}

@Composable
private fun RowShell(icon: ImageVector, title: String, summary: String?, enabled: Boolean, onClick: (() -> Unit)?, trailing: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(onClick = { onClick?.invoke() }, enabled = enabled && onClick != null, color = androidx.compose.ui.graphics.Color.Transparent) {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Surface(shape = CircleShape, color = cs.secondaryContainer, modifier = Modifier.size(40.dp)) {}
                Icon(icon, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.5f))
                summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant) }
            }
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, summary: String, checked: Boolean, enabled: Boolean = true,
                      onClick: (() -> Unit)? = null, onChange: (Boolean) -> Unit) =
    RowShell(icon, title, summary, enabled, onClick ?: { onChange(!checked) }) {
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }

@Composable
private fun LinkRow(icon: ImageVector, title: String, summary: String, enabled: Boolean = true, onClick: () -> Unit) =
    RowShell(icon, title, summary, enabled, onClick) {
        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }

@Composable
private fun InfoRow(icon: ImageVector, title: String, value: String) =
    RowShell(icon, title, null, true, null) {
        Text(value, style = MaterialTheme.typography.bodyMedium.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

@Composable
private fun TrustedSsidDialog(current: Set<String>, onDismiss: () -> Unit, onSave: (Set<String>) -> Unit) {
    var text by remember { mutableStateOf(current.sorted().joinToString("\n")) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cx_s_trusted)) },
        text = {
            OutlinedTextField(text, { text = it }, label = { Text(stringResource(R.string.cx_s_trusted_hint)) },
                minLines = 3, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.lines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()) }) {
                Text(stringResource(R.string.cx_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cx_cancel)) } },
    )
}
