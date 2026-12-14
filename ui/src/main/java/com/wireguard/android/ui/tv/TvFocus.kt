/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Superficie enfocable para D-Pad sobre Material 3 normal (un único ColorScheme para móvil y TV).
 * Foco = escala 1.03 + anillo `primary` de 3 dp + relleno tonal. `clickable` ya responde a
 * DPAD_CENTER / ENTER, así que no hace falta manejar KeyEvents.
 */
@Composable
fun TvCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    selected: Boolean = false,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    dashed: Boolean = false,
    onFocus: (() -> Unit)? = null,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.03f else 1f, label = "scale")
    val ring by animateColorAsState(
        when { focused -> cs.primary; selected -> cs.primary.copy(alpha = 0.55f); else -> cs.outlineVariant }, label = "ring")
    val width by animateDpAsState(if (focused) 3.dp else 1.dp, label = "ring-w")
    val fill by animateColorAsState(if (focused) cs.primaryContainer.copy(alpha = 0.45f) else container, label = "fill")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus?.invoke() }
            .clip(shape)
            .background(fill)
            .then(
                if (dashed && !focused) Modifier.drawBehind {
                    drawRoundRect(ring, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))),
                        cornerRadius = CornerRadius(24.dp.toPx()))
                } else Modifier.border(width, ring, shape)
            )
            .clickable(onClick = onClick),
    ) { content(focused) }
}
