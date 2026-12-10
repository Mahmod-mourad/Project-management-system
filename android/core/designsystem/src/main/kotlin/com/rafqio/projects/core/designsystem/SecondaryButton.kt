package com.rafqio.projects.core.designsystem

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor

/**
 * The button that is not the screen's main action. Material's outlined button
 * is gray text in a faint gray edge, which here reads as switched off.
 */
@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val edge = if (enabled) colors.outline else colors.outlineVariant
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
        border = ButtonDefaults.outlinedButtonBorder(enabled).copy(brush = SolidColor(edge)),
        content = content,
    )
}
