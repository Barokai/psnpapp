# Plan

What is planned for the app, updated 2026-12-23. Each item becomes one pull request, in this order unless something more
urgent comes up. Finished items are removed; they are described in the [README](../README.md) and in `docs/features`.

## Next

1. **Home screen widgets** (Android):
   - The last played game, or the last few, with progress; tapping one opens it in the app.
   - Trophy counts: total, platinum, gold, silver and bronze.
   - Every widget has a refresh button and shows when it was last updated. It keeps the last data if a refresh fails, for
     example because PSNProfiles blocks the request or the session has expired.
   - To test: whether occasional updates in the background work reliably enough to offer them.
2. **Project setup:** an overview page for `docs/features` and a checklist in the pull request template.
3. **Clean-up:** split the guide parser and renderer, remove dead code and replace deprecated calls, then let
   deprecated calls fail the build too.

## Ideas

- Remember the place in a guide.
- Keep opened guides on the device for reading offline.
- Sign in on iOS.
