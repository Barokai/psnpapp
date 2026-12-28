# Plan

What is planned for the app, updated 2026-12-28. Each item becomes one pull request, in this order unless something more
urgent comes up. Finished items are removed; they are described in the [README](../README.md) and in `docs/features`.

## Next

1. **Permission:** ask PSNProfiles whether the app may read its pages and keep copies on the device, and change the app if
   they want something different.

2. **Simpler code, better tests:** go through the code once with the reports `crap`, `duplicates` and `mutants`, one pull
   request per area: guide parsing; profile, games and network; saved data and settings; guide components; screens;
   widgets and the code for Android and iOS.
3. **Keep it that way:** let the build fail on complex untested functions and repeated code, and look at the mutants once
   a month.

## Help wanted

- **iOS:** try the app on a real iPhone. Signing in and videos are built, but the maintainer has no iPhone to test them.

## Ideas

- **App stores:** publish on Google Play, later on the App Store. Only with the permission of PSNProfiles.
