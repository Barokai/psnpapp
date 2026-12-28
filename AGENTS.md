# AGENTS.md — psnpapp

PSNPapp: fan-made Kotlin/Compose Multiplatform app that browses PSNProfiles trophy guides by parsing the website's HTML (no official API). Public repo, Apache-2.0. See `README.md` and `CONTRIBUTING.md` for the user-facing side; `docs/PLAN.md` is the public plan of what comes next.

## Layout
- `shared/`: KMP module (`commonMain`, `androidMain`, `iosMain`): parsing (`GuideRepository`, `GuideContentParser`, `GuideTableParser`), networking (Ktor), screens (Voyager) and the components that draw a parsed guide (`components/GuideNodes.kt` and the other `Guide*.kt`). Most changes go here.
- `androidApp/`: Android entry point, home screen widgets (`widget/`, plain `RemoteViews`; their data comes from `LastProfile` in `shared/`), resources, `debug.keystore`.
- `iosApp/`: Xcode project (only `project.pbxproj` is tracked).
- Versions live in `gradle/libs.versions.toml` and updated by Renovate (monthly, grouped).

## Commands
- `./gradlew :androidApp:assembleDebug`: build the debug APK.
- `./gradlew :shared:testAndroidHostTest :androidApp:testDebugUnitTest`: run all tests on the JVM (no device needed): `shared/src/commonTest`, the tests of the widgets and of `MainActivity` in `androidApp/src/test` (extend `AppTest`), and the UI tests in `shared/src/androidHostTest` (Robolectric; extend `UiTest`, end the name with `UiTest`, because `mutants` leaves those out).
- `./gradlew :shared:compileTestKotlinIosSimulatorArm64`: compile the iOS code (works without macOS).
- `./gradlew spotlessApply`: format the code (ktlint, rules in `.editorconfig`). `spotlessCheck` only checks.
- `./gradlew :androidApp:lintDebug`: Android Lint; warnings count as errors.
- `./gradlew crap duplicates`: fail on functions that are too complex for their tests (CRAP score of 10 or more; for iOS code, which the tests cannot reach, a complexity of 10) and on repeated code. `./gradlew mutants -Pclasses=GuideTable*`: list changes to those classes that no test notices; without `-Pclasses` it takes about two minutes, only reports, and is not part of CI. All three are in `gradle/quality.gradle.kts`. Split or test the code instead of raising a limit.
- `./gradlew installDebug`: install on a device/emulator.
- `./gradlew clean` / `cleanup.sh`: clean build output and IDE state (the script deletes `.idea`, `.gradle`, `build`, iOS Pods).
- CI runs all of the tasks above except `mutants`, `installDebug` and `clean`; run them before pushing.
- Compiler warnings fail the build, deprecated calls included. Lint does not cover `shared/`, so this is its static analysis.
- Requires JDK 17.

## Rules and gotchas
- **Never commit `org.gradle.java.home`** (or other machine-specific paths) to `gradle.properties`; put it in `~/.gradle/gradle.properties`.
- **`androidApp/debug.keystore` and the `signing.*` values in `gradle.properties` are committed on purpose** (standard debug credentials) so sideloaded and CI builds update each other. Don't replace or "fix" them.
- Repositories keep fetching and parsing apart: `parse*` functions take HTML and touch no network. Test parser changes there, with made-up HTML.
- Load pages with `loadPage` and show them with `rememberPage` / `PageErrorMessage`. Expected failures are `PageError`s; screens must not call the HTTP client themselves.
- Don't store or redistribute PSNProfiles content in the repo. The locally saved pages (`guide.html`, `game.html`, `brotato.html` and their `*_files/`) are gitignored test fixtures: keep them out of commits.
- The app is called **PSNPapp**. Its application ID stays `com.psnp.app`, or updates would not install over older versions. "PSNProfiles" always means the website.
- Only debug APKs are built; there is no release signing or Play Store distribution.
- CI: `.github/scripts/check_apk.sh` lists the permissions the APK may ask for; `pr_title.yml` checks the PR title. Actions are pinned to commit SHAs.
- CI: `.github/workflows/android_build.yml` builds on push/PR to `main`. Started by hand or by `release.yml`, it reports its result as the commit status `Build APK`, because GitHub does not count such runs for a pull request. `release.yml` runs release-please; merging its release PR publishes a release, so only do that when the maintainer asks.
- Never edit the version in `gradle.properties` or `CHANGELOG.md` by hand: release-please does. `feat` raises the minor version, `fix` the patch version.
- Colours that differ between light and dark mode are in `components/Theme.kt`; use those or `MaterialTheme.colors`, and check visible changes in both modes.
- The login and video pages run in web views on both platforms. Their addresses, scripts and rules are shared (`SitePages.kt`, `components/VideoPlayer.kt`); on iOS `WebPage.kt` shows them.
- Keep it iOS-compatible: shared code goes in `commonMain` with `expect/actual` in `androidMain`/`iosMain`.
- Keep `docs/PLAN.md` current: remove an item in the PR that finishes it, add new ones when they are decided. The repo is public, so describe ideas on their own and do not name the maintainer's other projects.
- When behavior, build steps or CI change, update `README.md` (build/CI/architecture sections) and `CONTRIBUTING.md` in the same PR.

## Every change
1. **Make it work.** Write the test first and see it fail for the expected reason; before a refactoring, write tests that pass on the old code. Then make the smallest change that solves the problem, and fix causes, not symptoms. No honest test possible? Say so in the PR instead of writing a bad one.
2. **Make it right.** Remove dead code before adding any, and keep each decision in one place. Test what a user or caller sees, not how the code does it.
3. **Measure.** Run `./gradlew crap duplicates`: every function you touched stays below a CRAP score of 10 (split it, test it, or both), and nothing is repeated. For changed logic also run `mutants` on those classes and cover the changes that no test noticed, unless they make no difference.
4. **Report.** Commit in small steps that say why. The PR says what was checked, and what was not.

Once a month one area gets a closer look: `docs/QUALITY.md` says how, and which one is next.

## Emulator
- This project uses the AVD `psnp_emu`. Every project has its own, named after the app (`<app>_emu`); never install, tap or type in another project's emulator, and never stop it.
- Several emulators can run at once, so find the right one with `adb -s <serial> emu avd name` and pass `-s <serial>` to every `adb` command. `./gradlew installDebug` installs on all connected devices: set `ANDROID_SERIAL` first.
- If `psnp_emu` is not running, start it instead of using one that is. If it shows another app, someone else is using it: stop and ask.

## Screenshots
Visible changes get screenshots in the PR and in `docs/features/<feature>/` with a short `README.md` (user's point of view, relative image links), listed in `docs/features/README.md`:
- Made-up guide content only: no PSNProfiles content, no real profile. Before/after for fixes, 540 px wide, lowercase names with hyphens.
- Embed them in the PR by commit SHA (`https://github.com/Barokai/psnpapp/blob/<sha>/docs/.../image.png?raw=true`); branch links break when the branch is deleted.

## Git
Branch per change, PR to `main`, squash-merge.

## Commits and pull requests

- Conventional Commits: `type(scope): subject`, English, imperative, no trailing period, first line max 72 characters. The scope is optional.
- Types: `feat` (new capability), `fix` (bug, security, runtime dependency update), `docs`, `refactor`, `perf`, `test`, `build` (toolchain, dev dependencies), `ci` (workflows, Renovate config), `style`, `revert`. Avoid `chore`; use it only if no other type fits.
- Breaking change: `!` after the type or scope, e.g. `feat(api)!: drop v1`.
- Dependency updates (Renovate): `build(deps)` for minor and patch updates (libraries and toolchain), `fix(deps)` for library majors, `ci(deps)` for GitHub Actions.
- The PR title becomes the squash commit on `main`, so it follows the same format.
- PR description: compact, 2-6 lines or bullets with what and why and how it was verified. No filler sections.
