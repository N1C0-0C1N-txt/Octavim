package inc.flide.vim8.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import inc.flide.vim8.R
import inc.flide.vim8.datastore.model.observeAsState
import inc.flide.vim8.datastore.ui.ColorPreference
import inc.flide.vim8.datastore.ui.Preference
import inc.flide.vim8.datastore.ui.PreferenceGroup
import inc.flide.vim8.datastore.ui.SwitchPreference
import inc.flide.vim8.lib.compose.Dialog
import inc.flide.vim8.lib.compose.Screen
import inc.flide.vim8.lib.compose.stringRes
import inc.flide.vim8.theme.ThemeMode
import inc.flide.vim8.theme.TrailColorMode

private val modes = ThemeMode.entries.map { it.label }

@Composable
fun ThemeScreen() = Screen {
    title = stringRes(R.string.settings__theme__title)
    previewFieldVisible = true

    content {
        val colorMode by prefs.theme.mode.observeAsState()
        val trailIsVisible by prefs.keyboard.trail.isVisible.observeAsState()
        val trailColorMode by prefs.keyboard.trail.colorMode.observeAsState()

        PreferenceGroup {
            Dialog {
                title = stringRes(R.string.settings__theme__color__mode__title)
                index = { colorMode.ordinal }
                items = { modes }
                onConfirm { prefs.theme.mode.set(ThemeMode.entries[it]) }
                Preference(
                    title = stringRes(R.string.settings__theme__color__mode__title),
                    summary = colorMode.label,
                    onClick = { show() }
                )
            }
            ColorPreference(
                prefs.keyboard.customColors.background,
                title = stringRes(R.string.settings__theme__custom__background__color__title),
                visibleIf = { colorMode == ThemeMode.CUSTOM }
            )
            ColorPreference(
                prefs.keyboard.customColors.foreground,
                title = stringRes(R.string.settings__theme__custom__foreground__color__title),
                visibleIf = { colorMode == ThemeMode.CUSTOM }
            )
        }

        PreferenceGroup {
            SwitchPreference(
                prefs.keyboard.trail.isVisible,
                title = stringRes(R.string.settings__theme__trail__is__visible__title),
                summaryOff = stringRes(
                    R.string.settings__theme__trail__is__visible__summary__off
                ),
                summaryOn = stringRes(
                    R.string.settings__theme__trail__is__visible__summary__on
                )
            )
            Dialog {
                title = stringRes(R.string.settings__theme__trail__color_mode__title)
                index = { trailColorMode.ordinal }
                items = { TrailColorMode.entries.map { it.label } }
                onConfirm { prefs.keyboard.trail.colorMode.set(TrailColorMode.entries[it]) }
                Preference(
                    title = stringRes(R.string.settings__theme__trail__color_mode__title),
                    summary = trailColorMode.label,
                    onClick = { show() },
                    visibleIf = { trailIsVisible }
                )
            }
            ColorPreference(
                prefs.keyboard.trail.color,
                title = stringRes(R.string.settings__theme__trail__color__title),
                visibleIf = { trailIsVisible && trailColorMode == TrailColorMode.CUSTOM }
            )
        }
    }
}
