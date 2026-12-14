/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wireguard.android.R
import com.wireguard.android.core.components.WireGuardLogo
import com.wireguard.android.core.components.rememberTunnelActions
import com.wireguard.android.ui.WireGuardViewModel
import kotlinx.coroutines.launch

private enum class Tab { Tunnels, Settings }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileApp(vm: WireGuardViewModel) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val actions = rememberTunnelActions { msg -> scope.launch { snackbar.showSnackbar(msg.toString()) } }
    var tab by rememberSaveable { mutableStateOf(Tab.Tunnels) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    BackHandler(tab == Tab.Settings) { tab = Tab.Tunnels }
    UpdaterEffect(snackbar)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = 96.dp)) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WireGuardLogo(height = 34.dp)
                            Spacer(Modifier.width(14.dp))
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                        }
                    },
                    actions = {
                        IconButton(onClick = { tab = Tab.Settings }) {
                            Icon(Icons.Outlined.Settings, stringResource(R.string.cx_settings))
                        }
                        IconButton(onClick = { showAdd = true }) {
                            Icon(Icons.Outlined.Add, stringResource(R.string.cx_add))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(top = inner.calculateTopPadding())) {
            val contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 132.dp)
            AnimatedContent(tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tab") { t ->
                when (t) {
                    Tab.Tunnels -> TunnelsScreen(vm, actions, contentPadding, onAdd = { showAdd = true })
                    Tab.Settings -> SettingsScreen(vm, actions, contentPadding)
                }
            }
            UpdateProgressBanner(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 120.dp))
            FloatingNavBar(
                tab = tab, onTab = { tab = it }, onAdd = { showAdd = true },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
            )
        }
    }
    if (showAdd) AddTunnelSheet(actions, onDismiss = { showAdd = false })
}

/** Barra inferior flotante en píldora + FAB, como en la referencia. */
@Composable
private fun FloatingNavBar(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(0.15f))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp, shadowElevation = 6.dp,
            modifier = Modifier.weight(1f),
        ) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                NavItem(Icons.Rounded.VpnLock, stringResource(R.string.cx_tunnels), tab == Tab.Tunnels) { onTab(Tab.Tunnels) }
                NavItem(Icons.Outlined.Tune, stringResource(R.string.cx_settings), tab == Tab.Settings) { onTab(Tab.Settings) }
            }
        }
        Spacer(Modifier.width(14.dp))
        FloatingActionButton(
            onClick = onAdd,
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(72.dp),
        ) { Icon(Icons.Rounded.Add, stringResource(R.string.cx_add), Modifier.size(32.dp)) }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, shape = CircleShape,
        color = androidx.compose.ui.graphics.Color.Transparent,
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(shape = CircleShape, color = if (selected) cs.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent) {
                Icon(icon, null, Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    tint = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) cs.onSurface else cs.onSurfaceVariant)
        }
    }
}
