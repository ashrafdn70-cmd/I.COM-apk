package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.local.AccentOption
import com.example.data.local.BackgroundThemeOption

data class IcomPalette(
    val background: Color,
    val sidebarBackground: Color,
    val secondaryBackground: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val isLight: Boolean
)

val LocalIcomPalette = staticCompositionLocalOf {
    IcomPalette(
        background = IcomBlack,
        sidebarBackground = IcomSidebarDark,
        secondaryBackground = IcomSecondaryDark,
        surface = IcomSurfaceDark,
        surfaceElevated = IcomComposerDark,
        border = IcomBorderDark,
        textPrimary = Color.White,
        textMuted = IcomMutedText,
        accent = IcomPurple,
        onAccent = Color.White,
        isLight = false
    )
}

@Composable
fun IcomTheme(
    accentOption: AccentOption = AccentOption.PURPLE,
    backgroundOption: BackgroundThemeOption = BackgroundThemeOption.DEFAULT_BLACK,
    content: @Composable () -> Unit
) {
    val accentColor = when (accentOption) {
        AccentOption.PURPLE -> IcomPurple
        AccentOption.RED -> IcomRed
        AccentOption.ORANGE -> IcomOrange
        AccentOption.GREEN -> IcomGreen
        AccentOption.BLUE -> IcomElectricBlue
        AccentOption.WHITE -> if (backgroundOption == BackgroundThemeOption.WHITE) Color(0xFF18181B) else Color.White
        AccentOption.YELLOW -> IcomYellow
    }
    val onAccentColor = when {
        accentOption == AccentOption.WHITE && backgroundOption != BackgroundThemeOption.WHITE -> Color.Black
        accentOption == AccentOption.YELLOW -> Color.Black
        else -> Color.White
    }

    val palette = when (backgroundOption) {
        BackgroundThemeOption.DEFAULT_BLACK -> IcomPalette(
            background = IcomBlack,
            sidebarBackground = IcomSidebarDark,
            secondaryBackground = IcomSecondaryDark,
            surface = IcomSurfaceDark,
            surfaceElevated = IcomComposerDark,
            border = IcomBorderDark,
            textPrimary = Color.White,
            textMuted = IcomMutedText,
            accent = accentColor,
            onAccent = onAccentColor,
            isLight = false
        )
        BackgroundThemeOption.SPACE_NAVY -> IcomPalette(
            background = IcomSpaceNavy,
            sidebarBackground = IcomSpaceSidebar,
            secondaryBackground = IcomSpaceSidebar,
            surface = IcomSpaceSurface,
            surfaceElevated = Color(0xFF111936),
            border = IcomSpaceBorder,
            textPrimary = Color(0xFFF8FAFC),
            textMuted = Color(0xFF94A3B8),
            accent = accentColor,
            onAccent = onAccentColor,
            isLight = false
        )
        BackgroundThemeOption.WHITE -> IcomPalette(
            background = IcomLightBg,
            sidebarBackground = IcomLightSidebar,
            secondaryBackground = IcomLightSidebar,
            surface = IcomLightSurface,
            surfaceElevated = Color(0xFFF9FAFB),
            border = IcomLightBorder,
            textPrimary = Color(0xFF111827),
            textMuted = Color(0xFF4B5563),
            accent = accentColor,
            onAccent = onAccentColor,
            isLight = true
        )
    }

    val materialScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border
        )
    }

    CompositionLocalProvider(LocalIcomPalette provides palette) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = Typography,
            content = content
        )
    }
}
