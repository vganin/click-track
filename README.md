<div align="center">

<img alt="Click Track logo" src=".github/logo.png" width="128">

# Click Track

**A metronome that follows your song**

[![Android Check](https://github.com/vganin/click-track/actions/workflows/android-check.yml/badge.svg)](https://github.com/vganin/click-track/actions/workflows/android-check.yml)
[![iOS Check](https://github.com/vganin/click-track/actions/workflows/ios-check.yml/badge.svg)](https://github.com/vganin/click-track/actions/workflows/ios-check.yml)
[![Coverage](https://vganin.github.io/click-track/coverage-badge.svg)](https://vganin.github.io/click-track/)

<a href="https://play.google.com/store/apps/details?id=com.vsevolodganin.clicktrack&utm_source=github.com"><img alt="Get it on Google Play" src=".github/google-play-badge.svg" width="260" align="middle"></a>
<a href="https://apps.apple.com/app/id6840671907"><img alt="Download on the App Store" src=".github/app-store-badge.svg" width="230" align="middle"></a>

</div>

Songs change tempo, and most metronomes don't. In Click Track you split a song into sections, called cues, and give each one its own tempo, time signature and length. Press play, and the click changes where the music does.

Click Track runs on Android and iOS. It's free and open source, with no ads and no account.

## Screenshots

<p align="center">
    <img alt="Player showing the current section, its tempo and the next section" src=".github/screenshots/play.webp" width="24%">
    <img alt="Editor with a list of sections, each with its own tempo and time signature" src=".github/screenshots/edit.webp" width="24%">
    <img alt="Metronome with accented and muted beats" src=".github/screenshots/metronome.webp" width="24%">
    <img alt="Training from 100 to 160 BPM in steps" src=".github/screenshots/training.webp" width="24%">
</p>
<p align="center">
    <img alt="A click track exported as an audio file" src=".github/screenshots/export.webp" width="24%">
    <img alt="Polyrhythm of 3 against 2" src=".github/screenshots/polyrhythms.webp" width="24%">
    <img alt="Sound Library with built-in and custom sounds" src=".github/screenshots/sounds.webp" width="24%">
    <img alt="List of click tracks" src=".github/screenshots/list.webp" width="24%">
</p>

## Features

- **Click track editor:** set the length of each cue in bars, beats or time, reorder and duplicate cues, shift all tempos at once, and undo any change.
- **Player:** see the current cue and how many bars are left before the next one, jump to any cue or bar, loop the whole track, and hear a count-in before it starts.
- **Audio export:** save a click track as an M4A file to share or import into recording software.
- **Metronome:** 1 to 999 BPM with tap tempo, subdivisions, and an accent or mute on any beat.
- **Training:** speed up or slow down step by step, and save the result as a click track.
- **Polyrhythms:** play 3 against 2, or anything up to 32 against 32.
- **Sounds:** beep, claves, cowbell and drum kit, or your own audio files.
- **Background playback:** control the click from the notification or system player on Android, and from the Lock Screen on iOS.
- **Light and dark themes**, in English and Russian.

## Building

Click Track is built with Kotlin Multiplatform and Compose Multiplatform. Both apps share almost all of their code, including the UI. You need JDK 21, and Xcode 27 for iOS.

| Task | How |
| --- | --- |
| Build the Android debug APK | `./gradlew :android-app:assembleDebug` |
| Build the iOS app | Open `ios-app/ClickTrack.xcodeproj` in Xcode and run the `ClickTrack` scheme |
| Run the Android checks | `./gradlew :checkAndroid` |
| Run the iOS checks | `./gradlew :checkIos` |
| Check the code style | `./gradlew ktlintCheck` |

[CLAUDE.md](CLAUDE.md) describes the architecture, tests and deployment in detail. [docs/release.md](docs/release.md) is the checklist for a public release.

## License

Click Track is distributed under the terms of the Apache License 2.0. See the [license](LICENSE) for more information.
