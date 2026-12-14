package inc.flide.vim8.ime.ui

import android.content.ClipData
import android.content.ClipboardManager as SystemClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import inc.flide.vim8.R
import inc.flide.vim8.app.MainActivity
import inc.flide.vim8.appPreferenceModel
import inc.flide.vim8.datastore.model.observeAsState
import inc.flide.vim8.ime.layout.EmbeddedLayout
import inc.flide.vim8.ime.layout.embeddedLayoutCodes
import inc.flide.vim8.lib.android.CrashReporter
import inc.flide.vim8.lib.android.launchActivity
import inc.flide.vim8.lib.compose.stringRes
import inc.flide.vim8.lib.compose.verticalScroll

/** Whether the keyboard currently shows the quick settings instead of the input layout. */
object QuickSettings {
    var isOpen by mutableStateOf(false)
}

/**
 * A small settings menu shown inside the keyboard itself, so the most important options
 * are reachable without opening the settings app.
 */
@Composable
fun QuickSettingsLayout() {
    val context = LocalContext.current
    val prefs by appPreferenceModel()
    val currentLayout by prefs.layout.current.observeAsState()
    val crashReporter = remember(context) { CrashReporter.of(context) }
    var crashReport by remember { mutableStateOf(crashReporter.lastCrash()) }
    val layouts = remember(context) {
        embeddedLayoutCodes()
            .map { EmbeddedLayout(it) }
            .map { it to it.defaultName(context) }
            .sortedBy { it.second }
    }
    val copiedMessage = stringRes(R.string.quick_settings__crash__copied)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringRes(R.string.quick_settings__title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                QuickSettings.isOpen = false
                context.launchActivity(MainActivity::class) {
                    it.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }) {
                Text(stringRes(R.string.quick_settings__all_settings))
            }
            IconButton(onClick = { QuickSettings.isOpen = false }) {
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
            crashReport?.let { report ->
                ListItem(
                    modifier = Modifier.clickable(role = Role.Button) {
                        context.getSystemService<SystemClipboardManager>()
                            ?.setPrimaryClip(ClipData.newPlainText("Octavim crash", report))
                        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                    },
                    headlineContent = {
                        Text(stringRes(R.string.quick_settings__crash__copy))
                    },
                    supportingContent = {
                        Text(stringRes(R.string.quick_settings__crash__copy_summary))
                    }
                )
                ListItem(
                    modifier = Modifier.clickable(role = Role.Button) {
                        crashReporter.clear()
                        crashReport = null
                    },
                    headlineContent = {
                        Text(stringRes(R.string.quick_settings__crash__delete))
                    }
                )
                HorizontalDivider()
            }
            Text(
                text = stringRes(R.string.quick_settings__layout),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
            )
            for ((layout, name) in layouts) {
                ListItem(
                    modifier = Modifier.clickable(role = Role.RadioButton) {
                        prefs.layout.current.set(layout)
                        QuickSettings.isOpen = false
                    },
                    leadingContent = {
                        RadioButton(selected = currentLayout == layout, onClick = null)
                    },
                    headlineContent = { Text(name) }
                )
            }
        }
    }
}
