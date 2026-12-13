package com.memo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val MemoDarkColorScheme = darkColorScheme(
    primary = MemoColors.RedPrimary,
    onPrimary = MemoColors.White,
    primaryContainer = MemoColors.RedDark,
    onPrimaryContainer = MemoColors.White,
    secondary = MemoColors.White,
    onSecondary = MemoColors.Black,
    secondaryContainer = MemoColors.Charcoal,
    onSecondaryContainer = MemoColors.White,
    background = MemoColors.Black,
    onBackground = MemoColors.White,
    surface = MemoColors.SurfaceDark,
    onSurface = MemoColors.White,
    surfaceVariant = MemoColors.Charcoal,
    onSurfaceVariant = MemoColors.MutedText,
    outline = MemoColors.CharcoalLight,
    error = MemoColors.RedPrimary,
    onError = MemoColors.White
)

private val MemoLightColorScheme = lightColorScheme(
    primary = MemoColors.RedPrimary,
    onPrimary = MemoColors.White,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFFDE8EA),
    onPrimaryContainer = MemoColors.RedDark,
    secondary = MemoColors.Black,
    onSecondary = MemoColors.White,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFE7E7EC),
    onSecondaryContainer = MemoColors.Black,
    background = MemoColors.OffWhite,
    onBackground = MemoColors.Black,
    surface = MemoColors.White,
    onSurface = MemoColors.Black,
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE7E7EC),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF4A4A55),
    outline = androidx.compose.ui.graphics.Color(0xFFC8C8D2),
    error = MemoColors.RedPrimary,
    onError = MemoColors.White
)

@Composable
fun MemoTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MemoDarkColorScheme else MemoLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MemoTypography,
        content = content
    )
}
