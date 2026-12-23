# Plan

What is planned for the app, updated 2026-12-23. Each item becomes one pull request, in this order unless something more
urgent comes up. Finished items are removed; they are described in the [README](../README.md) and in `docs/features`.

## Next

1. **Search and filters for the game list**, with the options of the website: search by name; platform (PS5, PS4, PS3,
   Vita, VR); order (last played, last trophy, alphabetical, percent); completion (100%, not 100%, not 100% or platinum,
   platinum, platinum but not 100%). The list request already has parameters for platform, order and completion.
2. **App icon and loading screen:** an original logo, not one of PSNProfiles or Sony. The loading screen shows it with
   a subtle animation and says "Loading your games…" instead of "Loading native ecosystem data...".
3. **Dark mode** (System / Light / Dark in the settings), including the fixed colours of tables and earned trophies.
4. **Status bar and window insets** on Android 15 and newer.
5. **Releases** with [release-please](https://github.com/googleapis/release-please):
   - A release pull request keeps the next version and `CHANGELOG.md` up to date from the Conventional Commits. Merging
     it creates the tag and the GitHub release, and a job attaches the APK (still the debug build).
   - `versionName` comes from release-please and `versionCode` rises with every release. Today every build has
     `versionCode` 1, so Android cannot tell a newer build from an older one.
   - A manual run attaches the APK to an existing release again if that job failed.
   - The setting "Allow GitHub Actions to create and approve pull requests" is already on.
6. **Project setup:** an overview page for `docs/features`, a checklist in the pull request template,
   GitHub Actions pinned to commit SHAs (kept current by Renovate), and cancelling outdated CI runs.
7. **Clean-up:** split the guide parser and renderer, remove dead code and replace deprecated calls.

## Ideas

- Remember the place in a guide.
- Keep opened guides on the device for reading offline.
- Sign in on iOS.
