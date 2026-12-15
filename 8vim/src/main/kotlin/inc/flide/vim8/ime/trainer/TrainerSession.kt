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
enum class TrainerCategory { EMOJIS, CHARACTERS, SHORTCUTS, WORDS }

/**
 * Something to draw: a single gesture, or a word made of one gesture per letter.
 * [label] is the word; it is empty for single gestures, which are shown by their output.
 */
data class TrainerTask(val label: String, val steps: List<GestureEntry>) {
    constructor(entry: GestureEntry) : this("", listOf(entry))

    val isWord: Boolean get() = label.isNotEmpty()
}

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
 * The tasks of a category. Single gestures come one per output with its shortest movement;
 * [words] are only used for [TrainerCategory.WORDS] and kept when every letter can be drawn.
 */
fun KeyboardData.trainerTasks(
    category: TrainerCategory,
    words: List<String> = emptyList()
): List<TrainerTask> = when (category) {
    TrainerCategory.WORDS -> wordTasks(words)
    else -> gestures(category).map { TrainerTask(it) }
}

private fun KeyboardData.wordTasks(words: List<String>): List<TrainerTask> {
    val letters = (gestures(TrainerCategory.CHARACTERS) + gestures(null))
        .groupBy { (it.output as GestureOutput.Text).text }
        .mapValues { (_, entries) -> entries.minBy { it.movementSequence.size } }
    return words
        .map { it.trim().lowercase() }
        .filter { it.length > 1 }
        .distinct()
        .mapNotNull { word ->
            val steps = word.map { letters[it.toString()] ?: return@mapNotNull null }
            TrainerTask(word, steps)
        }
}

/**
 * Gestures that need a long press or the Fn mode are left out, the trainer cannot check them
 * reliably. A null category means the letters of the default layer.
 */
private fun KeyboardData.gestures(category: TrainerCategory?): List<GestureEntry> = actionMap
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

private fun KeyboardAction.matches(category: TrainerCategory?): Boolean {
    val isText = keyboardActionType == KeyboardActionType.INPUT_TEXT && text.isNotBlank()
    return when (category) {
        TrainerCategory.EMOJIS -> isText && layer == LayerLevel.HIDDEN
        TrainerCategory.CHARACTERS -> isText && layer in extraLayers
        TrainerCategory.SHORTCUTS -> keyboardActionType == KeyboardActionType.INPUT_KEY
        TrainerCategory.WORDS, null -> isText && layer == LayerLevel.FIRST
    }
}

/** Texts are compared by their unshifted form, keys by their code. */
private fun GestureOutput.key(): Any = when (this) {
    is GestureOutput.Text -> text
    is GestureOutput.Key -> keyCode
}

fun GestureOutput.sameAs(other: GestureOutput): Boolean = key() == other.key()

sealed interface TrainerResult {
    /** The whole task is done. */
    data object Correct : TrainerResult

    /** A letter of a word is right, the word goes on. */
    data object Progress : TrainerResult
    data class Wrong(val actual: GestureOutput) : TrainerResult
}

/**
 * One round of practice. Tasks come in shuffled rounds; a missed task comes back a few tasks
 * later until it was done right, so the difficult gestures are repeated more often.
 */
class TrainerSession(
    val tasks: List<TrainerTask>,
    private val random: Random = Random.Default
) {
    private val queue = ArrayDeque<TrainerTask>()

    var current: TrainerTask? = null
        private set

    /** How many steps of the current task are done. */
    var progress = 0
        private set

    /** The gesture to draw next. */
    val step: GestureEntry? get() = current?.steps?.getOrNull(progress)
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
        val step = step ?: return TrainerResult.Wrong(output)
        return if (step.output.sameAs(output)) {
            progress++
            if (progress < task.steps.size) return TrainerResult.Progress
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
        progress = 0
        currentMissed = false
    }

    private fun refill(previous: TrainerTask?) {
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
