package dev.parcelview.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme()
private val DarkColors = darkColorScheme()
private val ParcelViewTypography = Typography()

/**
 * Root theme for ParcelView. Every screen is rendered inside it (see `App` in composeApp).
 * Colors and typography are Material 3 defaults for now; customize them here.
 */
@Composable
fun ParcelViewTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ParcelViewTypography,
        content = content,
    )
}
