package inc.flide.vim8.ime.ui

import android.content.ClipData
import android.content.ClipboardManager as SystemClipboardManager
import android.content.Intent
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import inc.flide.vim8.R
import inc.flide.vim8.Vim8ImeService
import inc.flide.vim8.app.MainActivity
import inc.flide.vim8.appPreferenceModel
import inc.flide.vim8.datastore.model.observeAsState
import inc.flide.vim8.ime.layout.EmbeddedLayout
import inc.flide.vim8.ime.layout.GestureEntry
import inc.flide.vim8.ime.layout.GestureOutput
import inc.flide.vim8.ime.layout.GestureStep
import inc.flide.vim8.ime.layout.embeddedLayoutCodes
import inc.flide.vim8.ime.layout.gestureGuide
import inc.flide.vim8.ime.layout.models.CustomKeycode
import inc.flide.vim8.ime.layout.toGestureSteps
import inc.flide.vim8.lib.android.CrashReporter
import inc.flide.vim8.lib.android.launchActivity
import inc.flide.vim8.lib.compose.stringRes
import inc.flide.vim8.lib.compose.verticalScroll
import inc.flide.vim8.theme.Palettes
import inc.flide.vim8.theme.ThemeMode
import inc.flide.vim8.theme.darkColorPalette
import inc.flide.vim8.theme.lightColorPalette

/** Whether the keyboard currently shows the quick settings instead of the input layout. */
object QuickSettings {
    enum class Page { MAIN, LANGUAGE, THEMES, GESTURES }

    var isOpen by mutableStateOf(false)
    var page by mutableStateOf(Page.MAIN)

    fun open() {
        page = Page.MAIN
        isOpen = true
    }

    fun close() {
        isOpen = false
    }
}

/**
 * A small settings menu shown inside the keyboard itself, so the most important options
 * are reachable without opening the settings app.
 */
@Composable
fun QuickSettingsLayout() {
    val context = LocalContext.current
    val page = QuickSettings.page

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (page != QuickSettings.Page.MAIN) {
                IconButton(onClick = { QuickSettings.page = QuickSettings.Page.MAIN }) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringRes(R.string.quick_settings__back)
                    )
                }
            }
            Text(
                text = stringRes(
                    when (page) {
                        QuickSettings.Page.MAIN -> R.string.quick_settings__title
                        QuickSettings.Page.LANGUAGE -> R.string.quick_settings__layout
                        QuickSettings.Page.THEMES -> R.string.quick_settings__themes
                        QuickSettings.Page.GESTURES -> R.string.quick_settings__gestures
                    }
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (page == QuickSettings.Page.MAIN) 12.dp else 0.dp)
            )
            if (page == QuickSettings.Page.MAIN) {
                TextButton(onClick = {
                    QuickSettings.close()
                    context.launchActivity(MainActivity::class) {
                        it.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                }) {
                    Text(stringRes(R.string.quick_settings__all_settings))
                }
            }
            IconButton(onClick = { QuickSettings.close() }) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringRes(R.string.quick_settings__close)
                )
            }
        }
        HorizontalDivider()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll()
        ) {
            when (page) {
                QuickSettings.Page.MAIN -> MainPage()
                QuickSettings.Page.LANGUAGE -> LanguagePage()
                QuickSettings.Page.THEMES -> ThemesPage()
                QuickSettings.Page.GESTURES -> GesturesPage()
            }
        }
    }
}

@Composable
private fun ColumnScope.MainPage() {
    val context = LocalContext.current
    val prefs by appPreferenceModel()
    val currentLayout by prefs.layout.current.observeAsState()
    val currentTheme by prefs.theme.mode.observeAsState()
    val crashReporter = remember(context) { CrashReporter.of(context) }
    var crashReport by remember { mutableStateOf(crashReporter.lastCrash()) }
    val copiedMessage = stringRes(R.string.quick_settings__crash__copied)

    crashReport?.let { report ->
        ListItem(
            modifier = Modifier.clickable(role = Role.Button) {
                context.getSystemService<SystemClipboardManager>()
                    ?.setPrimaryClip(ClipData.newPlainText("Octavim crash", report))
                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
            },
            headlineContent = { Text(stringRes(R.string.quick_settings__crash__copy)) },
            supportingContent = { Text(stringRes(R.string.quick_settings__crash__copy_summary)) }
        )
        ListItem(
            modifier = Modifier.clickable(role = Role.Button) {
                crashReporter.clear()
                crashReport = null
            },
            headlineContent = { Text(stringRes(R.string.quick_settings__crash__delete)) }
        )
        HorizontalDivider()
    }
    NavigationItem(
        title = stringRes(R.string.quick_settings__layout),
        summary = currentLayout.defaultName(context),
        page = QuickSettings.Page.LANGUAGE
    )
    NavigationItem(
        title = stringRes(R.string.quick_settings__themes),
        summary = currentTheme.label,
        page = QuickSettings.Page.THEMES
    )
    NavigationItem(
        title = stringRes(R.string.quick_settings__gestures),
        summary = stringRes(R.string.quick_settings__gestures__summary),
        page = QuickSettings.Page.GESTURES
    )
}

@Composable
private fun NavigationItem(title: String, summary: String, page: QuickSettings.Page) {
    ListItem(
        modifier = Modifier.clickable(role = Role.Button) { QuickSettings.page = page },
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        trailingContent = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    )
}

@Composable
private fun ColumnScope.LanguagePage() {
    val context = LocalContext.current
    val prefs by appPreferenceModel()
    val currentLayout by prefs.layout.current.observeAsState()
    val layouts = remember(context) {
        embeddedLayoutCodes()
            .map { EmbeddedLayout(it) }
            .map { it to it.defaultName(context) }
            .sortedBy { it.second }
    }

    for ((layout, name) in layouts) {
        ListItem(
            modifier = Modifier.clickable(role = Role.RadioButton) {
                prefs.layout.current.set(layout)
                QuickSettings.close()
            },
            leadingContent = {
                RadioButton(selected = currentLayout == layout, onClick = null)
            },
            headlineContent = { Text(name) }
        )
    }
}

/** Themes that can be picked directly; custom colors need the color pickers of the settings app. */
private val quickThemes = ThemeMode.entries.filter { it != ThemeMode.CUSTOM }

@Composable
private fun ColumnScope.ThemesPage() {
    val context = LocalContext.current
    val prefs by appPreferenceModel()
    val currentTheme by prefs.theme.mode.observeAsState()
    val systemIsDark = isSystemInDarkTheme()

    for (mode in quickThemes) {
        val scheme = remember(mode, systemIsDark) {
            Palettes.of(mode)?.colorScheme() ?: when (mode.isDark ?: systemIsDark) {
                true -> darkColorPalette(context)
                false -> lightColorPalette(context)
            }
        }
        ListItem(
            modifier = Modifier.clickable(role = Role.RadioButton) {
                prefs.theme.mode.set(mode)
            },
            leadingContent = {
                RadioButton(selected = currentTheme == mode, onClick = null)
            },
            headlineContent = { Text(mode.label) },
            trailingContent = { ThemeSwatch(scheme) }
        )
    }
}

@Composable
private fun ThemeSwatch(scheme: ColorScheme) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (color in listOf(scheme.surface, scheme.onSurface, scheme.primary)) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
        }
    }
}

@Composable
private fun ColumnScope.GesturesPage() {
    val keyboardData = Vim8ImeService.keyboardData()
    val guide = remember(keyboardData) { keyboardData?.gestureGuide() } ?: return

    Text(
        text = stringRes(R.string.quick_settings__gestures__hint),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
    GestureSection(R.string.quick_settings__gestures__characters, guide.characters)
    GestureSection(R.string.quick_settings__gestures__shortcuts, guide.shortcuts)
    GestureSection(R.string.quick_settings__gestures__symbols, guide.symbols)
}

@Composable
private fun GestureSection(title: Int, entries: List<GestureEntry>) {
    if (entries.isEmpty()) return
    Text(
        text = stringRes(title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
    )
    for (entry in entries) {
        val steps = entry.movementSequence.toGestureSteps()
            .map { stepLabel(it) }
            .joinToString(" → ")
        when (val output = entry.output) {
            is GestureOutput.Key -> ListItem(
                headlineContent = { Text(keyDescription(output)) },
                supportingContent = { Text(steps) }
            )

            is GestureOutput.Text -> ListItem(
                leadingContent = {
                    Text(
                        text = textLabel(output),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.widthIn(min = 32.dp)
                    )
                },
                headlineContent = { Text(steps) }
            )
        }
    }
}

@Composable
private fun textLabel(output: GestureOutput.Text): String = when {
    output.text == " " -> stringRes(R.string.quick_settings__gestures__space)
    output.shiftedText.isNotBlank() && output.shiftedText != output.text ->
        "${output.text}  ${output.shiftedText}"

    else -> output.text
}

@Composable
private fun keyDescription(output: GestureOutput.Key): String {
    val custom = CustomKeycode.KEY_CODE_TO_STRING_CODE_MAP[output.keyCode]
    val resource = when (custom) {
        CustomKeycode.SHIFT_TOGGLE -> R.string.gesture_key__shift
        CustomKeycode.SWITCH_TO_NUMBER_KEYPAD -> R.string.gesture_key__number_pad
        CustomKeycode.SWITCH_TO_SELECTION_KEYPAD -> R.string.gesture_key__selection_pad
        CustomKeycode.SWITCH_TO_SYMBOLS_KEYPAD -> R.string.gesture_key__symbols_pad
        CustomKeycode.SWITCH_TO_CLIPPAD_KEYBOARD -> R.string.gesture_key__clipboard
        CustomKeycode.SWITCH_TO_EMOTICON_KEYBOARD -> R.string.gesture_key__emoji
        CustomKeycode.SELECTION_START -> R.string.gesture_key__select
        CustomKeycode.SELECT_ALL -> R.string.gesture_key__select_all
        CustomKeycode.HIDE_KEYBOARD -> R.string.gesture_key__hide
        CustomKeycode.CTRL_TOGGLE -> R.string.gesture_key__ctrl
        CustomKeycode.FN_TOGGLE -> R.string.gesture_key__fn
        CustomKeycode.MOVE_CURRENT_END_POINT_LEFT -> R.string.gesture_key__cursor_left
        CustomKeycode.MOVE_CURRENT_END_POINT_RIGHT -> R.string.gesture_key__cursor_right
        CustomKeycode.MOVE_CURRENT_END_POINT_UP -> R.string.gesture_key__cursor_up
        CustomKeycode.MOVE_CURRENT_END_POINT_DOWN -> R.string.gesture_key__cursor_down
        CustomKeycode.SELECT_SUGGESTION_LEFT -> R.string.gesture_key__suggestion_left
        CustomKeycode.SELECT_SUGGESTION_MIDDLE -> R.string.gesture_key__suggestion_middle
        CustomKeycode.SELECT_SUGGESTION_RIGHT -> R.string.gesture_key__suggestion_right
        else -> when (output.keyCode) {
            KeyEvent.KEYCODE_DEL -> R.string.gesture_key__backspace
            KeyEvent.KEYCODE_ENTER -> R.string.gesture_key__enter
            KeyEvent.KEYCODE_PASTE -> R.string.gesture_key__paste
            KeyEvent.KEYCODE_DPAD_UP -> R.string.gesture_key__cursor_up
            KeyEvent.KEYCODE_DPAD_DOWN -> R.string.gesture_key__cursor_down
            KeyEvent.KEYCODE_DPAD_LEFT -> R.string.gesture_key__cursor_left
            KeyEvent.KEYCODE_DPAD_RIGHT -> R.string.gesture_key__cursor_right
            else -> null
        }
    }
    return resource?.let { stringRes(it) }
        ?: custom?.name?.lowercase()?.replace('_', ' ')
        ?: "Key ${output.keyCode}"
}

@Composable
private fun stepLabel(step: GestureStep): String = stringRes(
    when (step) {
        GestureStep.CENTER -> R.string.gesture_step__center
        GestureStep.TOP -> R.string.gesture_step__top
        GestureStep.BOTTOM -> R.string.gesture_step__bottom
        GestureStep.LEFT -> R.string.gesture_step__left
        GestureStep.RIGHT -> R.string.gesture_step__right
        GestureStep.HOLD -> R.string.gesture_step__hold
        GestureStep.RELEASE -> R.string.gesture_step__release
        GestureStep.LIFT -> R.string.gesture_step__lift
    }
)
