package inc.flide.vim8

import inc.flide.vim8.datastore.model.PreferenceMigrationEntry
import inc.flide.vim8.theme.TrailColorMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe

class AppPrefsMigrationSpec : FunSpec({
    val prefs = AppPrefs()
    val migrate = AppPrefs::class.java.getDeclaredMethod(
        "migrate",
        Int::class.javaPrimitiveType,
        PreferenceMigrationEntry::class.java
    ).apply { isAccessible = true }

    fun migrate(version: Int, key: String, value: Any?): PreferenceMigrationEntry = migrate.invoke(
        prefs,
        version,
        PreferenceMigrationEntry(PreferenceMigrationEntry.Action.KEEP_AS_IS, key, value)
    ) as PreferenceMigrationEntry

    context("the random trail color switch becomes the trail color mode") {
        withData(
            nameFn = { "random=${it.first}" },
            true to TrailColorMode.RANDOM,
            false to TrailColorMode.CUSTOM,
            null to TrailColorMode.RANDOM
        ) { (random, mode) ->
            val result = migrate(9, "prefs_keyboard_trail_use_random_color", random)
            result.key shouldBe "prefs_keyboard_trail_color_mode"
            result.rawValue shouldBe mode.name
        }
    }

    test("other preferences are kept") {
        val result = migrate(9, "prefs_keyboard_trail_color", 42)
        result.action shouldBe PreferenceMigrationEntry.Action.KEEP_AS_IS
    }
})
