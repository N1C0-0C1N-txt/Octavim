package inc.flide.vim8.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

private fun contrast(a: Color, b: Color): Double {
    val l1 = maxOf(a.luminance(), b.luminance()) + 0.05
    val l2 = minOf(a.luminance(), b.luminance()) + 0.05
    return (l1 / l2).toDouble()
}

class PalettesSpec : FunSpec({
    val namedThemes = listOf(ThemeMode.TOKYO_NIGHT, ThemeMode.GRUVBOX, ThemeMode.NORD)

    test("every named theme has a dark palette") {
        namedThemes.forEach { mode ->
            Palettes.of(mode).shouldNotBeNull()
            mode.isDark shouldBe true
        }
    }

    test("built-in modes have no fixed palette") {
        listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.CUSTOM).forEach {
            Palettes.of(it).shouldBeNull()
        }
    }

    test("text is readable on the keyboard background (WCAG AA)") {
        namedThemes.mapNotNull { Palettes.of(it) }.forEach { palette ->
            contrast(palette.foreground, palette.surface) shouldBeGreaterThanOrEqual 4.5
            contrast(palette.primary, palette.surface) shouldBeGreaterThanOrEqual 3.0
        }
    }

    test("the color scheme uses the palette for the keyboard colors") {
        val scheme = Palettes.nord.colorScheme()
        scheme.surface shouldBe Palettes.nord.surface
        scheme.onSurface shouldBe Palettes.nord.foreground
        scheme.primary shouldBe Palettes.nord.primary
    }

    test("theme labels are unique and stored names are stable") {
        ThemeMode.entries.map { it.label }.toSet().size shouldBe ThemeMode.entries.size
        ThemeMode.valueOf("TOKYO_NIGHT") shouldBe ThemeMode.TOKYO_NIGHT
    }
})
