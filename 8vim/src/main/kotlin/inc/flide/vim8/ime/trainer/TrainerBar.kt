package inc.flide.vim8.ime.trainer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import inc.flide.vim8.R
import inc.flide.vim8.ime.layout.GestureOutput
import inc.flide.vim8.ime.layout.toGestureSteps
import inc.flide.vim8.ime.ui.keyDescription
import inc.flide.vim8.ime.ui.stepLabel
import inc.flide.vim8.ime.ui.textLabel
import inc.flide.vim8.lib.compose.stringRes

private val BAR_HEIGHT = 40.dp

/** Shown instead of the suggestions while practicing: the task, feedback and the controls. */
@Composable
fun TrainerBar() {
    val task = Trainer.task ?: return
    val step = Trainer.step ?: return
    val result = Trainer.lastResult

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (task.isWord) {
            Text(
                text = wordLabel(task.label, Trainer.progress),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1
            )
        } else {
            Text(
                text = outputLabel(step.output),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 32.dp, max = 140.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            val (feedback, color) = when (result) {
                is TrainerResult.Wrong -> stringRes(
                    R.string.trainer__wrong,
                    "actual" to outputLabel(result.actual)
                ) to MaterialTheme.colorScheme.error

                TrainerResult.Correct -> stringRes(
                    R.string.trainer__correct,
                    "streak" to Trainer.streak
                ) to MaterialTheme.colorScheme.tertiary

                TrainerResult.Progress, null -> if (Trainer.showHint) {
                    step.movementSequence.toGestureSteps()
                        .map { stepLabel(it) }
                        .joinToString(" → ") to LocalContentColor.current
                } else {
                    stringRes(R.string.trainer__no_hint) to LocalContentColor.current
                }
            }
            Text(
                text = feedback,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringRes(
                    R.string.trainer__score,
                    "correct" to Trainer.correct,
                    "wrong" to Trainer.wrong
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        IconButton(onClick = { Trainer.showHint = !Trainer.showHint }) {
            Icon(
                Icons.Default.Info,
                contentDescription = stringRes(R.string.trainer__hint),
                tint = if (Trainer.showHint) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        IconButton(onClick = { Trainer.skip() }) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringRes(R.string.trainer__skip)
            )
        }
        IconButton(onClick = { Trainer.stop() }) {
            Icon(Icons.Default.Close, contentDescription = stringRes(R.string.trainer__stop))
        }
    }
}

@Composable
internal fun outputLabel(output: GestureOutput): String = when (output) {
    is GestureOutput.Key -> keyDescription(output)
    is GestureOutput.Text -> if (output.text == " ") textLabel(output) else output.text
}

/** The word with its done letters dimmed and the next letter highlighted. */
@Composable
private fun wordLabel(word: String, progress: Int): AnnotatedString {
    val done = MaterialTheme.colorScheme.tertiary
    val next = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        withStyle(SpanStyle(color = done)) { append(word.take(progress)) }
        if (progress < word.length) {
            withStyle(
                SpanStyle(
                    color = next,
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline
                )
            ) { append(word[progress]) }
            append(word.drop(progress + 1))
        }
    }
}
