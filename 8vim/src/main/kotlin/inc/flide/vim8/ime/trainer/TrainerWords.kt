package inc.flide.vim8.ime.trainer

import android.content.Context
import inc.flide.vim8.ime.layout.EmbeddedLayout
import inc.flide.vim8.ime.layout.Layout

private const val WORDS_DIR = "trainer_words"
private const val FALLBACK_WORDS = "word_seed.csv"

/**
 * Common words to practice with the given layout: `assets/trainer_words/<language>.txt` when
 * there is one, otherwise the English words of the suggestions. Words with letters the layout
 * cannot type are dropped later by [trainerTasks].
 */
fun trainerWords(context: Context, layout: Layout<*>): List<String> {
    val assets = context.assets
    val language = (layout as? EmbeddedLayout)?.path
    val own = language
        ?.takeIf { "$it.txt" in assets.list(WORDS_DIR).orEmpty() }
        ?.let { assets.open("$WORDS_DIR/$it.txt").bufferedReader().readLines() }
    return parseWords(own ?: assets.open(FALLBACK_WORDS).bufferedReader().readLines())
}

/** One word per line; anything after a comma (such as a frequency) is ignored. */
fun parseWords(lines: List<String>): List<String> = lines
    .map { it.substringBefore(',').trim() }
    .filter { it.isNotEmpty() && !it.startsWith('#') }
