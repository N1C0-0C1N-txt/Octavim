# Octavim

A gesture keyboard for Android, inspired by [8pen](https://www.youtube.com/watch?v=q3OuCR0EpGo) and Vim.
Octavim is a renewed version of [8VIM](https://github.com/8VIM/8VIM).

## How it works

The keyboard is a circle in the middle with four areas around it: top, bottom, left and right.
You type a letter by drawing one stroke: start in the circle, move out into an area, go around the
circle into the neighbouring areas and come back to the middle. Which letter you get depends on
where you leave the circle and how far you go around it.

Tapping an area works like a key:

| Area   | Tap                    |
| ------ | ---------------------- |
| Right  | Backspace              |
| Bottom | Enter                  |
| Top    | Shift / Caps Lock      |
| Left   | Number pad             |

## What's new compared to 8VIM

- **Quick settings inside the keyboard**: the gear in the sidebar opens a small menu right in
  the keyboard. Pick the keyboard language there without leaving the app you're typing in.
- **Gesture guide**: the quick settings list all gestures of the selected layout, e.g. umlauts
  and other extra characters, shortcuts like paste or cursor movement, and the built-in emojis.
- **Crash reports**: if the app crashes, the quick settings offer to copy the crash report so it
  can be shared in an issue.
- **Works with Android 15+**: the keyboard no longer overlaps the system navigation bar.
- Own app ID (`io.github.n1c0_0c1n_txt.octavim`), so it can be installed next to 8VIM.

## Installing

Signed APKs are published as [GitHub releases](https://github.com/N1C0-0C1N-txt/Octavim/releases).
The easiest way to install and update is [Obtainium](https://obtainium.imranr.dev/): add the URL
`https://github.com/N1C0-0C1N-txt/Octavim` as a new app. Then enable Octavim as a keyboard; the app guides
you through the setup.

## Building

Requirements: JDK 17 or newer and the Android SDK with platform 36.

```bash
./gradlew :8vim:assembleDebug        # APK in 8vim/build/outputs/apk/debug/
./gradlew :8vim:testDebugUnitTest    # unit tests
./gradlew ktlintCheck                # code style
```

## Credits and license

Octavim is based on [8VIM](https://github.com/8VIM/8VIM) by flide and its contributors, which
itself was started as a clone of the discontinued 8pen keyboard.

Licensed under the [Apache License 2.0](LICENSE), like 8VIM.
