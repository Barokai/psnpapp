# Plan

What is planned for the app, updated 2026-12-23. Each item becomes one pull request, in this order unless something more
urgent comes up. Finished items are removed; they are described in the [README](../README.md) and in `docs/features`.

## Next

1. **App icon and logo:** an original one, not one of PSNProfiles or Sony, also shown with a subtle animation on the
   loading screens.
2. **Dark mode** (System / Light / Dark in the settings), including the fixed colours of tables and earned trophies.
3. **Status bar and window insets** on Android 15 and newer.
4. **Releases** with [release-please](https://github.com/googleapis/release-please):
   - A release pull request keeps the next version and `CHANGELOG.md` up to date from the Conventional Commits. Merging
     it creates the tag and the GitHub release, and a job attaches the APK (still the debug build).
   - `versionName` comes from release-please and `versionCode` rises with every release. Today every build has
     `versionCode` 1, so Android cannot tell a newer build from an older one.
   - A manual run attaches the APK to an existing release again if that job failed.
   - The setting "Allow GitHub Actions to create and approve pull requests" is already on.
5. **Project setup:** an overview page for `docs/features`, a checklist in the pull request template,
   GitHub Actions pinned to commit SHAs (kept current by Renovate), and cancelling outdated CI runs.
6. **Clean-up:** split the guide parser and renderer, remove dead code and replace deprecated calls.

## Ideas

- Remember the place in a guide.
- Keep opened guides on the device for reading offline.
- Sign in on iOS.
