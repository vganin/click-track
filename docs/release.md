# Release process

This is the checklist for a public release.

Android and iOS have separate versions and can be released separately. Skip the steps for materials that the release doesn't change.

## 1. Prepare

- [ ] The checks pass on `main`.
- [ ] The previous version's GitHub release is published. The change list in a new draft starts from the platform's last published release, and is empty if there is none.
- [ ] If the app collects new data or uses a new SDK, update these together:
  - the [privacy policy](https://vsevolodganin.com/click-track/privacy/) (its address must not change)
  - `ios-app/ClickTrack/PrivacyInfo.xcprivacy`
  - App Privacy in App Store Connect
  - Data safety in Play Console
- [ ] If Android has a new foreground service type, declare it in Play Console under App content. The form asks for a video of the feature.

## 2. Deploy test builds

- [ ] Run [Android Deploy](https://github.com/vganin/click-track/actions/workflows/android-deploy.yml) and [iOS Deploy](https://github.com/vganin/click-track/actions/workflows/ios-deploy.yml) from `main`, with the new version name. They upload to Google Play's internal track and to TestFlight, and create a draft GitHub release with the APK or IPA. Android Deploy also puts the APK in the AppGallery draft.
- [ ] Install both builds on real devices, over the previous public version, so that migrations and saved state are tested too.
- [ ] Check playback in the background and with the phone locked, export, and any new features.

To fix something, merge the fix and deploy again with the version name left empty.

## 3. Update screenshots and videos

Do this when a screen they show has changed. All store materials are in English and Russian.

Capture the real app in the dark theme, with a clean status bar and made-up songs. The main demo song is "Night Drive", and its cues are in [`song.ts`](https://github.com/vganin/vsevolodganin.com/blob/main/website-src/src/click-track/song.ts) in the website's repository. Never show one platform's app or device in the other's store.

| Material | Size | Content |
| --- | --- | --- |
| Google Play, phone | 1080 × 1920 | 8 images in a Pixel frame |
| Google Play, tablet | 2560 × 1440 | 6 images in a Pixel Tablet frame, the same for the 7-inch and 10-inch slots |
| Google Play, feature graphic | 1024 × 500 | No device |
| App Store, iPhone | 1320 × 2868 and 1206 × 2622 | The same 8 images in both sizes, in an iPhone frame |
| App Store, iPad | 2752 × 2064 | 6 images in an iPad frame |
| Google Play, video | Landscape | A YouTube link: public or unlisted, embeddable, without ads or an age limit |
| App Store, video | 886 × 1920, 15–30 s | Only the app's screen with captions. Apple has rejected previews with frames or borders |

- The order is player, editor, metronome, training, export, polyrhythms, sounds, list. Tablets leave out export and sounds.
- Images must have no transparency.
- From April 2027, Apple also requires iPhone Duo screenshots for apps built with the iOS 27.1 SDK or later.

Check the current requirements before making new images: [App Store](https://developer.apple.com/help/app-store-connect/reference/app-information/screenshot-specifications/), [Google Play](https://support.google.com/googleplay/android-developer/answer/9866151).

## 4. Update the texts

- [ ] **Release notes** for each store, in English and Russian. Google Play allows 500 characters. Describe what users will notice, not commits.
- [ ] **Store descriptions**, if features were added or removed.
- [ ] **GitHub release drafts:** replace the generated change list with the release notes. Delete the `changes:start` and `changes:end` markers too, or the next deploy of the same version overwrites the text. Keep the store badge, and note that the IPA is unsigned and meant for sideloading. When editing a draft through the API, send `tag_name` as well, because GitHub clears it otherwise.
- [ ] **[README.md](../README.md):** the feature list, the requirements and the images in `.github/screenshots`. These are the English iPhone store images, scaled to 660 × 1434 WebP.

## 5. Submit for review

**Google Play**
- [ ] Promote the internal release to production, add the release notes and choose a staged rollout.
- [ ] Update the store listing and App content if they changed, and send everything for review.

**Huawei AppGallery**
- [ ] Check that the draft has the new version, add the release notes, update the store listing if it changed, and submit it for review.

**App Store**
- [ ] Create the version, select the build, and fill in What's New, the screenshots and the videos.
- [ ] Update the notes in App Review Information: what the app does, how to reach the main features, and what's new.
- [ ] Choose to release manually, so that approval doesn't publish the app by itself. For an update, consider a phased release.
- [ ] Submit for review.

If Apple asks for more information, reply in App Store Connect first and press **Resubmit to App Review** after that. Recordings for Apple must come from a real device. Replacing a build that is in review restarts the review.

## 6. Release

- [ ] Release the approved iOS version, and check that all store pages show the new versions.
- [ ] Publish the GitHub release drafts. This creates the version tags.
- [ ] Update the website in [vganin/vsevolodganin.com](https://github.com/vganin/vsevolodganin.com). Merging to `main` publishes it.
  - Promo page: texts and supported versions in `website-src/pages/click-track/index.tsx`, screenshots in `website-src/public/click-track/screens` (plain iPhone screens without a frame or caption, 660 × 1434 WebP)
  - Home page: the Click Track card in `website-src/pages/index.tsx`
- [ ] Check the store links in the README, on the website and in the GitHub releases.
- [ ] Update the GitHub repository's description and topics if they are out of date.

## 7. Follow up

- [ ] Watch Crashlytics and the store reviews while the rollout grows. Halt it if a serious bug appears, and make a hotfix.
- [ ] Raise the Google Play rollout to 100%.
- [ ] Update this guide with anything that went differently.
