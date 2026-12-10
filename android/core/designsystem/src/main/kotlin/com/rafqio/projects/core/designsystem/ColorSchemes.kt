package com.rafqio.projects.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

// Layer 2: what each color is for. Dark is not inverted light: the same roles
// point at different primitives. ContrastTest checks every text and outline
// pair on every surface level. Every role a stock component reads is set
// here, so none falls back to Material's baseline purple.
//
// Where this differs from the web, it is on purpose:
// - Primary and error are one step darker in light (cyan-800, red-700) and
//   error one step lighter in dark (red-300). The web's shades drop under
//   4.5:1 as text on the darker surface levels: a focused or failed text
//   field's label is drawn in them on the highest one.
// - Secondary text (onSurfaceVariant) is one step stronger than the web's
//   muted gray, because filled cards and text fields sit on the darker
//   surface levels, where the web's shade drops under 4.5:1.
// - The outline is darker than the web's border gray (1.2:1 on white): fine
//   for a divider (outlineVariant), too faint for a text field's edge.

internal val LightColors =
    lightColorScheme(
        primary = Cyan800,
        onPrimary = White,
        primaryContainer = Cyan100,
        onPrimaryContainer = Cyan900,
        inversePrimary = Cyan400,
        secondary = Gray700,
        onSecondary = White,
        secondaryContainer = Gray200,
        onSecondaryContainer = Gray900,
        tertiary = Blue700,
        onTertiary = White,
        tertiaryContainer = Blue100,
        onTertiaryContainer = Blue900,
        background = White,
        onBackground = Gray900,
        surface = White,
        onSurface = Gray900,
        surfaceVariant = Gray100,
        onSurfaceVariant = Gray600,
        surfaceDim = Gray200,
        surfaceBright = White,
        surfaceContainerLowest = White,
        surfaceContainerLow = Gray50,
        surfaceContainer = Gray100,
        surfaceContainerHigh = Gray150,
        surfaceContainerHighest = Gray200,
        inverseSurface = Gray900,
        inverseOnSurface = Gray50,
        error = Red700,
        onError = White,
        errorContainer = Red100,
        onErrorContainer = Red900,
        outline = Gray500,
        outlineVariant = Gray200,
    )

internal val DarkColors =
    darkColorScheme(
        primary = Cyan400,
        onPrimary = Neutral900,
        primaryContainer = Cyan900,
        onPrimaryContainer = Cyan100,
        inversePrimary = Cyan700,
        secondary = Neutral300,
        onSecondary = Neutral900,
        secondaryContainer = Neutral700,
        onSecondaryContainer = Neutral50,
        tertiary = Blue400,
        onTertiary = Neutral900,
        tertiaryContainer = Blue900,
        onTertiaryContainer = Blue100,
        background = Neutral900,
        onBackground = Neutral50,
        surface = Neutral900,
        onSurface = Neutral50,
        surfaceVariant = Neutral800,
        onSurfaceVariant = Neutral300,
        surfaceDim = Neutral900,
        surfaceBright = Neutral700,
        surfaceContainerLowest = Neutral950,
        surfaceContainerLow = Neutral850,
        surfaceContainer = Neutral800,
        surfaceContainerHigh = Neutral775,
        surfaceContainerHighest = Neutral750,
        inverseSurface = Neutral50,
        inverseOnSurface = Neutral900,
        error = Red300,
        onError = Neutral900,
        errorContainer = Red900,
        onErrorContainer = Red100,
        outline = Neutral400,
        outlineVariant = Neutral700,
    )
