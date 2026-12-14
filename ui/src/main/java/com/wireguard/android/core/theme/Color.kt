/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Semilla de respaldo cuando no hay color dinámico del sistema. */
val SeedFallback = Color(0xFF167C80)

/** Rojo del emblema original de WireGuard (insignia de la barra superior en TV). */
val WireGuardRed = Color(0xFF88171A)

/**
 * Esquema oscuro tonal derivado de #167C80 (tonos M3: primario T80, contenedor T30, neutros con croma bajo
 * del mismo tono). Solo se usa como fallback.
 */
val FallbackDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF80D4D6),
    onPrimary = Color(0xFF003738),
    primaryContainer = Color(0xFF004F51),
    onPrimaryContainer = Color(0xFF9CF1F3),
    inversePrimary = Color(0xFF006A6B),
    secondary = Color(0xFFB0CCCC),
    onSecondary = Color(0xFF1B3535),
    secondaryContainer = Color(0xFF324B4C),
    onSecondaryContainer = Color(0xFFCCE8E8),
    tertiary = Color(0xFFB3C8E8),
    onTertiary = Color(0xFF1C314B),
    tertiaryContainer = Color(0xFF334863),
    onTertiaryContainer = Color(0xFFD3E4FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1515),
    onBackground = Color(0xFFDDE4E3),
    surface = Color(0xFF0E1515),
    onSurface = Color(0xFFDDE4E3),
    surfaceVariant = Color(0xFF3F4948),
    onSurfaceVariant = Color(0xFFBEC9C8),
    outline = Color(0xFF889392),
    outlineVariant = Color(0xFF3F4948),
    inverseSurface = Color(0xFFDDE4E3),
    inverseOnSurface = Color(0xFF2B3231),
    surfaceTint = Color(0xFF80D4D6),
)

/**
 * Lleva cualquier esquema (dinámico o fallback) a negro puro: fondo y superficie en #000000 y
 * contenedores como mezclas muy sutiles del primario sobre negro. Conserva todos los roles de acento.
 */
fun ColorScheme.toAmoled(): ColorScheme {
    fun tint(f: Float) = lerp(Color.Black, primary, f)
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = tint(0.045f),
        surfaceContainer = tint(0.07f),
        surfaceContainerHigh = tint(0.10f),
        surfaceContainerHighest = tint(0.14f),
        surfaceBright = tint(0.18f),
        surfaceVariant = tint(0.14f),
    )
}
