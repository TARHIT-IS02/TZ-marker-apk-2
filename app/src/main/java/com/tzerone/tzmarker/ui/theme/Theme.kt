package com.tzerone.tzmarker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object StudioTheme {
    val palette: StudioPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalStudioPalette.current
}

@Composable
fun TzMarkerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useBanglaFont: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkStudioPalette else LightStudioPalette
    val materialScheme = if (darkTheme) DarkMaterialColorScheme else LightMaterialColorScheme
    val typography = createStudioTypography(useBanglaFont = useBanglaFont)

    CompositionLocalProvider(
        LocalStudioPalette provides palette,
        LocalMonoFontFamily provides JetBrainsMonoFontFamily,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = StudioShapes,
            content = content,
        )
    }
}
