/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.mobile

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.vector.ImageVector
import com.wireguard.android.R
import com.wireguard.android.core.components.TunnelActions

/** Equivalente Compose de AddTunnelsSheet: archivo, QR o creación manual. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTunnelSheet(actions: TunnelActions, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Item(Icons.Outlined.FileOpen, stringResource(R.string.cx_add_file)) { onDismiss(); actions.importFile() }
            Item(Icons.Outlined.QrCodeScanner, stringResource(R.string.cx_add_qr)) { onDismiss(); actions.scanQr() }
            Item(Icons.Outlined.Create, stringResource(R.string.cx_add_manual)) { onDismiss(); actions.createManually() }
        }
    }
}

@Composable
private fun Item(icon: ImageVector, text: String, onClick: () -> Unit) = ListItem(
    headlineContent = { Text(text) },
    leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
)
