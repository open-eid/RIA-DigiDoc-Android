// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName", "FunctionName")

package ee.ria.DigiDoc.ui.theme

import android.app.Activity
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.RippleDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import ee.ria.DigiDoc.ui.theme.Dimensions.MCornerRadius
import ee.ria.DigiDoc.ui.theme.Dimensions.MSCornerRadius

val buttonRoundedCornerShape = RoundedCornerShape(MSCornerRadius)
val buttonRoundCornerShape = RoundedCornerShape(MCornerRadius)

private val DarkColorScheme =
    darkColorScheme(
        primary = DarkPrimary,
        primaryContainer = DarkPrimaryContainer,
        secondary = DarkSecondaryContainer,
        secondaryContainer = DarkSecondaryContainer,
        error = DarkError,
        errorContainer = DarkErrorContainer,
        onPrimary = DarkOnPrimary,
        onPrimaryContainer = DarkOnPrimaryContainer,
        onSecondary = DarkOnSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        onError = DarkOnError,
        onErrorContainer = DarkOnErrorContainer,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        surface = DarkSurface,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerLowest = DarkSurfaceContainerLowest,
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = DarkSurfaceContainerHighest,
        surfaceVariant = DarkSurfaceVariant,
        onSurface = DarkOnSurface,
        onSurfaceVariant = DarkOnSurfaceVariant,
        inversePrimary = DarkInversePrimary,
        inverseSurface = DarkInverseSurface,
        inverseOnSurface = DarkInverseOnSurface,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = LightPrimary,
        primaryContainer = LightPrimaryContainer,
        secondary = LightSecondaryContainer,
        secondaryContainer = LightSecondaryContainer,
        error = LightError,
        errorContainer = LightErrorContainer,
        onPrimary = LightOnPrimary,
        onPrimaryContainer = LightOnPrimaryContainer,
        onSecondary = LightOnSecondaryContainer,
        onSecondaryContainer = LightOnSecondaryContainer,
        onError = LightOnError,
        onErrorContainer = LightOnErrorContainer,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        surface = LightSurface,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerLowest = LightSurfaceContainerLowest,
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        surfaceContainerHighest = LightSurfaceContainerHighest,
        surfaceVariant = LightSurfaceVariant,
        onSurface = LightOnSurface,
        onSurfaceVariant = LightOnSurfaceVariant,
        inversePrimary = LightInversePrimary,
        inverseSurface = LightInverseSurface,
        inverseOnSurface = LightInverseOnSurface,
    )

private val DarkExtendedColors =
    ExtendedColorScheme(
        success = DarkSuccess,
        successContainer = DarkSuccessContainer,
        onSuccess = DarkOnSuccess,
        onSuccessContainer = DarkOnSuccessContainer,
        warning = DarkWarning,
        warningContainer = DarkWarningContainer,
        onWarning = DarkOnWarning,
        onWarningContainer = DarkOnWarningContainer,
    )

private val LightExtendedColors =
    ExtendedColorScheme(
        success = LightSuccess,
        successContainer = LightSuccessContainer,
        onSuccess = LightOnSuccess,
        onSuccessContainer = LightOnSuccessContainer,
        warning = LightWarning,
        warningContainer = LightWarningContainer,
        onWarning = LightOnWarning,
        onWarningContainer = LightOnWarningContainer,
    )

val LocalExtendedColorScheme =
    staticCompositionLocalOf<ExtendedColorScheme> {
        error("No ExtendedColorScheme provided")
    }

val MaterialTheme.extendedColorScheme: ExtendedColorScheme
    @Composable get() = LocalExtendedColorScheme.current

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RIADigiDocTheme(
    darkTheme: Boolean? = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val accessibilityFocusColor =
        if (isSystemInDarkTheme()) {
            LightColorScheme.primary
        } else {
            DarkColorScheme.primary
        }

    val useDarkTheme = darkTheme ?: isSystemInDarkTheme()
    val colorScheme =
        when {
            dynamicColor -> {
                val context = LocalContext.current
                if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            useDarkTheme -> DarkColorScheme
            else -> LightColorScheme
        }
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val color = colorScheme.surface.toArgb()
            window.decorView.setOnApplyWindowInsetsListener { view, windowInsets ->
                view.setBackgroundColor(color)
                windowInsets
            }
            darkTheme?.let { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !it }
        }
    }

    CompositionLocalProvider(LocalExtendedColorScheme provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = getTypography(),
            content = {
                AccessibilityFocusProvider(
                    focusColor = accessibilityFocusColor,
                    content = content,
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccessibilityFocusProvider(
    focusColor: Color,
    content: @Composable () -> Unit,
) {
    val outerRingColor = MaterialTheme.colorScheme.onSurface
    val innerRingColor = MaterialTheme.colorScheme.surface
    CompositionLocalProvider(
        LocalIndication provides
            remember(innerRingColor, outerRingColor) {
                FocusRingIndication(
                    innerColor = innerRingColor,
                    outerColor = outerRingColor,
                )
            },
        LocalRippleConfiguration provides
            RippleConfiguration(
                focus =
                    RippleConfiguration.Focus.InsetRing(
                        outerStrokeColor = outerRingColor,
                        innerStrokeColor = innerRingColor,
                    ),
                color = focusColor,
            ),
        LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration,
        content = content,
    )
}
