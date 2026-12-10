package com.rafqio.projects.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import kotlin.math.max
import kotlin.math.min

/**
 * WCAG contrast for every pair a screen draws text or a control boundary
 * with, in both themes: 4.5:1 for text, 3:1 for outlines. Text and outlines
 * are checked on every surface level, because stock components pick the
 * level (a filled card or text field sits on the highest one).
 */
class ContrastTest {
    class Role(
        val name: String,
        val of: (ColorScheme) -> Color,
    )

    class Check(
        val dark: Boolean,
        val foreground: Role,
        val background: Role,
        val minimum: Double,
    ) {
        override fun toString() = "${if (dark) "dark" else "light"}: ${foreground.name} on ${background.name}"
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("checks")
    fun `every text and outline pair is readable`(check: Check) {
        val scheme = if (check.dark) DarkColors else LightColors
        val ratio = contrast(check.foreground.of(scheme), check.background.of(scheme))
        assertTrue(ratio >= check.minimum, "$check is %.2f:1, needs %.1f:1".format(ratio, check.minimum))
    }

    @Test
    fun `the selected tab pill is not the bar's own color`() {
        listOf(LightColors, DarkColors).forEach {
            assertNotEquals(it.surfaceContainer, it.secondaryContainer)
        }
    }

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val l1 = a.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    companion object {
        private const val TEXT = 4.5
        private const val BOUNDARY = 3.0

        private val surfaces =
            listOf(
                Role("background") { it.background },
                Role("surface") { it.surface },
                Role("surfaceContainerLowest") { it.surfaceContainerLowest },
                Role("surfaceContainerLow") { it.surfaceContainerLow },
                Role("surfaceContainer") { it.surfaceContainer },
                Role("surfaceContainerHigh") { it.surfaceContainerHigh },
                Role("surfaceContainerHighest") { it.surfaceContainerHighest },
            )

        private val onEverySurface =
            listOf(
                Role("onSurface") { it.onSurface } to TEXT,
                Role("onSurfaceVariant") { it.onSurfaceVariant } to TEXT,
                Role("primary") { it.primary } to TEXT,
                Role("error") { it.error } to TEXT,
                Role("outline") { it.outline } to BOUNDARY,
            )

        private val filled =
            listOf(
                Role("onPrimary") { it.onPrimary } to Role("primary") { it.primary },
                Role(
                    "onPrimaryContainer",
                ) { it.onPrimaryContainer } to Role("primaryContainer") { it.primaryContainer },
                Role("onSecondary") { it.onSecondary } to Role("secondary") { it.secondary },
                Role("onSecondaryContainer") { it.onSecondaryContainer } to
                    Role("secondaryContainer") { it.secondaryContainer },
                Role("onTertiary") { it.onTertiary } to Role("tertiary") { it.tertiary },
                Role("onTertiaryContainer") { it.onTertiaryContainer } to
                    Role("tertiaryContainer") { it.tertiaryContainer },
                Role("onError") { it.onError } to Role("error") { it.error },
                Role("onErrorContainer") { it.onErrorContainer } to Role("errorContainer") { it.errorContainer },
                Role("inverseOnSurface") { it.inverseOnSurface } to Role("inverseSurface") { it.inverseSurface },
            )

        @JvmStatic
        fun checks() =
            listOf(false, true).flatMap { dark ->
                onEverySurface.flatMap { (fg, minimum) -> surfaces.map { Check(dark, fg, it, minimum) } } +
                    filled.map { (fg, bg) -> Check(dark, fg, bg, TEXT) }
            }
    }
}
