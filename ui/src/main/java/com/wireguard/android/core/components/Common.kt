/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wireguard.android.R
import com.wireguard.android.core.theme.tabular

/** Emblema original de WireGuard (mismo vector que el icono de la app, recortado). */
@Composable
fun WireGuardLogo(height: Dp, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Image(
        painter = painterResource(R.drawable.ic_wireguard_logo),
        contentDescription = stringResource(R.string.app_name),
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier.size(width = height * 0.574f, height = height),
    )
}

/** Píldora de estado con punto: CONECTADO / inactivo. */
@Composable
fun StatusPill(connected: Boolean, label: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val fg = if (connected) cs.primary else cs.onSurfaceVariant
    Row(
        modifier
            .background(if (connected) cs.primary.copy(alpha = 0.12f) else cs.surfaceContainerHigh, CircleShape)
            .border(1.dp, fg.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).background(fg, CircleShape))
        Text(label.uppercase(), style = MaterialTheme.typography.labelLarge, color = fg, fontWeight = FontWeight.SemiBold)
    }
}

/** Píldora neutra con borde (protocolo, interfaz). */
@Composable
fun OutlinePill(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Badge de latencia; el color sube de tono solo si el túnel está activo. Oculto si no hay medida. */
@Composable
fun LatencyBadge(ms: Int?, active: Boolean, modifier: Modifier = Modifier) {
    if (ms == null) return
    val cs = MaterialTheme.colorScheme
    Text(
        "$ms ms",
        style = MaterialTheme.typography.labelLarge.tabular,
        color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
        modifier = modifier
            .semantics { contentDescription = "$ms ms" }
            .background(if (active) cs.primaryContainer else cs.surfaceContainerHighest, MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun peersLabel(n: Int): String =
    if (n == 1) stringResource(R.string.cx_peer_one) else stringResource(R.string.cx_peers, n)

@Composable
fun durationLabel(seconds: Long): String =
    if (seconds < 120) stringResource(R.string.cx_seconds, seconds.toInt())
    else stringResource(R.string.cx_minutes, (seconds / 60).toInt())
