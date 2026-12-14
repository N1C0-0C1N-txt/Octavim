package inc.flide.vim8.theme

/** Stored by name in the preferences, so new entries can be added anywhere. */
enum class ThemeMode(val label: String, val isDark: Boolean? = null) {
    SYSTEM("System"),
    LIGHT("Bright", isDark = false),
    DARK("Dark", isDark = true),
    CUSTOM("Custom"),
    TOKYO_NIGHT("Tokyo Night", isDark = true),
    GRUVBOX("Gruvbox", isDark = true),
    NORD("Nord", isDark = true)
}
