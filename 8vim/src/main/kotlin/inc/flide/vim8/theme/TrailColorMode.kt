package inc.flide.vim8.theme

/** How the finger trail on the circle is colored. Stored by name in the preferences. */
enum class TrailColorMode(val label: String) {
    RANDOM("Default"),
    ACCENT("Accent"),
    CUSTOM("Custom color")
}
