package inc.flide.vim8.ime.trainer

import inc.flide.vim8.ime.layout.GestureEntry
import inc.flide.vim8.ime.layout.GestureOutput
import inc.flide.vim8.ime.layout.models.FingerPosition
import inc.flide.vim8.ime.layout.models.KeyboardAction
import inc.flide.vim8.ime.layout.models.KeyboardActionType
import inc.flide.vim8.ime.layout.models.KeyboardData
import inc.flide.vim8.ime.layout.models.LayerLevel
import inc.flide.vim8.ime.layout.models.MovementSequence
import kotlin.random.Random

/** What can be practiced; each category is a set of gestures of the current layout. */
enum class TrainerCategory { EMOJIS, CHARACTERS, SHORTCUTS, LETTERS }

private val extraLayers = setOf(
    LayerLevel.SECOND,
    LayerLevel.THIRD,
    LayerLevel.FOURTH,
    LayerLevel.FIFTH,
    LayerLevel.SIXTH
)

private val longPress = setOf(FingerPosition.LONG_PRESS, FingerPosition.LONG_PRESS_END)

/** The output of an action, as compared by the trainer. Shift does not matter. */
fun KeyboardAction.toGestureOutput(): GestureOutput = when (keyboardActionType) {
    KeyboardActionType.INPUT_TEXT -> GestureOutput.Text(text, capsLockText)
    KeyboardActionType.INPUT_KEY -> GestureOutput.Key(keyEventCode)
}

/**
 * The gestures of a category, one per output with its shortest gesture. Gestures that need a
 * long press or the Fn mode are left out, the trainer cannot check them reliably.
 */
fun KeyboardData.trainerTasks(category: TrainerCategory): List<GestureEntry> = actionMap
    .asSequence()
    .filter { (sequence, action) ->
        sequence.isNotEmpty() &&
            sequence.none { it in longPress } &&
            action.layer != LayerLevel.FUNCTIONS &&
            action.matches(category)
    }
    .groupBy({ it.value.toGestureOutput().key() }, { it })
    .map { (_, variants) ->
        val (sequence, action) = variants.minWith(
            compareBy({ it.key.size }, { it.key.toString() })
        )
        GestureEntry(action.toGestureOutput(), sequence)
    }
    .sortedWith(compareBy({ it.movementSequence.size }, { it.movementSequence.toString() }))

private fun KeyboardAction.matches(category: TrainerCategory): Boolean {
    val isText = keyboardActionType == KeyboardActionType.INPUT_TEXT && text.isNotBlank()
    return when (category) {
        TrainerCategory.EMOJIS -> isText && layer == LayerLevel.HIDDEN
        TrainerCategory.CHARACTERS -> isText && layer in extraLayers
        TrainerCategory.LETTERS -> isText && layer == LayerLevel.FIRST
        TrainerCategory.SHORTCUTS -> keyboardActionType == KeyboardActionType.INPUT_KEY
    }
}

/** Texts are compared by their unshifted form, keys by their code. */
private fun GestureOutput.key(): Any = when (this) {
    is GestureOutput.Text -> text
    is GestureOutput.Key -> keyCode
}

fun GestureOutput.sameAs(other: GestureOutput): Boolean = key() == other.key()

sealed interface TrainerResult {
    data object Correct : TrainerResult
    data class Wrong(val actual: GestureOutput) : TrainerResult
}

/**
 * One round of practice. Tasks come in shuffled rounds; a missed task comes back a few tasks
 * later until it was done right, so the difficult gestures are repeated more often.
 */
class TrainerSession(
    val tasks: List<GestureEntry>,
    private val random: Random = Random.Default
) {
    private val queue = ArrayDeque<GestureEntry>()

    var current: GestureEntry? = null
        private set
    var correct = 0
        private set
    var wrong = 0
        private set
    var streak = 0
        private set

    /** Whether the current task was already missed once. */
    var currentMissed = false
        private set

    init {
        next()
    }

    fun submit(output: GestureOutput): TrainerResult {
        val task = current ?: return TrainerResult.Wrong(output)
        return if (task.output.sameAs(output)) {
            correct++
            streak++
            next()
            TrainerResult.Correct
        } else {
            wrong++
            streak = 0
            if (!currentMissed) {
                currentMissed = true
                // Practice it again soon, once it was done right.
                if (queue.size < REPEAT_AFTER) refill(task)
                queue.add(minOf(REPEAT_AFTER, queue.size), task)
            }
            TrainerResult.Wrong(output)
        }
    }

    fun skip() {
        streak = 0
        next()
    }

    private fun next() {
        val previous = current
        if (queue.isEmpty()) refill(previous)
        current = queue.removeFirstOrNull()
        currentMissed = false
    }

    private fun refill(previous: GestureEntry?) {
        val round = tasks.shuffled(random).toMutableList()
        // Do not ask the same thing twice in a row across rounds.
        if (round.size > 1 && round.first() == previous) {
            round.add(round.removeAt(0))
        }
        queue.addAll(round)
    }

    companion object {
        const val REPEAT_AFTER = 3
    }
}

/** The movement of a gesture without the markers for its start and end. */
fun MovementSequence.drawablePositions(): List<FingerPosition> =
    filter { it != FingerPosition.NO_TOUCH && it !in longPress }
