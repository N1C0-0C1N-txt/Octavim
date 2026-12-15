package inc.flide.vim8.ime.trainer

import inc.flide.vim8.ime.layout.GestureEntry
import inc.flide.vim8.ime.layout.GestureOutput
import inc.flide.vim8.ime.layout.models.FingerPosition.BOTTOM
import inc.flide.vim8.ime.layout.models.FingerPosition.INSIDE_CIRCLE
import inc.flide.vim8.ime.layout.models.FingerPosition.LEFT
import inc.flide.vim8.ime.layout.models.FingerPosition.LONG_PRESS
import inc.flide.vim8.ime.layout.models.FingerPosition.NO_TOUCH
import inc.flide.vim8.ime.layout.models.FingerPosition.RIGHT
import inc.flide.vim8.ime.layout.models.FingerPosition.TOP
import inc.flide.vim8.ime.layout.models.KeyboardAction
import inc.flide.vim8.ime.layout.models.KeyboardActionType
import inc.flide.vim8.ime.layout.models.KeyboardData
import inc.flide.vim8.ime.layout.models.LayerLevel
import inc.flide.vim8.ime.layout.parsers.yaml.YamlParser
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.io.File
import kotlin.random.Random

private fun text(text: String, layer: LayerLevel, shifted: String = "") = KeyboardAction(
    KeyboardActionType.INPUT_TEXT,
    text,
    shifted,
    0,
    0,
    layer
)

private fun key(keyCode: Int, layer: LayerLevel = LayerLevel.HIDDEN) = KeyboardAction(
    KeyboardActionType.INPUT_KEY,
    "",
    "",
    keyCode,
    0,
    layer
)

private val smile = listOf(NO_TOUCH, LEFT, BOTTOM, RIGHT, NO_TOUCH)
private val wink = listOf(NO_TOUCH, LEFT, BOTTOM, RIGHT, BOTTOM, NO_TOUCH)
private val umlaut = listOf(INSIDE_CIRCLE, RIGHT, TOP, RIGHT, INSIDE_CIRCLE)

private val keyboardData = KeyboardData(
    actionMap = mapOf(
        smile to text("😊", LayerLevel.HIDDEN, "😁"),
        wink to text("😉", LayerLevel.HIDDEN),
        listOf(INSIDE_CIRCLE, NO_TOUCH) to text(" ", LayerLevel.HIDDEN),
        umlaut to text("ä", LayerLevel.SECOND, "Ä"),
        listOf(BOTTOM, INSIDE_CIRCLE, BOTTOM, INSIDE_CIRCLE, RIGHT, TOP, INSIDE_CIRCLE) to
            text("ä", LayerLevel.SECOND, "Ä"),
        listOf(INSIDE_CIRCLE, RIGHT, INSIDE_CIRCLE) to text("a", LayerLevel.FIRST, "A"),
        listOf(RIGHT, NO_TOUCH) to key(67),
        listOf(RIGHT, LONG_PRESS) to key(67),
        listOf(LEFT, LONG_PRESS) to key(-1),
        listOf(TOP, INSIDE_CIRCLE, NO_TOUCH) to key(-2, LayerLevel.FUNCTIONS)
    )
)

class TrainerSessionSpec : FunSpec({
    test("categories hold the matching gestures with their shortest movement") {
        keyboardData.trainerTasks(TrainerCategory.EMOJIS) shouldContainExactly listOf(
            TrainerTask(GestureEntry(GestureOutput.Text("😊", "😁"), smile)),
            TrainerTask(GestureEntry(GestureOutput.Text("😉", ""), wink))
        )
        keyboardData.trainerTasks(TrainerCategory.CHARACTERS) shouldContainExactly listOf(
            TrainerTask(GestureEntry(GestureOutput.Text("ä", "Ä"), umlaut))
        )
    }

    test("words are made of the letters and special characters of the layout") {
        val tasks = keyboardData.trainerTasks(
            TrainerCategory.WORDS,
            listOf("aä", "Aa", "aa", "ab", "a", " ")
        )

        tasks.map { it.label } shouldContainExactly listOf("aä", "aa")
        tasks.first().steps.map { it.movementSequence } shouldContainExactly
            listOf(listOf(INSIDE_CIRCLE, RIGHT, INSIDE_CIRCLE), umlaut)
        tasks.first().isWord shouldBe true
    }

    test("a word is done letter by letter") {
        val session = TrainerSession(keyboardData.trainerTasks(TrainerCategory.WORDS, listOf("aä")))

        session.submit(GestureOutput.Text("a", "")) shouldBe TrainerResult.Progress
        session.progress shouldBe 1
        session.step!!.output shouldBe GestureOutput.Text("ä", "Ä")
        session.submit(GestureOutput.Text("a", "")).shouldBeInstanceOf<TrainerResult.Wrong>()
        session.progress shouldBe 1
        session.submit(GestureOutput.Text("ä", "")) shouldBe TrainerResult.Correct

        session.correct shouldBe 1
        session.wrong shouldBe 1
        session.progress shouldBe 0
    }

    test("word lists ignore frequencies, comments and empty lines") {
        parseWords(listOf("the,200", "", "# note", " haus ")) shouldContainExactly
            listOf("the", "haus")
    }

    test("the German words can be typed with the German layout") {
        val layout = File("src/main/res/raw/de.yaml").inputStream().use {
            YamlParser().readKeyboardData(it).shouldBeRight()
        }
        val words = parseWords(File("src/main/assets/trainer_words/de.txt").readLines())

        val tasks = layout.trainerTasks(TrainerCategory.WORDS, words)

        tasks.map { it.label } shouldContainExactlyInAnyOrder words.distinct()
    }

    test("shortcuts leave out long presses and the Fn layer") {
        keyboardData.trainerTasks(TrainerCategory.SHORTCUTS) shouldContainExactly listOf(
            TrainerTask(GestureEntry(GestureOutput.Key(67), listOf(RIGHT, NO_TOUCH)))
        )
    }

    test("the built-in emojis can be practiced") {
        val common = File("src/main/res/raw/special_core_gestures.yaml").inputStream().use {
            YamlParser().readKeyboardData(it).shouldBeRight()
        }

        val emojis = common.trainerTasks(TrainerCategory.EMOJIS)

        emojis.shouldNotBeEmpty()
        emojis.map { (it.steps.single().output as GestureOutput.Text).text } shouldContain "😊"
    }

    test("a correct gesture counts and moves on, shift does not matter") {
        val session = TrainerSession(keyboardData.trainerTasks(TrainerCategory.EMOJIS))
        val task = session.current!!

        val output = task.steps.single().output as GestureOutput.Text
        session.submit(GestureOutput.Text(output.text, "x")) shouldBe
            TrainerResult.Correct

        session.correct shouldBe 1
        session.streak shouldBe 1
        session.current shouldBe keyboardData.trainerTasks(TrainerCategory.EMOJIS)
            .first { it != task }
    }

    test("a wrong gesture keeps the task and resets the streak") {
        val session = TrainerSession(keyboardData.trainerTasks(TrainerCategory.EMOJIS))
        val task = session.current!!

        session.submit(GestureOutput.Key(67)).shouldBeInstanceOf<TrainerResult.Wrong>()

        session.current shouldBe task
        session.wrong shouldBe 1
        session.streak shouldBe 0
        session.currentMissed shouldBe true
    }

    test("a missed task comes back after a few others") {
        val tasks = (1..10).map {
            TrainerTask(
                GestureEntry(GestureOutput.Text("$it", ""), listOf(INSIDE_CIRCLE, NO_TOUCH))
            )
        }
        val session = TrainerSession(tasks, Random(1))
        val missed = session.current!!
        session.submit(GestureOutput.Key(0))
        session.submit(missed.steps.single().output)

        val next = (1..TrainerSession.REPEAT_AFTER + 1).map {
            session.current!!.also { session.submit(it.steps.single().output) }
        }

        next shouldContain missed
    }

    test("every task is asked once per round") {
        val tasks = keyboardData.trainerTasks(TrainerCategory.EMOJIS) +
            keyboardData.trainerTasks(TrainerCategory.CHARACTERS)
        val session = TrainerSession(tasks, Random(7))

        val asked = tasks.map { session.current!!.also { session.skip() } }

        asked shouldContainExactlyInAnyOrder tasks
    }

    test("the path of a gesture leaves out start, lift and long press markers") {
        listOf(NO_TOUCH, LEFT, BOTTOM, NO_TOUCH).drawablePositions() shouldBe listOf(LEFT, BOTTOM)
        listOf(RIGHT, LONG_PRESS).drawablePositions() shouldBe listOf(RIGHT)
    }
})
