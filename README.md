# Recall for Android

[![Get it on Orion Store](https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png)](https://rookieenough.github.io/Orion-Data/app/?id=recall-blood)

Offline exam trainer. Paste a public Google Form link, tap once, and the app
submits a single junk attempt, reads every answer the form releases and keeps
them saved on the phone. Quiz offline, review misses, retry what you got wrong.
The iOS build is [recall-ios-blood](https://github.com/CometBanter/recall-ios-blood),
same Blood core, same behaviour.

## Download

Latest APK: [Recall-Blood-2.0-debug.apk](https://github.com/CometBanter/recall-blood/releases/latest/download/Recall-Blood-2.0-debug.apk)

Sideload it on the phone (allow install from unknown sources). Every build comes
from the `build-apk` workflow, so the run that made this APK is in
[Actions](https://github.com/CometBanter/recall-blood/actions).

## Screenshots

| | | |
|---|---|---|
| ![Your exams](docs/screenshots/library.png) | ![Import](docs/screenshots/import.png) | ![Exam detail](docs/screenshots/examDetail.png) |
| ![Quiz](docs/screenshots/quizRunner.png) | ![Results](docs/screenshots/quizResults.png) | ![Progress](docs/screenshots/progress.png) |
| ![Settings](docs/screenshots/settings.png) | ![Language](docs/screenshots/languagePicker.png) | ![Onboarding](docs/screenshots/onboarding.png) |

## What it does

- Import a Google Form link: fetch the questions, submit one junk attempt, read
  the "View score" page and learn the answers automatically.
- Paste `Q:/A:/X:/W:` blocks, Recall JSON, or a results page instead.
- Quiz offline with multiple choice, checkboxes, short answers and grids.
- Missed-question retry, progress and per-exam scores, all stored locally.
- Themes, English and Arabic with right-to-left layout, haptics.

## Build

`bloodcore/` holds the Blood core (shared with the iOS build); `android/` is the
Kotlin app. The `build-apk` workflow installs Blood and the Android SDK, builds
the core for arm64, then assembles the debug APK.
