package inc.flide.vim8.ime.layout

import inc.flide.vim8.ime.layout.models.FingerPosition
import inc.flide.vim8.ime.layout.models.KeyboardActionType
import inc.flide.vim8.ime.layout.models.KeyboardData
import inc.flide.vim8.ime.layout.models.LayerLevel
import inc.flide.vim8.ime.layout.models.MovementSequence

/** What a gesture produces: a text (with its shifted variant) or a key/command. */
sealed interface GestureOutput {
    data class Text(val text: String, val shiftedText: String) : GestureOutput
    data class Key(val keyCode: Int) : GestureOutput
}

data class GestureEntry(val output: GestureOutput, val movementSequence: MovementSequence)

/**
 * The gestures of a layout grouped for display:
 * - [characters]: characters on the extra layers (e.g. umlauts), with their shortest gesture
 * - [symbols]: built-in texts outside the regular layers (emojis, brackets, space)
 * - [shortcuts]: commands like backspace, enter, paste, cursor movement
 */
data class GestureGuide(
    val characters: List<GestureEntry>,
    val symbols: List<GestureEntry>,
    val shortcuts: List<GestureEntry>
)

private val extraLayers = setOf(
    LayerLevel.SECOND,
    LayerLevel.THIRD,
    LayerLevel.FOURTH,
    LayerLevel.FIFTH,
    LayerLevel.SIXTH
)
private val specialLayers = setOf(LayerLevel.HIDDEN, LayerLevel.FUNCTIONS)

fun KeyboardData.gestureGuide(): GestureGuide {
    val entries = actionMap
        .filterKeys { it.isNotEmpty() }
        .map { (sequence, action) ->
            val output = when (action.keyboardActionType) {
                KeyboardActionType.INPUT_TEXT -> GestureOutput.Text(
                    action.text,
                    action.capsLockText
                )
                KeyboardActionType.INPUT_KEY -> GestureOutput.Key(action.keyEventCode)
            }
            Triple(action.layer, output, sequence)
        }

    val characters = entries
        .filter { (layer, output) -> layer in extraLayers && output is GestureOutput.Text }
        .groupBy { (_, output) -> output }
        .map { (output, variants) ->
            val (layer, _, sequence) = variants.minWith(shortestSequence)
            layer to GestureEntry(output, sequence)
        }
        .sortedWith(compareBy({ it.first }, { (it.second.output as GestureOutput.Text).text }))
        .map { it.second }

    val symbols = entries
        .filter { (layer, output) -> layer in specialLayers && output is GestureOutput.Text }
        .groupBy { (_, output) -> output }
        .map { (output, variants) ->
            GestureEntry(
                output,
                variants.minWith(shortestSequence).third
            )
        }
        .sortedWith(compareBy({ it.movementSequence.size }, { it.movementSequence.toString() }))

    val shortcuts = entries
        .filter { (_, output) -> output is GestureOutput.Key }
        .map { (_, output, sequence) -> GestureEntry(output, sequence) }
        .distinct()
        .sortedWith(
            compareBy(
                { (it.output as GestureOutput.Key).keyCode },
                { it.movementSequence.size },
                { it.movementSequence.toString() }
            )
        )

    return GestureGuide(characters, symbols, shortcuts)
}

private val shortestSequence =
    compareBy<Triple<LayerLevel, GestureOutput, MovementSequence>>(
        { it.third.size },
        { it.third.toString() }
    )

/** A step of a gesture as shown to the user. */
enum class GestureStep { CENTER, TOP, BOTTOM, LEFT, RIGHT, HOLD, RELEASE, LIFT }

/**
 * Turns a movement sequence into readable steps. A leading [FingerPosition.NO_TOUCH] only
 * marks the start of a gesture and is dropped; any later one means lifting the finger.
 */
fun MovementSequence.toGestureSteps(): List<GestureStep> = dropWhile {
    it == FingerPosition.NO_TOUCH
}
    .map {
        when (it) {
            FingerPosition.INSIDE_CIRCLE -> GestureStep.CENTER
            FingerPosition.TOP -> GestureStep.TOP
            FingerPosition.BOTTOM -> GestureStep.BOTTOM
            FingerPosition.LEFT -> GestureStep.LEFT
            FingerPosition.RIGHT -> GestureStep.RIGHT
            FingerPosition.LONG_PRESS -> GestureStep.HOLD
            FingerPosition.LONG_PRESS_END -> GestureStep.RELEASE
            FingerPosition.NO_TOUCH -> GestureStep.LIFT
        }
    }
