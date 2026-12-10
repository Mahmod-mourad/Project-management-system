package com.rafqio.projects.core.designsystem

import androidx.compose.ui.graphics.Color

// Layer 1: the palette, following the web app's globals.css: a cyan primary and
// a blue accent over plain grays, with a neutral (not blue) dark theme. No
// meaning attached, and internal: screens use the semantic roles in
// MaterialTheme.colorScheme, never these. values/colors.xml repeats White,
// Neutral900, and Cyan800 for the launch window: change them together.

internal val White = Color(0xFFFFFFFF)

internal val Gray50 = Color(0xFFF9FAFB)
internal val Gray100 = Color(0xFFF3F4F6)

// Not a Tailwind step: halfway between gray-100 and gray-200, so the five
// surface levels each get their own tone.
internal val Gray150 = Color(0xFFECEDF0)
internal val Gray200 = Color(0xFFE5E7EB)
internal val Gray500 = Color(0xFF6B7280)
internal val Gray600 = Color(0xFF4B5563)
internal val Gray700 = Color(0xFF374151)
internal val Gray900 = Color(0xFF111827)

internal val Neutral50 = Color(0xFFFAFAFA)
internal val Neutral100 = Color(0xFFF5F5F5)
internal val Neutral300 = Color(0xFFD4D4D4)
internal val Neutral400 = Color(0xFFA3A3A3)
internal val Neutral600 = Color(0xFF525252)
internal val Neutral700 = Color(0xFF404040)

// Between the neighbouring steps, so every surface level gets its own tone.
internal val Neutral750 = Color(0xFF333333)
internal val Neutral775 = Color(0xFF2C2C2C)
internal val Neutral800 = Color(0xFF262626)
internal val Neutral850 = Color(0xFF1C1C1C)
internal val Neutral900 = Color(0xFF121212)
internal val Neutral950 = Color(0xFF0A0A0A)

internal val Cyan100 = Color(0xFFCFFAFE)
internal val Cyan400 = Color(0xFF22D3EE)
internal val Cyan700 = Color(0xFF0E7490)
internal val Cyan800 = Color(0xFF155E75)
internal val Cyan900 = Color(0xFF164E63)

internal val Blue100 = Color(0xFFDBEAFE)
internal val Blue400 = Color(0xFF60A5FA)
internal val Blue700 = Color(0xFF1D4ED8)
internal val Blue900 = Color(0xFF1E3A8A)

internal val Red100 = Color(0xFFFEE2E2)
internal val Red300 = Color(0xFFFCA5A5)
internal val Red700 = Color(0xFFB91C1C)
internal val Red900 = Color(0xFF7F1D1D)
