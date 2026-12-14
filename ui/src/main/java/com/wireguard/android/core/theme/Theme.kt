/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cifras de ancho fijo: velocidades, bytes, IP y cronómetros no "bailan" al refrescarse. */
val TextStyle.tabular: TextStyle get() = copy(fontFeatureSettings = "tnum")

val dynamicColorAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val BaseType = Typography()
private val ExpressiveType = BaseType.copy(
    displaySmall = BaseType.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineLarge = BaseType.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = BaseType.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = BaseType.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

/**
 * Tema común a móvil y TV. Prioridad: color dinámico del sistema (Android 12+) → fallback #167C80.
 * Después, si [UiPrefs.amoled], se fuerza negro puro.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WireGuardTheme(prefs: UiPrefs, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val useDynamic = prefs.dynamicColor && dynamicColorAvailable
    val scheme = remember(useDynamic, prefs.amoled, context) {
        val base = if (useDynamic) dynamicDarkColorScheme(context) else FallbackDarkScheme
        if (prefs.amoled) base.toAmoled() else base
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ExpressiveShapes,
        typography = ExpressiveType,
        content = content,
    )
}
