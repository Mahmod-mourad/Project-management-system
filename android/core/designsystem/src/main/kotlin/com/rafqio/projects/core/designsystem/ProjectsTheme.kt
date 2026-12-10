package com.rafqio.projects.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable

// The system font, which also covers Arabic. One instance, not one per call.
private val ProjectsTypography = Typography()

/**
 * Every screen draws inside this. It follows the system's dark setting.
 * Brand colors, not dynamic color: the app should look like the web app.
 */
@Composable
fun ProjectsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = ProjectsShapes,
        typography = ProjectsTypography,
        content = content,
    )
}
