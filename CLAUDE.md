# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Click Track is a metronome app built on Kotlin Multiplatform. The UI uses Compose Multiplatform and targets Android and iOS. A "click track" is a sequence of cues, and each cue has its own tempo, time signature and subdivisions. The app ships on Google Play and the App Store.

## Code style

Don't write code comments. Put knowledge worth keeping for future work in this file instead.

## Commands

You need JDK 21. Kotlin warnings are treated as errors by default (`allKotlinWarningsAsErrors` in `gradle-local.properties` or the Gradle properties can override this).

```bash
./gradlew :checkAndroid                 # CI Android check: android-app:check, multiplatform Android unit tests, screenshot tests, DB migration verification
./gradlew :checkIos                     # CI iOS check: iosSimulatorArm64Test, DB migration verification
./gradlew :android-app:assembleDebug    # Debug APK (applicationId suffix .debug)
./gradlew :android-app:bundleRelease    # Release bundle (minified; signed only if android-app/keystore.properties exists)
./gradlew :android-app:updateDebugScreenshotTestDefaultTestSuite  # Record screenshot test reference images
./gradlew :android-app:testDebugScreenshotTestDefaultTestSuite    # Compare previews against reference images

./gradlew :multiplatform:testAndroidHostTest                                   # Common and Android unit tests on the JVM
./gradlew :multiplatform:testAndroidHostTest --tests "*.PrimitiveFloatAudioDataTest"  # Single test class
./gradlew :multiplatform:iosSimulatorArm64Test

./gradlew ktlintCheck / ktlintFormat    # CI Lint check over all source sets and .kts scripts; ktlint 1.8.0, rules configured in .editorconfig (android_studio style, max line 140)
./gradlew :multiplatform:verifyCommonMainDatabaseMigration
./gradlew :koverHtmlReport              # Coverage → build/reports/kover/html
```

To build iOS: build `ios-app/ClickTrack.xcodeproj` (scheme `ClickTrack`) with Xcode. The shared code reaches iOS as the framework `ClickTrackMultiplatform` through direct integration: the "Compile Kotlin Framework" build phase runs `:multiplatform:embedAndSignAppleFrameworkForXcode`, which also copies Compose resources into the app bundle (`compose-resources`). Without them the app crashes with `MissingResourceException` on launch.

Swift packages are imported with Kotlin's SwiftPM import (Alpha, Kotlin 2.5+), declared in `swiftPMDependencies {}` in `multiplatform/build.gradle.kts`. The only one is Firebase Crashlytics; Firebase 13 and later isn't published to CocoaPods. Kotlin sees its Objective-C API under `swiftPMImport.com.vsevolodganin.clicktrack.multiplatform`, a name built from the module's Gradle `group` and name. Setting that `group` would also move the Compose `Res` class, so `packageOfResClass` keeps it at `clicktrack.multiplatform.generated.resources`. The task that generates the import's `.def` files doesn't treat `group` as an input: after changing it, delete `multiplatform/build/kotlin/swiftImportDefs`, or the targets compile against stale package names. The app links the same packages through the generated local package `ios-app/KotlinMultiplatformLinkedPackage`, which the Gradle build keeps in sync with `swiftPMDependencies`. Package versions are locked in `.swiftpm-locks/default/swiftImport/Package.resolved` for Gradle and in `ios-app/ClickTrack.xcodeproj/project.xcworkspace/xcshareddata/swiftpm/Package.resolved` for Xcode; commit both and the linked package. CI runs `xcodebuild` with `-onlyUsePackageVersionsFromResolvedFile`, so it fails instead of re-resolving when Xcode's `Package.resolved` is missing or doesn't match the package requirements. The rest of `.swiftpm-locks/default/swiftImport` is a synthetic package that the build regenerates, so it's ignored. The Kotlin framework is static, so the linked package depends on the Firebase products directly; a dynamic framework would make the tool generate an extra dylib subpackage. After changing `swiftPMDependencies`, build once with Gradle and with Xcode so both lock files update. The Xcode wiring (the Kotlin build phase, the local package reference, `ENABLE_USER_SCRIPT_SANDBOXING = NO`) comes from `XCODEPROJ_PATH=ios-app/ClickTrack.xcodeproj ./gradlew :multiplatform:integrateEmbedAndSign :multiplatform:integrateLinkagePackage`. That tool writes `project.pbxproj` without Xcode's object comments, so re-save the project (open it in Xcode, or with the `xcodeproj` Ruby gem) before committing.

CI builds iOS with Xcode 27.2 on the `xcode-27` GitHub runner image. Xcode 27 refuses deployment targets below iOS 15. `swiftPMDependencies` sets `iosMinimumDeploymentTarget` to 15.0, which the generated packages declare as their platform.

The check workflows (Android Check, iOS Check, Lint) cancel superseded runs only on pull requests. Runs on master and manual runs are grouped by `github.run_id`, so every push to master gets checked. `cancel-in-progress: false` alone wouldn't do this: a concurrency group holds at most one pending run, and a newer run replaces it.

Android Check also builds the debug APK and uploads it on every run with `upload-artifact`'s `archive: false`, so the artifact is the bare APK rather than a zip. Such an artifact takes the file's name (the `name` input is ignored), here `click-track-vX.Y.Z-debug.apk` from `archivesName`. Debug builds are signed with the committed `android-app/debug.keystore` (store and key password `android`, alias `androiddebugkey`), not the machine's `~/.android/debug.keystore`, so every CI run and every local build has the same certificate and a debug APK installs over an earlier one.

The Coverage workflow publishes the Kover HTML report to GitHub Pages on every push to master. The report and the Pages deployment are separate jobs. Right after an upload, `deploy-pages` sometimes finds no `github-pages` artifact, because the artifact list lags behind. So the deploy job retries once after 30 seconds. Re-run only the failed deploy job, not the whole workflow: each attempt of the report job uploads another `github-pages` artifact to the same run, and `deploy-pages` fails when it finds more than one.

iOS Check caches `~/.konan` and the SwiftPM cache (`~/Library/Caches/org.swift.swiftpm`). Without the Kotlin/Native cache, `linkDebugTestIosSimulatorArm64` compiles a static cache of every dependency klib, which takes about 12 minutes on the runner. Only runs on master save the caches, because GitHub's 10 GB cache quota per repository would fill up with per-PR copies; pull requests restore master's. The Kotlin/Native cache key includes the Xcode version and the hash of `gradle/libs.versions.toml`. Bump the Xcode part when CI changes Xcode (in both iOS Check and iOS Deploy).

iOS Deploy restores the same two caches but never saves them. Its keys equal iOS Check's, and a release device build doesn't produce the simulator debug caches, so a save from a deploy would leave an incomplete entry that iOS Check then hits and never replaces. Kotlin/Native uses its dependency caches only for debug binaries, so in a deploy the `~/.konan` cache mostly saves downloading the toolchain; the SwiftPM cache saves fetching Firebase.

## Module layout

- `multiplatform/` holds almost all of the code, including Android-specific code. Android's `MainActivity`, `MainApplication`, `PlayerService` and export worker live in `multiplatform/src/androidMain`.
- `android-app/` is a thin application shell. It contains only the manifest and the Gradle config (versioning, signing, Firebase plugins).
- `ios-app/` is the SwiftUI host. It calls `createApplicationComponent()` and `createMainViewController()` from `iosMain/.../Main.kt`. `AppDelegate` creates the root `ComponentContext` once, with an Essenty `ApplicationLifecycle`, so lifecycle-bound Decompose code (`doOnStart`, `subscribe(lifecycle)`) follows the app's foreground state like it does with an Android activity. The host ignores safe areas, so Compose draws edge-to-edge and handles window insets the same way as on Android.
- `build-src/` holds the convention plugins `clicktrack.multiplatform`, `clicktrack.android.application`, `clicktrack.ktlint` and `clicktrack.include-in-coverage`. SDK levels are set in `AndroidCommon` there: compile SDK 37.1, target SDK 36, min SDK 24.
- The build uses AGP 9 on Gradle 9. `multiplatform` applies the Android KMP library plugin (`com.android.kotlin.multiplatform.library`), configured in `kotlin { android { } }`. That plugin has a single variant and no build types, so the library has no `androidDebug`/`androidRelease` source sets. Debug-only Android resources (such as `shortcuts.xml`, which targets the `.debug` package) live in `android-app/src/debug`, and `ApplicationBuildConfig.isDebug` on Android reads `ApplicationInfo.FLAG_DEBUGGABLE`. `android-app` uses AGP's built-in Kotlin and the new DSL (`ApplicationExtension`).
- Dependency versions are kept in `gradle/libs.versions.toml`. The Android version code and name are kept in `gradle.properties` (`clicktrack.android.versionCode` / `versionName`). The Android Deploy workflow bumps the version code with `:incrementAndroidAppVersion`. The iOS version and build number are `MARKETING_VERSION` and `CURRENT_PROJECT_VERSION` in `ios-app/ClickTrack.xcodeproj`. The iOS Deploy workflow bumps the build number with `:incrementIosAppVersion`.

## Deployment

Both deploy workflows run manually (`workflow_dispatch`), share one concurrency group, and push a version bump commit to the branch they ran on over SSH with the private key from the `VERSION_UPDATER_DEPLOY_KEY` secret. Its public half is the `click-track-version-updater` repository deploy key with write access, and deploy keys are on the bypass list of master's branch ruleset, so the bump doesn't need a pull request. Nothing else may bypass the ruleset. Classic branch protection can't exempt a deploy key, so don't add a classic rule for master. Both deploys check the key before building, because a failed push after the upload leaves master with a build number that the store already has.

Both take an optional `version_name` input, which they pass to `:incrementAndroidAppVersion` / `:incrementIosAppVersion` as `-PversionName`. When it is empty, the committed version name is kept: `workflow_dispatch` defaults are static, so they can't show the committed version. The iOS marketing version must be at most three period-separated integers, which App Store Connect requires.

- Android Deploy uploads a signed bundle to the Google Play internal track and releases it to internal testers.
- iOS Deploy archives the app with manual signing and uploads it to App Store Connect, where it appears in TestFlight. Build settings passed to `xcodebuild` apply to every target, including the resource bundles of Swift packages, which have no development team and fail to sign. So the `ClickTrack` target's Release configuration reads its signing settings from `CLICKTRACK_CODE_SIGN_STYLE`, `CLICKTRACK_CODE_SIGN_IDENTITY` and `CLICKTRACK_PROVISIONING_PROFILE_SPECIFIER`, which default to automatic signing, and the workflow sets those instead. It commits the build number bump before building and pushes that commit after the upload, discarding anything the build changed in the working tree. If a deploy uploads a build but fails to push, set `CURRENT_PROJECT_VERSION` on master to the uploaded build number before deploying again, because App Store Connect rejects reused build numbers. It needs these secrets: `IOS_DISTRIBUTION_CERTIFICATE_P12_BASE64` and `IOS_DISTRIBUTION_CERTIFICATE_PASSWORD` (Apple Distribution certificate), `IOS_APP_STORE_PROVISIONING_PROFILE_BASE64` (App Store provisioning profile for `com.vsevolodganin.clicktrack`), and `APP_STORE_CONNECT_API_KEY_ID`, `APP_STORE_CONNECT_API_ISSUER_ID` and `APP_STORE_CONNECT_API_KEY_P8` (App Store Connect API key with the App Manager role, the `.p8` file content as is). Export options are in `ios-app/ExportOptions.plist`. Linking the release iOS framework needs the 4 GB Gradle heap set in `gradle.properties`.
- After pushing the version bump, each deploy runs `:updateAndroidReleaseDraft` or `:updateIosReleaseDraft` (root `build.gradle.kts`, logic in `build-src/src/main/kotlin/ReleaseDraft.kt`). The task creates or updates that platform's draft GitHub release (tag `android-release/vX.Y.Z` or `ios-release/vX.Y.Z`; drafts are matched by tag prefix) and replaces its asset with `click-track-vX.Y.Z.apk` or `.ipa`. The APK is the universal APK that Google Play generates from the uploaded bundle, downloaded through the Play Developer API with the `GPC_SERVICE_ACCOUNT_JSON` service account. It is signed with Play's app signing key, so it can update installs from Play and from earlier GitHub releases; an APK signed with the upload key couldn't. The IPA is for sideloading with tools such as AltStore or SideStore, which re-sign it with the user's Apple ID. It's packaged from the `.app` in the already built archive (no second build), with the provisioning profile and all code signatures removed. The body's "What's Changed" list between `<!-- changes:start -->` and `<!-- changes:end -->` is regenerated on each deploy from commit subjects since the platform's last published release, excluding `Bump` commits. Text outside the markers is kept, and deleting the markers stops regeneration. The store badges link to the Play listing and to App Store ID `6840671907`.
- Release builds of the iOS app upload dSYMs to Crashlytics in the "Upload Symbols To Crashlytics" build phase. It runs `upload-symbols` from the Firebase package checkout at `${BUILD_DIR%/Build/*}/SourcePackages/checkouts/firebase-ios-sdk/Crashlytics/`, where Xcode puts package checkouts in both builds and archives (don't pass `-clonedSourcePackagesDirPath` to `xcodebuild`, or that path changes). A failed upload doesn't fail the build. Don't use `xargs -I` in Xcode script phases: macOS `xargs` limits each assembled command to 255 bytes, and DerivedData paths in CI archives are longer.

## Architecture

**Navigation and view models (Decompose).**
- `ScreenConfiguration` is a `@Serializable` sealed interface with one entry per screen. A Decompose `childStack` turns each configuration into a `ScreenViewModel` (a sealed wrapper) through `ScreenViewModelFactory`.
- `ui/RootView.kt` maps each `ScreenViewModel` variant to its `*ScreenView` composable in `ui/screen/`.
- A screen that handles system back registers a `BackCallback` with the default priority. In `RootViewModelImpl`, popping the stack has the lowest priority and closing the drawer the highest.
- To add a screen, touch all four places: `ScreenConfiguration`, `ScreenViewModel`, `ScreenViewModelFactory` and the `when` in `RootView`.
- Each feature package (for example `metronome/`, `edit/`, `list/`) has a `XxxViewModel` interface that exposes `StateFlow<XxxState>`, plus an `XxxViewModelImpl`.
- The Impl is `@AssistedInject` with an `@AssistedFactory fun interface Factory`. It takes a `ComponentContext` and implements `ComponentContext by componentContext`.
- The Impl gets a coroutine scope from `utils/decompose.coroutineScope()` and persists UI state with `registerSaveStateFor` / `consumeSavedState`.
- Navigation means injecting `ScreenStackNavigation` (and `DrawerNavigation`) and calling push or pop on it.

**DI (Metro, `dev.zacsweers.metro`).**
- There are three scopes in `commonMain/di/component`: `ApplicationScope`, `MainControllerScope` (per activity or view controller, tied to the root `ComponentContext`) and `PlayerServiceScope`.
- Each platform defines its own graphs/components in `androidMain/di` and `iosMain/di`. Common bindings come from `@ContributesTo` / `@ContributesBinding` modules.
- Migrations are a multibound `Set<CanMigrate>` that `MigrationManager` runs when the stored app version code changes.

**Playback.**
- `player/Player.kt` is scoped to `PlayerServiceScope`. It turns a `PlayableId` (a DB click track, a builtin metronome, a polyrhythm or a sound test) into audio, using `PlayableContentProvider` and `PrimitiveAudioPlayer`.
- `PrimitiveAudioPlayer` and `PrimitiveAudioExtractor` are `expect`/`actual` (`*.android.kt` / `*.ios.kt`).
- UI code never talks to `Player` directly. It goes through `PlayerServiceAccess`: on Android this binds to the foreground `PlayerService`, and on iOS it uses an in-process implementation.
- On Android, `PlayerService` publishes playback to the system through a Media3 `MediaSession` over `MediaSessionPlayer`, a `SimpleBasePlayer` that mirrors the service's state and forwards play, pause and stop back to it. The session exists only while the playing now notification is shown, so a stopped app doesn't receive media button events. The notification itself is built by `playingNowNotificationBuilder` with the framework `Notification.DecoratedMediaCustomViewStyle` and no session token, so the system shows it as the app's own red colorized notification with its own actions. The text and the track shape are a `RemoteViews` layout with white text, because the system doesn't recolor custom views. Android 7 can't colorize notifications, so it gets the plain `MediaStyle` without the custom view. Don't switch to Media3's `MediaStyle(session)`: attaching the token makes Android 11+ render the session's system media controls instead, which drop the red background and lay out the buttons from the session. `PlayingNowNotificationTest` guards this. The screenshot test covers only that layout, because layoutlib can't inflate the framework notification templates: since the 2025 notification redesign they use system variable fonts that layoutlib doesn't ship.
- Android treats two pending intents as the same when their intents differ only in extras, and the newer one then changes where the older one leads. `IntentFactory` gives each destination its own `data` URI to keep them apart.
- The notification changes when the cue changes, not on every beat: `currentCueIndex` waits until the end of the current cue. Android drops notification updates that come too often.
- `PrimitiveAudioPlayer` renders and queues up to about 4 seconds of audio ahead, so a change reaches the ear quickly only if it restarts playback. `Player` restarts from the current position whenever the click track or the selected sounds change. `SoundSourceProvider` holds the sounds of one such run.
- Every event is rounded to whole frames on its own, so the rendered audio can be a few frames shorter or longer than `durationInTime`. Never wait for a frame count computed from the duration: Android waits for the frames it has written, and iOS for a buffer scheduled after the last one.
- Android starts a streaming `AudioTrack` only when its buffer is full, so the end of a track is padded with silence, or a track shorter than the buffer would never sound. `AudioTrack.stop()` doesn't fit there, because the playback head then reads 0.
- `AVAudioPlayerNode.stop()` also calls the completion handlers of buffers that haven't played. On iOS they only send to a channel that belongs to one `play` call, so a stopped run can't report progress.
- While paused, `InternalPlaybackState` is frozen (`isRunning = false`) at the position that was heard, latency included.
- `Player.Input.seekCount` makes a seek to the same position count as a new one. Without it the player ignores the second of two jumps to the start of the same cue. A seek while paused moves the reported position and stays paused.

**Export on Android.**
- `ExportWorker` shows progress as a foreground service notification and then replaces it with a result: finished (play, share) or failed (the reason, try again). It enters the foreground once and updates the notification with `notify`, at most twice a second, because Android 12+ can refuse to start a foreground service from the background. If it refuses the first time too, the export goes on with an ordinary notification.
- The result notification is tagged with the click track's id, so exports don't replace each other's results. Starting an export removes the click track's previous result.
- `ExportToAudioFile` rethrows cancellation and returns `null` only for a failure, so a cancelled export doesn't report one. It stops the muxer before returning, because that writes the end of the file and can fail.
- `MediaMuxer` doesn't say why it failed, so `ExportFailureReason` compares the free space with the size of two copies: the temporary file and the one in the media library.
- The progress view uses the system's notification text styles and translucent colors, so it fits the light and the dark theme. Only the playing now notification is red. `notification/CueStripBitmap.kt` draws the track shape for both.

**Metronome accents.**
- `Cue.accents` holds one `BeatAccent` (strong, weak, muted) per beat. Only the metronome sets it; saved click tracks keep `null`. With `null`, `toPlayerEvents` plays strong only at the start of the polyrhythm grid and weak everywhere else, so default accents (strong first beat, weak rest) sound the same.
- With accents, a strong beat is strong only on the beat itself; its subdivisions stay weak. A muted beat silences its subdivisions too.
- The metronome stores accents in `metronome_beat_accents` without trimming them on time signature changes. Readers call `fittedTo(noteCount)`, so accents for beats beyond the current count come back if the count grows again.
- A beat cell is two stacked segments: both filled for strong, one for weak, none for muted. Empty segments keep an outline so a muted beat still looks tappable. Cells that can't be tapped (Play screen, dock) are one solid block without the split and the outlines, so they don't look like buttons.
- The metronome shows two first-time hints, each stored in its own preference. The line under the cells (`metronome_accent_hint_dismissed`) stays until the first tap on a cell. The dial nudge (`metronome_wheel_hint_shown`) plays once, moves only the drawing and never the tempo, and stops as soon as the dial is touched. Reset doesn't bring them back.
- In portrait, `PortraitLayout` keeps the hint, the tempo, the settings and the dial apart. On short screens the beat cells and the dial shrink first, and below their minimum sizes the screen scrolls. The Short and Small screenshots cover an iPhone SE and a small Android phone.
- The dial has no handle: the whole ring is ridged, and the ridges light up around the finger while it's held (`drawRingRidges`). The bar ring on the Play screen stays plain, so that the two don't look like the same control. Red is kept for the play button and the beat.
- Tempo names (`TempoMarking`) are Italian terms used as is in every language, so they are Kotlin strings, not compose resources.
- The TAP button's progress dots use `BPM_METER_TIME_WINDOW_MILLIS` and `BPM_METER_MIN_TAP_COUNT` from `BpmMeter`, so they track the measurement it actually does.

**Shared editing controls.**
- `ResetButton` is the top bar button on the screens that can go back to their defaults. It ends number editing first, then restores the stored preferences to their defaults. The state's `canReset` disables it when there is nothing to reset.
- `ui/piece/NumberControl.kt` is the −/number/+ control for every number that can be typed. `TempoControl` and `Stepper` are thin wrappers over it. A thin line under a number means that it can be typed.
- Tapping the number edits it in place. Editing ends when the field loses focus. The iOS number pad has no Done key, so while editing, −/+ morph into ✕ (discards the typed value) and ✓ (applies it). The glyphs are line segments in `ui/piece/MorphingGlyph.kt` whose endpoints interpolate between the two shapes, and both end editing by clearing focus. Phone number pads have no minus either, so a signed number gets a ± button while editing.
- `NumberInputFormat.widthSample` is the longest text that can be typed. The field is always at least that wide, so it doesn't resize or cut digits while typing. In `NumberControl` the buttons take their full size first; if the number doesn't fit what's left, it's scaled down (`shrinkToFit`). Check a new number field at 320 dp with large system text: the row around it should wrap instead of squeezing its neighbors.
- The screen owns one `NumberEditorState` per control and passes them all to `finishNumberEditingOnOutsideTouch` on its root, and again inside a bottom sheet, which is a separate window. A touch outside the field and its buttons then clears focus and applies the value. The touch is caught in the initial pointer pass, so it ends editing before the touched control handles it.
- `NumberInputFormat` cleans up and parses the typed text. Clock digits fill from the right, so 130 becomes 1:30. An empty field or unchanged text keeps the current value, so a value that the format can't express exactly, such as a length with milliseconds, isn't rounded by opening it. The caller clamps the number to its range.
- The app draws edge-to-edge, so the keyboard doesn't resize the content. A screen whose number fields can end up under the keyboard needs `imePadding()`; Material's bottom sheet has it built in.
- When the keyboard opens, Compose scrolls only the small text field into view, which cuts off the ✕ and ✓ buttons and the unit choice next to it. Put `keepInViewWhileEditing` on the whole row or card of a number field in a scrolling screen. Screenshot tests can't show focus or the keyboard, so `NumberEditingKeyboardTest` checks this with Compose UI tests under Robolectric.
- `ui/piece/CueStrip.kt` draws a click track as one segment per cue: width is the cue's share of the playing time, height its tempo. Heights are relative to the slowest and fastest cue, but a spread under 30 BPM isn't stretched to the full range, so nearly equal tempos look nearly equal.
- `SubdivisionSheet` is the only bottom sheet for choosing a subdivision. It has the title and animates closing, so every screen that changes a subdivision looks and behaves the same.
- − and + always change the value by 1, or by 1 second for times, and holding them repeats the step.
- Buttons and choices use `colorScheme.controlContainer`, a translucent tone, so that they stand out both on the background and on cards.
- Times can be set from 1 second to 10 hours (`EDITABLE_TIME_RANGE`), beats and bars from 1 to 999 (`EDITABLE_COUNT_RANGE`). Older versions allowed more, so a stored cue can be outside the range. It keeps its length until the user changes it.
- Switching the unit of a cue's length stops at the limits of the new unit. `CueLengthConverter` remembers the length before the switch, so switching back without editing returns it exactly.
- `ClickTrack.cueAt(position)` maps a playback position to the cue and the time elapsed in it. At a boundary it returns the next cue.

**Haptics.**
- Use `HapticFeedbackType.SegmentTick` for the app's own ticks. Compose ignores `TextHandleMove` on iOS, and Compose itself uses that type for text selection.
- On Android, `ForcedHapticFeedback` replaces Compose's haptics and drops every type it doesn't list, so add a new type there before using it. `SegmentTick` maps to `TEXT_HANDLE_MOVE`. On iOS, Compose's own implementation is used.
- The iOS simulator can't play haptics, so check them on a real iPhone.

**Selecting several items.**
- Click tracks and cues are selected the same way: a long press starts, taps add and remove, and removing the last one ends it. `common/ItemSelection.kt` holds the selected ids and the back callback. Create it after the screen's own back callbacks, because the last registered one goes first. Call `retain` whenever the list changes.
- `ui/piece/Selection.kt` has the shared look: `SelectionTopBar`, `SelectableCard` and `SelectionMark`. Swiping is off while selecting.
- Dragging a selected item gathers the whole selection into one stack (`stackLead`). The other selected items leave the lazy list while it's dragged (`collapsed`), so move indices refer to the collapsed list, and `ItemSelection.move` translates them. The stack lands in one place in the original order. `KeepDraggedItemInPlace` scrolls the list, because removing rows above the finger would otherwise shift it.
- A Delete button (also for a selection) asks first with `DeleteConfirmationDialog`, which names the item or the count. The button that a swipe reveals deletes right away. Undo is offered in both cases.
- One Undo reverses a bulk deletion or a stack move. In the list it's in the message at the bottom, in Edit it's a normal history step.

**Click track list.**
- The dock at the bottom shows whatever is playing, or the metronome when nothing is. `ClickTrackListViewModel.dock` decides which. Play means pause and resume for a click track, but start and stop for the metronome and a polyrhythm, which have no position worth keeping.
- Remove click tracks through `ClickTrackRemover`, never straight through the repository. It keeps the rows of the last removal so that the list can offer Undo, and restoring reuses the ids and ordinals, so the click tracks return to their places. If a click track saved in the meantime took a freed id, the restored one gets a new id. Stop playback yourself before removing: `Player` doesn't end when its click track disappears.
- `rememberCurrentCueIndex` recomposes only when the cue changes. Shift the progress with `PlayProgress.since(startOfCue(index))` before passing it to `BeatIndicator`, which counts beats from zero.

**Play screen.**
- `Player` can't be paused at a position it hasn't played, so seeking while nothing sounds only changes `seekPosition` in `PlayClickTrackViewModelImpl`. The screen shows it as paused there, and Play starts from it. It's dropped as soon as the click track sounds again.
- In portrait, `PortraitSizes` picks smaller parts for short screens, and what still doesn't fit scrolls. The Short and Small screenshots cover an iPhone SE and a small Android phone.
- `Playback` in `PlayClickTrackScreenView` updates one position state per frame and derives everything else (cue, bar, bars left) from it, so texts recompose only when they change.
- The strip picks a position in the whole click track and the ring picks a bar inside the current cue. Touching the strip within 16 dp of a cue's start snaps to it with a haptic tick, for a tap and a drag alike; anywhere else goes to the exact spot. The snap never takes more than a quarter of a cue from each end, so the middle of a short cue stays reachable. The ring always lands on the start of a bar and never leaves the cue. In a cue whose length isn't a whole number of bars, the last bar is short but takes a full segment.
- Up to 48 bars, dragging the ring follows the finger. In longer cues one turn is 48 bars, so a bar always takes a noticeable movement, and going through the whole cue takes several turns (`BarSelector`).
- While the ring is held, `SeekPreview` replaces the playback position in everything on the screen except the beat cells, which keep following the sound. After release it stays until the player reports the new progress, otherwise the old cue would flash.
- `ClickTrack.barsAt` rounds a partial last bar up. The next cue row turns inverted in the last bar before a change.

**Edit screen.**
- Nothing is stored until the check mark (or Save in the leave confirmation) is pressed. A new click track has `EditClickTrack(id = null)` and is inserted only then, so leaving it creates nothing. Going back with unsaved changes, by the arrow or by the system gesture, asks first.
- Unsaved changes are kept in the saved state together with the click track as it was loaded, so they survive Android closing the app in the background, and the comparison still works afterwards.
- `resetTo` (drawer, notification, shortcuts) keeps an open edit screen below the new one, so leaving that way doesn't lose unsaved changes. Decompose requires unique configurations, so `resetTo` and `pushIfUnique` move a configuration that is already in the stack to the top.
- `EditHistory` keeps the states before each change for Undo. It lives in the instance keeper, so it survives rotation but not process death. Changes with an equal `EditChange` made within 600 ms are one step, and so is a whole drag. `EditChange.Single` never merges. Undo in the cue sheet uses the same history but stops at the checkpoint set when the sheet opens, because the sheet hides everything else. Undo selects the cue it changes.
- The cue panel is a bottom sheet in portrait and the right half of the screen in landscape. The view model tracks which cue is selected; whether the sheet is open is UI state.
- A click track always keeps at least one cue: `onCueRemove` ignores the last one, and its row isn't swipeable. With all cues selected, the delete button is dimmed and explains why. `SwipeToDelete` hides its content before calling `onDeleted`, so an ignored deletion would leave an invisible row.

**Training screen.**
- `TrainingSettings` holds the form, `TrainingValidState` is what's stored in preferences. The generated click track is part of the screen state, and the same cues are saved by "Create click track".
- When the training ends at a tempo, the direction follows from the start and end tempos, so there's nothing to choose. When it ends after a time, the tempo change card shows a choice between speeding up and slowing down.

**Sound Library.**
- Listening to sounds plays `ClickTrackId.Builtin.ClickSoundsTest` with those sounds, for built-in and user sounds alike. It never changes the selection, and leaving the screen stops it.
- A user sound can be played when at least one of its two files opens; the other beat is silent. `SoundFile.name` is `null` when the system can't name the file, which is usual for a file that no longer opens.
- The user's own sounds can be selected in bulk (`ItemSelection`, `SelectionTopBar`, `SelectableCard`, shared with the other lists); built-in sounds can't. Deleting a selection asks first with `DeleteConfirmationDialog`; the button that a swipe reveals deletes right away. The last removal is kept in the view model for Undo, together with the sounds that were in use. Restoring reuses the ids, because names are numbered by id. Adding a sound drops the removal, because SQLite may give the new row a freed id. Sound files stay on disk after a removal, so restored sounds still play.

**Storage.**
- SQLDelight database `Database` (package `com.vsevolodganin.clicktrack`). The `.sq` files are in `commonMain/sqldelight/.../storage`, migrations are in `sqldelight/migrations/N.sqm`, and schema snapshots are in `sqldelight/schema/N.db`.
- If you change the schema, add a new `.sqm` migration and regenerate the schema snapshot, or `verifyCommonMainDatabaseMigration` fails in CI.
- Preferences go through `UserPreferencesRepository` (multiplatform-settings / DataStore).
- Repositories (`ClickTrackRepository`, `ClickSoundsRepository`) wrap the SQLDelight queries.

**iOS platform integration.**
- Theme: `iosMain/theme/ThemeManager` applies the theme from settings by overriding the user interface style of the main view controller and its window. `Theme.AUTO` follows Low Power Mode, the iOS counterpart of Android's Battery Saver.
- Language: `iosMain/language/LanguageStoreImpl` stores the chosen language in the app's `AppleLanguages` user default, the same key that the per-app language setting in iOS Settings uses. `MainViewControllerModule` re-keys `RootView` when the language changes, so Compose resources resolve against the new locale.
- Playback: `iosMain/player/PlayerServiceAccessImpl` is the counterpart of Android's `PlayerService`. It publishes the playing item to Now Playing and handles remote commands through `NowPlaying`, and it stops playback when the audio session is interrupted (`AudioSession`), like Android does on audio focus loss. The "Play with other audio" setting maps to the `mixWithOthers` audio session option.
- Export: `iosMain/export/ExportToAudioFile` encodes AAC `.m4a` files with ExtAudioFile, which closes files deterministically on iOS 15 unlike `AVAudioFile`. `ExportWorkLauncherImpl` runs exports in a background task and presents the share sheet with the result.
- Custom sounds: `iosMain/soundlibrary/SoundChooser` picks a copy of the audio file, and `UserSoundFiles` moves it to `Application Support/sounds/<uuid>/`. `ClickSoundSource.uri` stores that path relative to Application Support because the app container path changes between app updates. `UserSoundFiles.resolve` turns stored URIs into file URLs.
- UIKit holds delegates weakly. Keep Kotlin delegate objects referenced while UIKit may call them, or they can be garbage collected before the callback arrives.
- `UIApplication.openURL(_:)` without options does nothing since iOS 18. Use `openURL(_:options:completionHandler:)`.
- `ApplicationBuildConfig.versionCode` on iOS is the bundle version (`CFBundleVersion`), so migrations run when the build number changes.
- `ios-app/ClickTrack/PrivacyInfo.xcprivacy` declares the required reason APIs that the app uses. Update it when code starts using another API from Apple's required reason list, or App Store Connect rejects the upload.

**Resources.** Strings and drawables are Compose Multiplatform resources in `commonMain/composeResources`, available in English and Russian (`values-ru`). The `publicResClass` setting is enabled. Android-only resources (icons, notification assets) are in `androidMain/res`.

**Menu.** The Metronome icon is the dial from its screen, because the trapezoid is the app logo in the header. The launcher shortcut (`shortcut_metronome.xml`) uses the same path. The Polyrhythms icon is two rows of equal length, one cut into three and one into two, for 3 against 2. The drawer shows the current value next to Metronome, Polyrhythms and Sound Library, read from `UserPreferencesRepository` in `DrawerViewModelImpl`. The user's own sounds have no stored name. `soundsName` numbers them by database id, so a sound keeps its number when another is deleted.

**Logo.** The mark is a rounded trapezoid outline with an inverted cross, stroked 60 units wide in a 1024 canvas, in `blood_red` (`#A53030`) over a radial gradient that glows from below the bottom edge: `#5A1210` at the center (horizontally centered, 105% down), `#1E0808` at 45% and `#060404` at the radius, which is 75% of the icon's width. `ios-app/ClickTrack/AppIcon.icon/Assets/1 – Layer.svg` holds the master geometry. The same paths appear, scaled through a `<group>`, in `ic_launcher_foreground.xml` (also the themed icon's monochrome layer) and `splash_logo_vector.xml`, in `composeResources/drawable/logo.xml`, and in `LaunchScreenLogo.svg`. The gradient is in `ic_launcher_background.xml`, mapped onto the adaptive icon's visible 72 dp, and in the `Background` layer of `AppIcon.icon` (`0 – Background.svg`), because `icon.json` fills support only linear gradients. Raster copies (`mipmap-*/ic_launcher*.png`, `drawable-*/splash_logo_bitmap.png`, `.github/logo.png`) are rendered from the same geometry; regenerate all of them when the mark changes. Debug builds override `ic_launcher_background.xml` in `android-app/src/debug/res` with the same glow plus a yellow sash, so the icon stands out in the launcher. On API 24–25, which use the legacy PNG mipmaps, the debug icon looks like the release one.

**Previews.** Every `@Preview` renders inside `ClickTrackTheme`. Wrap the body (`= ClickTrackTheme { ... }`) or delegate to a preview that already does. Multi-preview annotations (`@VersatilePreview`, `@LightModePreview`, `@DarkModePreview`) are in `androidMain/.../utils/compose/Preview.kt`.

## Testing

**Where tests live.**
- `commonTest` holds tests for shared code. They run on the JVM in `testAndroidHostTest` and on the iOS simulator in `iosSimulatorArm64Test`. Available libraries: `kotlin("test")`, kotlinx-coroutines-test, Turbine and multiplatform-settings-test.
- `androidHostTest` holds Android-only tests: Android platform classes and code behind `expect` classes such as `Player`, `PrimitiveAudioMonoRenderer` and `PrimitiveAudioProvider`. Available libraries: JUnit, MockK, TestParameterInjector, Robolectric and the SQLDelight JDBC driver. PCM test fixtures are in `resources/pcm`.
- `iosTest` holds iOS-only tests, which run on the simulator. `testutil/TestFiles.kt` writes temporary files and WAV fixtures.

**Naming and shape.** Test names read `given <state> when <action> then <outcome>`, start lowercase and contain no commas, because Kotlin/Native rejects commas in function names. Each body sets up, performs one action, then asserts, with the three parts separated by blank lines.

**Shared helpers** live in `commonTest/.../testutil`, with platform `actual`s in `androidHostTest` and `iosTest`.
- `PlatformTest` runs a common test under Robolectric on Android and does nothing on iOS. Extend it only when a test resolves compose resources, for example by reading `BuiltinClickSounds.sounds`. Prefer the plain JVM: Robolectric tests are much slower.
- `MainDispatcherTest` replaces `Dispatchers.Main` with an unconfined test dispatcher, without Robolectric. Use it for code that switches to `Main`. If a subclass also needs Robolectric, annotate it with `@RunWith(RobolectricTestRunner::class)`: under Robolectric `Main` is the paused main looper, and `runTest` blocking it deadlocks.
- `TestStringResolver` stands in for `StringResolver` and returns the resource key, so code that resolves strings through it runs without Robolectric.
- `createTestApplicationBuildConfig()` builds `ApplicationBuildConfig` over a MockK `Application` on Android, so it needs no Robolectric.
- `createTestDatabase()` gives an in-memory database: JDBC on Android, the native driver on iOS.
- `TestUserPreferences` builds a `UserPreferencesRepository` over `MapSettings`. `MapSettings` isn't thread-safe, so writes go through a single-threaded dispatcher.
- `awaitValue` waits on a flow in real time, up to 10 s. Use it for code that launches on `GlobalScope` or `Dispatchers.Default`, such as `UserPreferencesRepository`, `UserSelectedSounds`, `Player` and view models, where virtual time doesn't help.
- `TestComponentContext`, `RecordingScreenNavigation`, `RecordingDrawerNavigation` and `FakePlayerServiceAccess` stand in for Decompose and the player in view model tests. `TestComponentContext.recreate()` round-trips saved state.
- `awaitOnMainLooper` in `androidHostTest` idles Robolectric's main looper until a condition holds.

**Gotchas.**
- MockK passes value-class arguments such as `Duration` as their raw backing value. Capture them with `slot<Duration>()` instead of `arg()`. For lambda parameters, `registerInstanceFactory` avoids Objenesis failures under Robolectric.
- Resolving compose resources (`getString`, `Res.getUri`, reading files) needs an Android context, so it runs only under Robolectric (`PlatformTest`). Referencing a `StringResource` doesn't. Non-UI code resolves strings through the injected `StringResolver`, and `BuiltinClickSounds` resolves its URIs lazily in `sounds`, so constructing `UserPreferencesRepository` and the view models works on the plain JVM. Keep new resource lookups out of static initializers and constructors.
- On iOS, the first compose-resources string lookup in a test process can take several seconds.
- `ClickTrackId.Builtin.ClickSoundsTest` has no `equals`. Compare its `soundsId` instead.
- iOS tests need an available simulator device for the installed runtime (`xcrun simctl list devices available`).

**Coverage.** Kover measures JVM runs only, so the number covers common and Android code. iOS tests run but aren't measured. Generated code is excluded in the root `build.gradle.kts`: Compose `Res`, `BuildConfig`, SQLDelight `DatabaseImpl` and Metro factories.

**Screenshot tests** use Android's Compose Preview Screenshot Testing in its experimental test suite form (`testOptions.screenshotTests`, enabled by the `android.experimental.*` flags in `gradle.properties`). It renders previews with layoutlib on the host, with no Robolectric or emulator.
- The suite lives in `android-app`, because the Android KMP library plugin has no `testOptions` and can't host one. `android-app/src/screenshotTest` holds `@PreviewTest` functions that call the screen previews from `multiplatform`, so those previews are public. Reference images are in `android-app/src/screenshotTestDefaultDebug/reference`. The report for a failed run is in `android-app/build/reports/tests/testDebugScreenshotTestDefaultTestSuite`, and CI uploads it as an artifact. The report's `index.html` loads reference, rendered and diff images by repo-relative paths, prefixed with `relativeRootDir` (`../../../../../`, the repo root seen from the report directory). So CI copies the report, `src/screenshotTestDefaultDebug/reference` and the `rendered` and `diffs` results under `build/intermediates` into a staging directory with their repo paths kept, and uploads that, with a root `index.html` redirecting to the report. Uploading these paths to `upload-artifact` directly wouldn't work: it strips their common ancestor `android-app/`, which breaks the relative paths.
- Each screen is captured in portrait and landscape, light and dark. Portrait wrappers use `DEVICE` (400×800 dp). The dark wrapper is a separate `DarkXxxScreen` function whose `@Preview` adds `uiMode = UI_MODE_NIGHT_YES`, which makes `ClickTrackTheme` pick the dark scheme. Landscape wrappers are `LandscapeXxxScreen` and `DarkLandscapeXxxScreen`, whose `@Preview` uses `LANDSCAPE_DEVICE` (800×400 dp). Separate functions keep the existing reference file names stable, since the name's hash comes from the preview parameters.
- `updateDebugScreenshotTestDefaultTestSuite` keeps an existing reference when the new render is within the comparison tolerance, so a small change (such as one icon in the toolbar) isn't recorded. Delete the affected reference images before recording them again.
- Layoutlib (since screenshot plugin alpha18) leaves the window background transparent. A preview with a translucent background, such as a dialog over a scrim, must paint an opaque `MaterialTheme.colorScheme.background` beneath it, or the screenshot shows the scrim over transparency.
- To screenshot another preview, make it public and add the four `@PreviewTest` wrappers (light and dark, portrait and landscape) next to the others. Then record references and check all four new images.
- Layoutlib captures the first frame and doesn't advance animations or wall-clock time. A tested preview has to show its final state at first composition: use a paused `PlayProgress`, and start intro animations at their target when `LocalInspectionMode` is set, like `PolyrhythmCircle` does.
- AGP creates a `generate<Variant>ComposePreviewRunfiles` task for every variant of a Compose module. That task fails when it's realized for a variant without a unit test component, and AGP 9 gives unit tests only to the tested build type (debug). This is an AGP bug: `android-app/build.gradle.kts` works around it by turning on the release unit test component in `beforeVariants`, under a `FIXME` to remove it once an AGP update fixes the bug. Without it, IDE Gradle imports (which realize every task) and `./gradlew :android-app:tasks --all` fail.
- ktlint doesn't check `android-app` Kotlin sources, so keep `android-app/src/screenshotTest` formatted by hand.
