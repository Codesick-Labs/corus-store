/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Exact Material token values used by the approved Corus screens.
 *
 * The Corus Tailwind configuration is the source of truth. Every value in this
 * object is copied from that configuration; no ad-hoc greys are used.
 */
object CorusPalette {
    val Blue = Color(0xFF1A73E8)
    val DeepBlue = Color(0xFF0B57D0)
    val PaleBlue = Color(0xFFD7E7FF)
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF05060A)
    val DeepBlack = Color(0xFF08090D)

    val SurfaceDim = Color(0xFF05060A)
    val Surface = Color(0xFF08090D)
    val SurfaceBright = Color(0xFF1D2028)
    val SurfaceContainerLowest = Color(0xFF05060A)
    val SurfaceContainerLow = Color(0xFF12141A)
    val SurfaceContainer = Color(0xFF151820)
    val SurfaceContainerHigh = Color(0xFF1D2028)
    val SurfaceContainerHighest = Color(0xFF2A2D36)

    val Secondary = Color(0xFFB8BFC9)
    val Tertiary = Color(0xFFD7E7FF)
    val Outline = Color(0xFF7C8593)
    val OutlineVariant = Color(0xFF232631)

    // Backwards-compatible aliases used by existing Compose components. Every
    // alias points at an exact Corus token; none is a new ad-hoc grey.
    val SurfaceLow = SurfaceContainerLow
    val SurfaceHigh = SurfaceContainerHigh
    val LineSoft = OutlineVariant
    val Line = SurfaceContainerHighest

    val Grey100 = Color(0xFFF5F7FA)
    val Grey200 = Secondary
    val Grey300 = Secondary
    val Grey400 = Secondary
    val Grey500 = Outline
    val Grey600 = SurfaceContainerHighest
    val Grey700 = Outline
    val Grey800 = SurfaceContainer
    val Grey900 = SurfaceContainerLow
}

/** Light semantic scheme copied directly from the Corus Tailwind config. */
val CorusLightColorScheme = lightColorScheme(
    primary = CorusPalette.Blue,
    onPrimary = CorusPalette.White,
    primaryContainer = CorusPalette.PaleBlue,
    onPrimaryContainer = CorusPalette.DeepBlue,
    secondary = CorusPalette.Grey500,
    onSecondary = CorusPalette.White,
    secondaryContainer = CorusPalette.Grey100,
    onSecondaryContainer = CorusPalette.DeepBlue,
    tertiary = CorusPalette.DeepBlue,
    onTertiary = CorusPalette.White,
    tertiaryContainer = CorusPalette.PaleBlue,
    onTertiaryContainer = CorusPalette.DeepBlue,
    error = CorusPalette.Blue,
    onError = CorusPalette.White,
    errorContainer = CorusPalette.Grey100,
    onErrorContainer = CorusPalette.DeepBlue,
    background = CorusPalette.Grey100,
    onBackground = CorusPalette.Black,
    surface = CorusPalette.Grey100,
    onSurface = CorusPalette.Black,
    surfaceDim = CorusPalette.Secondary,
    surfaceBright = CorusPalette.White,
    surfaceContainerLowest = CorusPalette.White,
    surfaceContainerLow = CorusPalette.Grey100,
    surfaceContainer = CorusPalette.PaleBlue,
    surfaceContainerHigh = CorusPalette.PaleBlue,
    surfaceContainerHighest = CorusPalette.Secondary,
    surfaceVariant = CorusPalette.PaleBlue,
    onSurfaceVariant = CorusPalette.Grey500,
    outline = CorusPalette.Outline,
    outlineVariant = CorusPalette.Secondary,
    inverseSurface = CorusPalette.SurfaceContainerLow,
    inverseOnSurface = CorusPalette.Grey100,
    inversePrimary = CorusPalette.Blue,
    scrim = CorusPalette.Black
)

/** Dark semantic scheme copied directly from the Corus Tailwind config. */
val CorusDarkColorScheme = darkColorScheme(
    primary = CorusPalette.Blue,
    onPrimary = CorusPalette.White,
    primaryContainer = CorusPalette.DeepBlue,
    onPrimaryContainer = CorusPalette.PaleBlue,
    secondary = CorusPalette.Secondary,
    onSecondary = CorusPalette.Black,
    secondaryContainer = CorusPalette.SurfaceContainerHigh,
    onSecondaryContainer = CorusPalette.PaleBlue,
    tertiary = CorusPalette.Tertiary,
    onTertiary = CorusPalette.Black,
    tertiaryContainer = CorusPalette.SurfaceContainer,
    onTertiaryContainer = CorusPalette.PaleBlue,
    error = CorusPalette.Blue,
    onError = CorusPalette.White,
    errorContainer = CorusPalette.SurfaceContainer,
    onErrorContainer = CorusPalette.PaleBlue,
    background = CorusPalette.DeepBlack,
    onBackground = CorusPalette.White,
    surface = CorusPalette.DeepBlack,
    onSurface = CorusPalette.White,
    surfaceDim = CorusPalette.Black,
    surfaceBright = CorusPalette.SurfaceContainerHigh,
    surfaceContainerLowest = CorusPalette.Black,
    surfaceContainerLow = CorusPalette.SurfaceContainerLow,
    surfaceContainer = CorusPalette.SurfaceContainer,
    surfaceContainerHigh = CorusPalette.SurfaceContainerHigh,
    surfaceContainerHighest = CorusPalette.SurfaceContainerHighest,
    surfaceVariant = CorusPalette.SurfaceContainerHighest,
    onSurfaceVariant = CorusPalette.Secondary,
    outline = CorusPalette.Outline,
    outlineVariant = CorusPalette.OutlineVariant,
    inverseSurface = CorusPalette.White,
    inverseOnSurface = CorusPalette.SurfaceContainerLow,
    inversePrimary = CorusPalette.DeepBlue,
    scrim = CorusPalette.Black
)

/**
 * Whether the active [MaterialTheme] is dark.
 *
 * Derived from the resolved color scheme rather than the system setting so it
 * stays correct when the user forces a light/dark theme on the phone variant.
 */
@Composable
@ReadOnlyComposable
private fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** Warning/caveat text uses the Corus primary token in both themes. */
val warningColor: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

/** Positive state uses the Corus primary token in both themes. */
val successColor: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

/** Installed/favourite indicator uses the Corus primary token in both themes. */
val colorPositive: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

/** Error is intentionally mapped to the Corus error token (blue), never red. */
val colorRed: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.error
