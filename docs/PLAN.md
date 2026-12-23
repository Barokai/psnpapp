# Plan

What is planned for the app, updated 2026-12-23. Each item becomes one pull request, in this order unless something more
urgent comes up. Finished items are removed; they are described in the [README](../README.md) and in `docs/features`.

## Next

1. **Pipeline checks** for every pull request:
   - Code format and static analysis (there is no lint task yet).
   - The APK asks for no permissions other than the known ones and is signed with the shared debug key.
   - The pull request title is a Conventional Commit, because it becomes the commit on `main` and the changelog line.
   - Outdated runs are cancelled, jobs have a time limit and read-only access, and test APKs are deleted after two weeks.
   - GitHub Actions are pinned to commit SHAs, kept current by Renovate.
2. **Dark mode** (System / Light / Dark in the settings), including the fixed colours of tables and earned trophies.
3. **Status bar and window insets** on Android 15 and newer.
4. **Releases** with [release-please](https://github.com/googleapis/release-please):
   - A release pull request keeps the next version and `CHANGELOG.md` up to date from the Conventional Commits. Merging
     it creates the tag and the GitHub release, and a job attaches the APK (still the debug build).
   - `versionName` comes from release-please and `versionCode` rises with every release. Today every build has
     `versionCode` 1, so Android cannot tell a newer build from an older one.
   - A manual run attaches the APK to an existing release again if that job failed.
   - The setting "Allow GitHub Actions to create and approve pull requests" is already on.
5. **Home screen widgets** (Android):
   - The last played game, or the last few, with progress; tapping one opens it in the app.
   - Trophy counts: total, platinum, gold, silver and bronze.
   - Every widget has a refresh button and shows when it was last updated. It keeps the last data if a refresh fails, for
     example because PSNProfiles blocks the request or the session has expired.
   - To test: whether occasional updates in the background work reliably enough to offer them.
6. **Project setup:** an overview page for `docs/features` and a checklist in the pull request template.
7. **Clean-up:** split the guide parser and renderer, remove dead code and replace deprecated calls.

## Ideas

- Remember the place in a guide.
- Keep opened guides on the device for reading offline.
- Sign in on iOS.
