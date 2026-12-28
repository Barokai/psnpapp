<img src="androidApp/src/androidMain/ic_launcher-playstore.png" alt="App icon: a trophy cup with a check mark" width="96">

# PSNPapp

**Unofficial app for PSNProfiles**, made by a fan and not affiliated with the website.

[![Android Build](https://github.com/Barokai/psnpapp/actions/workflows/android_build.yml/badge.svg)](https://github.com/Barokai/psnpapp/actions/workflows/android_build.yml)
[![Latest release](https://img.shields.io/github/v/release/Barokai/psnpapp)](https://github.com/Barokai/psnpapp/releases/latest)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

A native [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) app for browsing your **PSNProfiles** games and trophy guides on a phone.

**Android** works. **iOS** has the same features except for widgets, but nobody has used it on a real iPhone yet, and there is no download: build it with Xcode from `iosApp/`. What comes next is in the [plan](docs/PLAN.md).

Until version 1.8.0 the app was called "PSNProfiles", and this repository `psnprofiles-app`. Old links lead here, and the new version installs over the old one.

## 📲 Install

1. Download the APK of the [latest release](https://github.com/Barokai/psnpapp/releases/latest) on a phone with Android 7 or newer.
2. Open it and allow the installation from your browser or file manager.
3. Sign in with your [PSNProfiles](https://psnprofiles.com) account.

The app does not update itself: install a newer release over it to update. It is not on Google Play, and only debug builds are published.

---

## 🌟 Key Features

- **All Your Games**: The profile loads more games while you scroll, until the last one ([details](docs/features/game-list/README.md)).
- **Search and Filters**: Find a game by name, filter by platform and completion, and change the order ([details](docs/features/game-list/README.md)).
- **Update Your Profile**: One tap lets PSNProfiles fetch your new trophies, without opening its page ([details](docs/features/game-list/README.md)).
- **Every Guide in the App**: All guides a game page links, and guides linked inside other guides ([details](docs/features/game-page/README.md)).
- **Consolidated Trophy Guides**: Fragmented guide boxes are merged into single, cohesive trophy cards for a cleaner layout.
- **Native Table Rendering**: Tables follow the column widths of the guide without breaking words apart; tables that are too wide scroll sideways ([details](docs/features/guide-layout/README.md)).
- **Pinned Trophy Titles**: The title of a trophy stays visible, in green if earned, while you scroll through its text.
- **Hide Earned Trophies**: Show only what is left, in the trophy list and in guides. If a guide covers several versions of a game, the one you came from counts ([details](docs/features/game-page/README.md)).
- **Home Screen Widgets** (Android): Last played games with progress, and trophy counts, updated every few hours or with a button ([details](docs/features/widgets/README.md)).
- **Dark Mode**: Follows the phone, or is always light or dark ([details](docs/features/dark-mode/README.md)).
- **Continue Reading**: A guide opens where you stopped last time.
- **Games Without a Connection**: The app shows your games as they were loaded last ([details](docs/features/game-list/README.md)), and the trophies of the last 50 you opened ([details](docs/features/game-page/README.md)).
- **Offline Guides**: The text of the last 5 guides stays on the device for reading without a connection, and guides you choose stay with all pictures ([details](docs/features/offline-guides/README.md)).
- **Icons in the Text**: Trophies, controller buttons and small pictures from authors show inside the sentence, as on the website ([details](docs/features/guide-layout/README.md)).
- **Videos in the Guide**: YouTube videos play where they are, also on the whole screen ([details](docs/features/videos/README.md)).
- **Fullscreen Images**: Tap an image in a guide to see it on the whole screen; swipe for the next one of the section, pinch or double-tap to zoom ([details](docs/features/pictures/README.md)).
- **From Trophy to Guide**: Tap a trophy of a game to read how to earn it ([details](docs/features/game-page/README.md)).
- **Search in a Guide**: Find a word and jump from match to match ([details](docs/features/guide-search/README.md)).
- **Links Open Here** (Android): Links to guides and games in other apps can open in the app ([details](docs/features/game-page/README.md)).
- **About This App**: Says who makes it, where the content comes from and that your data stays on the device ([details](docs/features/about/README.md)).
- **Fast Navigation**: The table of contents, the roadmap and links in the text jump to the right section.

---

## 🛠 Build & Deployment

### Local Development
To run the project locally on your Android device or emulator:
```bash
./gradlew installDebug
```

To format the code and run the static analysis:
```bash
./gradlew spotlessApply :androidApp:lintDebug
```

To run the tests, for parsing and for what the user sees (no device needed):
```bash
./gradlew :shared:testAndroidHostTest :androidApp:testDebugUnitTest
```

To see where the code needs work (CI runs the first line and fails if it finds something, `mutants` only reports):
```bash
./gradlew crap duplicates                # complex functions with few tests, and repeated code
./gradlew mutants -Pclasses=GuideTable*  # changes to these classes that no test notices
```
The tests run on the JVM, so they cannot reach the code for iOS; for `crap` only its complexity counts there.

> **Note for developers**: Do **not** commit `org.gradle.java.home` to `gradle.properties`.
> If you need to pin a specific local JDK, set it in your personal `~/.gradle/gradle.properties` file instead:
> ```properties
> org.gradle.java.home=/path/to/your/local/jdk
> ```
> This keeps machine-specific paths out of version control and prevents CI failures.

### CI/CD Pipeline
- **Automated Builds**: Every push to `main` and all Pull Requests check the code format, run Android Lint and the tests, compile the iOS code and build a debug APK. Compiler warnings, complex functions without enough tests and repeated code fail the build.
- **APK Check**: The build fails if the APK asks for a new permission or is not signed with the shared debug key.
- **Pull Request Titles** must be [Conventional Commits](https://www.conventionalcommits.org), because they become the commits on `main`.
- **GitHub Artifacts**: The APK of every build is in the "Actions" tab for 14 days, for trying a change before its release.
- **Releases** with [release-please](https://github.com/googleapis/release-please): every push to `main` updates a release pull request with the next version and `CHANGELOG.md`, taken from the commit titles.
  1. Wait until its **Build APK** check is green, then merge that pull request to release: this creates the tag and the GitHub release, and attaches the debug APK.
  2. If attaching the APK failed, run the workflow **Release** in the **Actions** tab with the tag (e.g., `v1.1.0`).

> **Note on committed debug keystore**: `androidApp/debug.keystore` and the `signing.*` values in `gradle.properties` are **intentionally committed**. This ensures that a locally ADB-sideloaded build and a downloaded GitHub artifact share the same signing certificate, so Android treats them as the same app and allows seamless updates between the two — no reinstall required. The credentials are the standard Android debug defaults (`android` / `androiddebugkey`) and are not production secrets.

---

## 📸 Screenshots

The screenshots show made-up games and guides. More are in the [feature overview](docs/features/README.md).

| Game List | Guides of a Game | Tables in a Guide | Wide Tables |
| :---: | :---: | :---: | :---: |
| ![Game list](docs/features/game-list/filters.png) | ![Guides](docs/features/game-page/guides.png) | ![Tables](docs/features/guide-layout/columns-after.png) | ![Wide tables](docs/features/guide-layout/wide-table-after.png) |

---

## 🏛 Architecture

Kotlin and Compose Multiplatform; one code base for both platforms, without a server in between.

- **shared**: Almost everything. It loads pages with Ktor, parses them (`GuideRepository`, `GameRepository`, `ProfileRepository`), keeps copies for reading offline (`Saved*.kt`), and draws the screens (`screens/`) and guides (`components/Guide*.kt`). The parser tests are in `src/commonTest`.
- **androidApp**: The Android entry point and the home screen widgets.
- **iosApp**: The Xcode project that shows the shared screens on iOS.

---

## 🤖 Acknowledgements

The majority of the implementation in this project was built with the assistance of AI models (**Google Antigravity** at first, by now mostly **Claude Code**), and a healthy dose of [GitHub Copilot](https://github.com/features/copilot) — the fine art of making things work through determined searching, caffeine, and trial and error. The architecture decisions, product direction, and all the glue holding it together are human-made.

---

## ⚠️ Disclaimer

- **Fan project**: This app is an independent, fan-made tool and is **not affiliated with, endorsed by, or in any way officially connected to PSNProfiles** or Sony Interactive Entertainment.
- **No official API**: The app retrieves data by parsing PSNProfiles web pages directly. There is no official PSNProfiles API in use. Users authenticate using their own session. The app never stores the password; it keeps the session cookies, your games and the guides you opened on the device, excludes them from backups, and deletes them when you log out in the settings.
- **Terms of PSNProfiles**: The [terms](https://psnprofiles.com/about/terms) do not allow automated access to the website, or saving its pages outside of a browser, without written consent. This app does both and **has no such consent yet**; asking for it is in the [plan](docs/PLAN.md). PSNProfiles can suspend accounts, so use the app at your own risk. The authors accept no liability for account restrictions or other consequences arising from its use.
- **All trademarks** (PlayStation, PSN, trophy icons, etc.) belong to their respective owners.

---

## 🤝 Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a PR. For bugs and feature requests, use the [issue templates](.github/ISSUE_TEMPLATE/).

---

## ⚖ License

Licensed under the Apache License, Version 2.0. See [LICENSE.txt](LICENSE.txt) for details.