package com.flowpay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = FlowPayColors.PrimaryBlue,
    onPrimary = Color.White,
    secondary = FlowPayColors.PrimaryDarkBlue,
    background = FlowPayColors.SurfaceLight,
    surface = FlowPayColors.CardWhite,
    error = FlowPayColors.ErrorRed,
    onBackground = FlowPayColors.TextPrimary,
    onSurface = FlowPayColors.TextPrimary
)

private val DarkColorScheme = darkColorScheme(
    primary = FlowPayColors.PrimaryBlue,
    secondary = FlowPayColors.PrimaryDarkBlue,
    error = FlowPayColors.ErrorRed
)

@Composable
fun FlowPayTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = FlowPayTypography,
        content = content
    )
}
