package inc.flide.vim8.ime.trainer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import inc.flide.vim8.ime.layout.GestureEntry
import inc.flide.vim8.ime.layout.models.KeyboardAction
import inc.flide.vim8.ime.layout.models.KeyboardData

/**
 * The practice mode of the keyboard. While it is active, gestures on the circle are checked
 * against the current task instead of being typed into the app.
 */
object Trainer {
    var isActive by mutableStateOf(false)
        private set
    var category by mutableStateOf(TrainerCategory.EMOJIS)
        private set
    var showHint by mutableStateOf(true)

    /** The task to do now; read together with [revision] so the UI follows every change. */
    var task by mutableStateOf<GestureEntry?>(null)
        private set
    var lastResult by mutableStateOf<TrainerResult?>(null)
        private set
    var correct by mutableIntStateOf(0)
        private set
    var wrong by mutableIntStateOf(0)
        private set
    var streak by mutableIntStateOf(0)
        private set

    /** Counts every attempt, so the UI can restart its feedback animation. */
    var revision by mutableIntStateOf(0)
        private set

    private var session: TrainerSession? = null

    fun start(keyboardData: KeyboardData, category: TrainerCategory): Boolean {
        val tasks = keyboardData.trainerTasks(category)
        if (tasks.isEmpty()) return false
        this.category = category
        session = TrainerSession(tasks)
        lastResult = null
        isActive = true
        update()
        return true
    }

    fun stop() {
        isActive = false
        session = null
        task = null
        lastResult = null
    }

    /** Checks a gesture made on the circle. Returns true when the trainer consumed it. */
    fun onAction(action: KeyboardAction): Boolean {
        val session = session ?: return false
        if (!isActive) return false
        lastResult = session.submit(action.toGestureOutput())
        update()
        return true
    }

    fun skip() {
        val session = session ?: return
        session.skip()
        lastResult = null
        update()
    }

    private fun update() {
        val session = session ?: return
        task = session.current
        correct = session.correct
        wrong = session.wrong
        streak = session.streak
        revision++
    }
}
