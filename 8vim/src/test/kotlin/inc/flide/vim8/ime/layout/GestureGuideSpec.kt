package inc.flide.vim8.ime.layout

import inc.flide.vim8.ime.layout.models.CustomKeycode
import inc.flide.vim8.ime.layout.models.FingerPosition.BOTTOM
import inc.flide.vim8.ime.layout.models.FingerPosition.INSIDE_CIRCLE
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
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.io.File

private fun text(text: String, layer: LayerLevel, shifted: String = "") = KeyboardAction(
    KeyboardActionType.INPUT_TEXT,
    text,
    shifted,
    0,
    0,
    layer
)

private fun key(keyCode: Int) = KeyboardAction(
    KeyboardActionType.INPUT_KEY,
    "",
    "",
    keyCode,
    0,
    LayerLevel.HIDDEN
)

class GestureGuideSpec : FunSpec({
    test("German layout lists the umlauts with their quick gesture") {
        val keyboardData = File("src/main/res/raw/de.yaml").inputStream().use {
            YamlParser().readKeyboardData(it).shouldBeRight()
        }

        val guide = keyboardData.gestureGuide()

        guide.characters.map { (it.output as GestureOutput.Text).text } shouldContainExactly
            listOf("ß", "ä", "ö", "ü", "€")
        guide.characters.first { (it.output as GestureOutput.Text).text == "ä" }
            .movementSequence shouldBe listOf(INSIDE_CIRCLE, RIGHT, TOP, RIGHT, INSIDE_CIRCLE)
        guide.shortcuts.shouldBeEmpty()
    }

    test("letters of the default layer are not listed") {
        val keyboardData = KeyboardData(
            actionMap = mapOf(
                listOf(INSIDE_CIRCLE, RIGHT, TOP, INSIDE_CIRCLE) to text("a", LayerLevel.FIRST)
            )
        )

        keyboardData.gestureGuide() shouldBe GestureGuide(emptyList(), emptyList(), emptyList())
    }

    test("extra layer characters keep only their shortest gesture") {
        val long = listOf(BOTTOM, INSIDE_CIRCLE, BOTTOM, INSIDE_CIRCLE, RIGHT, TOP, INSIDE_CIRCLE)
        val quick = listOf(INSIDE_CIRCLE, RIGHT, TOP, RIGHT, INSIDE_CIRCLE)
        val keyboardData = KeyboardData(
            actionMap = mapOf(
                long to text("ä", LayerLevel.SECOND, "Ä"),
                quick to text("ä", LayerLevel.SECOND, "Ä")
            )
        )

        keyboardData.gestureGuide().characters shouldContainExactly listOf(
            GestureEntry(GestureOutput.Text("ä", "Ä"), quick)
        )
    }

    test("symbols and shortcuts come from the special layers") {
        val backspace = key(-100)
        val keyboardData = KeyboardData(
            actionMap = mapOf(
                listOf(INSIDE_CIRCLE, NO_TOUCH) to text(" ", LayerLevel.HIDDEN),
                listOf(RIGHT, NO_TOUCH) to backspace,
                listOf(RIGHT, LONG_PRESS) to backspace,
                listOf(TOP, NO_TOUCH) to key(CustomKeycode.SHIFT_TOGGLE.keyCode)
            )
        )

        val guide = keyboardData.gestureGuide()

        guide.symbols shouldContainExactly listOf(
            GestureEntry(GestureOutput.Text(" ", ""), listOf(INSIDE_CIRCLE, NO_TOUCH))
        )
        guide.shortcuts shouldContainExactly listOf(
            GestureEntry(GestureOutput.Key(-100), listOf(RIGHT, LONG_PRESS)),
            GestureEntry(GestureOutput.Key(-100), listOf(RIGHT, NO_TOUCH)),
            GestureEntry(
                GestureOutput.Key(CustomKeycode.SHIFT_TOGGLE.keyCode),
                listOf(TOP, NO_TOUCH)
            )
        )
    }

    test("gesture steps drop the leading start marker and show later lifts") {
        listOf(NO_TOUCH, INSIDE_CIRCLE, TOP, NO_TOUCH).toGestureSteps() shouldBe
            listOf(GestureStep.CENTER, GestureStep.TOP, GestureStep.LIFT)
        listOf(RIGHT, LONG_PRESS).toGestureSteps() shouldContain GestureStep.HOLD
    }
})
