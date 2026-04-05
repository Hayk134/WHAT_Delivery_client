package com.example.whatdelivery_client.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightBackground = Color(0xFFFFFCF2)
private val LightSurface = Color(0xFFFFF9E8)
private val LightSurfaceLow = Color(0xFFF3E3A7)
private val LightSurfaceHigh = Color(0xFFE5C96A)
private val LightPrimary = Color(0xFFCC9A06)
private val LightPrimarySoft = Color(0xFFF0D98D)
private val LightSecondary = Color(0xFFB88400)
private val LightAccent = Color(0xFFD8A91A)
private val LightError = Color(0xFFE59B42)
private val LightInk = Color(0xFF35280A)
private val LightMuted = Color(0xFF6E5616)
private val LightOutline = Color(0xFFD4B24E)
private val LightHeroStart = Color(0xFFE1BA46)
private val LightHeroCenter = Color(0xFFCC9A06)
private val LightHeroEnd = Color(0xFFB88400)

private val DarkBackground = Color(0xFF000000)
private val DarkSurface = Color(0xFF171208)
private val DarkSurfaceLow = Color(0xFF2A210D)
private val DarkSurfaceHigh = Color(0xFF4A390F)
private val DarkPrimary = Color(0xFFE0AE1E)
private val DarkPrimarySoft = Color(0xFF6A5210)
private val DarkSecondary = Color(0xFFC8920B)
private val DarkAccent = Color(0xFFD9A52B)
private val DarkError = Color(0xFFFFB25D)
private val DarkInk = Color(0xFFFFF8E3)
private val DarkMuted = Color(0xFFD8C27D)
private val DarkOutline = Color(0xFF7E6830)
private val DarkHeroStart = Color(0xFF3A2E0C)
private val DarkHeroCenter = Color(0xFFE0AE1E)
private val DarkHeroEnd = Color(0xFFB5810C)

private val isDarkPalette: @Composable () -> Boolean = { isSystemInDarkTheme() }

val BrandBackground: Color
    @Composable get() = if (isDarkPalette()) DarkBackground else LightBackground

val BrandSurface: Color
    @Composable get() = if (isDarkPalette()) DarkSurface else LightSurface

val BrandSurfaceLow: Color
    @Composable get() = if (isDarkPalette()) DarkSurfaceLow else LightSurfaceLow

val BrandSurfaceHigh: Color
    @Composable get() = if (isDarkPalette()) DarkSurfaceHigh else LightSurfaceHigh

val BrandPrimary: Color
    @Composable get() = if (isDarkPalette()) DarkPrimary else LightPrimary

val BrandPrimarySoft: Color
    @Composable get() = if (isDarkPalette()) DarkPrimarySoft else LightPrimarySoft

val BrandSecondary: Color
    @Composable get() = if (isDarkPalette()) DarkSecondary else LightSecondary

val BrandAccent: Color
    @Composable get() = if (isDarkPalette()) DarkAccent else LightAccent

val BrandError: Color
    @Composable get() = if (isDarkPalette()) DarkError else LightError

val BrandInk: Color
    @Composable get() = if (isDarkPalette()) DarkInk else LightInk

val BrandTextMuted: Color
    @Composable get() = if (isDarkPalette()) DarkMuted else LightMuted

val BrandOutline: Color
    @Composable get() = if (isDarkPalette()) DarkOutline else LightOutline

val BrandHeroStart: Color
    @Composable get() = if (isDarkPalette()) DarkHeroStart else LightHeroStart

val BrandHeroCenter: Color
    @Composable get() = if (isDarkPalette()) DarkHeroCenter else LightHeroCenter

val BrandHeroEnd: Color
    @Composable get() = if (isDarkPalette()) DarkHeroEnd else LightHeroEnd

internal val LightBrandScheme = BrandStaticScheme(
    background = LightBackground,
    surface = LightSurface,
    surfaceLow = LightSurfaceLow,
    surfaceHigh = LightSurfaceHigh,
    primary = LightPrimary,
    secondary = LightSecondary,
    accent = LightAccent,
    error = LightError,
    ink = LightInk,
    outline = LightOutline
)

internal val DarkBrandScheme = BrandStaticScheme(
    background = DarkBackground,
    surface = DarkSurface,
    surfaceLow = DarkSurfaceLow,
    surfaceHigh = DarkSurfaceHigh,
    primary = DarkPrimary,
    secondary = DarkSecondary,
    accent = DarkAccent,
    error = DarkError,
    ink = DarkInk,
    outline = DarkOutline
)

internal data class BrandStaticScheme(
    val background: Color,
    val surface: Color,
    val surfaceLow: Color,
    val surfaceHigh: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val error: Color,
    val ink: Color,
    val outline: Color,
)
