# Building Chord Swarm

What the game does is described in the [main README](../README.md). This folder is the Android project.

You need JDK 21 and the Android SDK. Point the build at the SDK with `ANDROID_HOME`, or with `sdk.dir=...` in `local.properties`.

    ./gradlew :app:testDebugUnitTest     # rules, content, coaching, and simulated players from 3 to 38 wpm
    ./gradlew :app:assembleRelease       # app/build/outputs/apk/release/app-release.apk

Install it on your phone with:

    adb -s <phone serial> install -r app/build/outputs/apk/release/app-release.apk

With several devices connected, avoid Gradle's `installDebug`: it installs on all of them. The release build is signed with
your own debug key, so it will not install over the published app or over a build from another machine. Uninstall that one
first, which also deletes its progress.

Published builds are signed by passing `-Psigning=/path/to/signing.properties`, a file with `storeFile`, `storePassword`,
`keyAlias` and `keyPassword`. Keep that file and the key out of the repository.

## Layout

`LayoutData.kt` is generated from `../build_layout.py`, the script that writes the Twiddler config, so the two cannot
drift apart. After changing the layout:

    python3 -B tools/export_layout.py

## Code

`core/` is plain Kotlin with no Android in it: layout, levels, word list, coaching, mastery and the game engine.
`ui/` draws it with Compose. `GameModel.kt` joins them and `MainActivity.kt` reads the keyboard.

`Engine.BURST_MS` is how close together letters must arrive to count as one word chord. If your word chords are marked as
spelled out, raise it.
