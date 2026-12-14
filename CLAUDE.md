# Octavim

Octavim ist eine Erneuerung von [8VIM](https://github.com/8VIM/8VIM): eine Android-Tastatur (IME) mit
radialer Gesteneingabe nach dem Vorbild von 8pen, erweitert um Vim-artige Editierfunktionen.
App-Name „Octavim“, Paket-ID `io.github.n1c0_0c1n_txt.octavim`. Der Quellcode liegt noch im Paket `inc.flide.vim8`
(Namespace), weitgehend unverändert aus 8VIM.

## Technik

- Kotlin, Gradle (Kotlin DSL), Version Catalog in `gradle/libs.versions.toml` (einzige Quelle für Versionen)
- Gradle 9.4.0, AGP 9.1.0, Kotlin 2.5.0, KSP 2.3.15, Java 17 als Ziel (aktuelle Werte immer im Version Catalog)
- `compileSdk` 36, `targetSdk` 35, `minSdk` 24
- UI komplett in **Jetpack Compose** – sowohl die App/Einstellungen als auch die Tastatur selbst
- **Arrow** (`Either`, `Option`, Optics via KSP) für Fehlerbehandlung und Layout-Daten; `@optics` auf
  `KeyboardData` nicht entfernen
- **Jackson** (YAML, CBOR) für Layouts. Hinweis aus dem Upstream: Jackson ab 2.19 nutzt Java-11-APIs, die
  unter `minSdk` 26 fehlen können – bei Updates auf einem Gerät mit Android < 8 testen
- Keine DI-Bibliothek: App-weite Dienste sind `lazy`-Properties in `VIM8Application.kt`
  (`keyboardManager`, `clipboardManager`, `themeManager`, `suggestionsManager`, `textReplacementManager`, …)

## Code-Struktur (`8vim/src/main/kotlin/inc/flide/vim8/`)

| Pfad | Inhalt |
|------|--------|
| `Vim8ImeService.kt` | Der `InputMethodService`; wählt je nach `ImeUiMode` das Compose-Layout |
| `VIM8Application.kt` | Application-Klasse, lazy Singletons |
| `AppPrefs.kt` | Alle Einstellungen (eigenes `PreferenceModel` in `datastore/`, mit Migrationen) |
| `ime/keyboard/xpad/` | Das 8pen-Kreisfeld: `XpadLayout`, `KeyboardController`, Gestenerkennung (`gestures/GlideGesture.kt`) |
| `ime/keyboard/view/` | Compose-Layouts: Haupttastatur, Zahlen, Auswahl, Symbole, Vorschlagsleiste |
| `ime/keyboard/text/` | `KeyboardManager` (Texteingabe-Pipeline, ruft Textersetzung auf), Tastaturzustand |
| `ime/layout/` | Laden der Layouts: YAML → `KeyboardData`, CBOR-Cache, Modelle (`FingerPosition`, `LayerLevel`, …) |
| `ime/input/` | Shift-Zustand, Haptik/Ton, Event-Dispatch |
| `ime/editor/` | `EditorInstance` (Zugriff auf das Eingabefeld) |
| `ime/nlp/` | Wortvorschläge (`SuggestionsManager`, `WordFrequencyRepository/Database`) |
| `ime/text/` | Automatische Textersetzung (`TextReplacementManager`) |
| `ime/clipboard/`, `ime/theme/`, `ime/ui/` | Zwischenablage, Themes, Floating/Layout-Modi |
| `app/` | Einstellungs-App (`MainActivity`, `Routes.kt`, `settings/`, `setup/`) |
| `lib/` | Hilfsfunktionen (Android, Compose, Geometrie, Backup) |

Ressourcen: Tastaturlayouts je Sprache als `8vim/src/main/res/raw/<sprache>.yaml`, gemeinsame Gesten in
`d_pad_actions.yaml`, `sector_circle_buttons.yaml`, `special_core_gestures.yaml`.
Schema für Layout-Dateien: `8vim/src/main/resources/schema.json`.

## Funktionsprinzip

Der Finger wandert vom Mittelkreis durch die Sektoren (TOP/LEFT/BOTTOM/RIGHT) und zurück; die Folge von
`FingerPosition`en (MovementSequence) wird in `KeyboardData` auf eine `KeyboardAction` abgebildet.
Es gibt die Ebenen FIRST–SIXTH plus HIDDEN. Layouts werden aus YAML gelesen, mit den gemeinsamen Gesten
zusammengeführt und als CBOR gecacht.

## Bauen und Testen

Voraussetzung: JDK 17+ und ein Android-SDK mit Platform 36 (`local.properties` mit `sdk.dir=...`, ist gitignored).
Die Locale muss UTF-8 sein (z. B. `export LC_ALL=C.UTF-8`), sonst scheitert das Schreiben der Testberichte an
Testnamen mit Sonderzeichen.

```bash
./gradlew :8vim:assembleDebug          # Debug-APK
./gradlew :8vim:testDebugUnitTest      # Unit-Tests (Kotest + JUnit 5 + MockK)
./gradlew ktlintCheck                  # Formatprüfung (ktlintFormat zum Korrigieren)
./gradlew :8vim:lintDebug              # Android Lint
```

Nach einem Wechsel der Kotlin- oder Compose-Version und vor dem Weitergeben einer APK immer mit
`./gradlew :8vim:clean :8vim:assembleDebug` neu bauen. Inkrementelle Builds können sonst Klassen aus
verschiedenen Compiler-Versionen mischen (Absturz `NoSuchFieldError: $stable` zur Laufzeit).

Release-Builds laufen durch R8. R8 kann Kotlin-Metadaten neuerer Kotlin-Versionen nicht umschreiben (Warnung
„Metadata version … maximum supported …“); Klassen, die in Metadaten der Layout-Modelle vorkommen (z. B.
`arrow.core.Option`), müssen daher in `8vim/proguard-rules.pro` ihre Namen behalten, sonst stürzt die Tastatur
beim Laden der Layouts ab. Release-APK nach Abhängigkeits-Updates immer auf dem Gerät testen.

Build-Varianten: `debug` (Suffix `.debug`), `rc` (`.rc`), `release`. Release-Signatur über die
Umgebungsvariablen `VIM8_BUILD_KEYSTORE_FILE`, `VIM8_BUILD_KEYSTORE_PASSWORD`, `VIM8_BUILD_KEY_ALIAS`,
`VIM8_BUILD_KEY_PASSWORD`.

## Release

Workflows: `.github/workflows/ci.yaml` (Build, Tests, ktlint, Lint) und `release.yaml`. Release: Version in
`8vim/version.properties` erhöhen, nach `main` bringen, dann im Actions-Tab „Release“ → „Run workflow“ auf `main`
starten (legt den Tag `v<MAJOR>.<MINOR>.<PATCH>` selbst an) oder den Tag pushen. Der Workflow
prüft Tag gegen Version, baut die signierte APK und legt ein GitHub-Release mit `octavim-<version>.apk` an
(Installation/Updates über Obtainium). Der Signaturschlüssel liegt nur in den Repo-Secrets
`OCTAVIM_KEYSTORE_BASE64`, `OCTAVIM_KEYSTORE_PASSWORD`, `OCTAVIM_KEY_ALIAS`, `OCTAVIM_KEY_PASSWORD` –
niemals Keystore oder Passwörter committen. versionCode muss bei jedem Release steigen.

## Konventionen

- Tests liegen in `8vim/src/test/kotlin/...` und heißen `*Spec.kt` (Kotest); neue Logik bekommt Tests
- Einstellungsschlüssel nach dem Muster `prefs_<gruppe>_<untergruppe>_<name>`
- Fehlerbehandlung mit Arrow `Either` statt Exceptions für Kontrollfluss
- Formatierung per ktlint, `.editorconfig` beachten
- Versionen nur in `gradle/libs.versions.toml` ändern
