package inc.flide.vim8.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/** A fixed color theme: background, text and accent colors of a known editor theme. */
data class Palette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val foreground: Color,
    val foregroundMuted: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val outline: Color
) {
    fun colorScheme(): ColorScheme = darkColorScheme(
        primary = primary,
        onPrimary = background,
        primaryContainer = surfaceVariant,
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = background,
        secondaryContainer = surfaceVariant,
        onSecondaryContainer = foreground,
        tertiary = tertiary,
        onTertiary = background,
        background = background,
        onBackground = foreground,
        surface = surface,
        onSurface = foreground,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = foregroundMuted,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = surfaceVariant,
        surfaceContainerHighest = surfaceVariant,
        surfaceContainerLow = surface,
        surfaceContainerLowest = background,
        inverseSurface = foreground,
        inverseOnSurface = background,
        outline = outline,
        outlineVariant = outline
    )
}

object Palettes {
    // https://github.com/folke/tokyonight.nvim (night)
    val tokyoNight = Palette(
        background = Color(0xFF16161E),
        surface = Color(0xFF1A1B26),
        surfaceVariant = Color(0xFF292E42),
        foreground = Color(0xFFC0CAF5),
        foregroundMuted = Color(0xFFA9B1D6),
        primary = Color(0xFF7AA2F7),
        secondary = Color(0xFFBB9AF7),
        tertiary = Color(0xFF9ECE6A),
        outline = Color(0xFF414868)
    )

    // https://github.com/morhetz/gruvbox (dark)
    val gruvbox = Palette(
        background = Color(0xFF1D2021),
        surface = Color(0xFF282828),
        surfaceVariant = Color(0xFF3C3836),
        foreground = Color(0xFFEBDBB2),
        foregroundMuted = Color(0xFFD5C4A1),
        primary = Color(0xFFFABD2F),
        secondary = Color(0xFF8EC07C),
        tertiary = Color(0xFFFE8019),
        outline = Color(0xFF504945)
    )

    // https://www.nordtheme.com
    val nord = Palette(
        background = Color(0xFF242933),
        surface = Color(0xFF2E3440),
        surfaceVariant = Color(0xFF3B4252),
        foreground = Color(0xFFECEFF4),
        foregroundMuted = Color(0xFFD8DEE9),
        primary = Color(0xFF88C0D0),
        secondary = Color(0xFF81A1C1),
        tertiary = Color(0xFFA3BE8C),
        outline = Color(0xFF4C566A)
    )

    fun of(mode: ThemeMode): Palette? = when (mode) {
        ThemeMode.TOKYO_NIGHT -> tokyoNight
        ThemeMode.GRUVBOX -> gruvbox
        ThemeMode.NORD -> nord
        else -> null
    }
}
