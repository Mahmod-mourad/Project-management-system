package com.rafqio.projects.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * The spacing scale, closed: 4, 8, 12, 16, 24, 32, 48, 64. Nothing between,
 * so no screen ends up 2 dp off from its neighbor.
 */
object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
    val xxxl = 64.dp
}

/** Icon sizes: inline with text, the usual action icon, and a hero icon. */
object IconSize {
    val sm = 16.dp
    val md = 24.dp
    val lg = 48.dp
}

// The web's --radius is 0.5rem (8 dp) for medium; the other steps are this
// app's, spaced around it. Material buttons ignore these and stay pills.
internal val ProjectsShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp),
    )
