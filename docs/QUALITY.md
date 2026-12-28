# Monthly check of the tests

CI already fails on complex functions without enough tests and on repeated code. It cannot tell whether a test would notice
an error. So once a month, one area gets a closer look: the one that waits the longest, "not yet" first.

1. **Plant errors.** `./gradlew mutants -Pclasses=<classes>` does it for the parsers, the data and the network. It cannot
   see what the UI tests notice, so for the other areas plant about ten errors by hand, one at a time (turn a condition
   around, leave out a call), run the tests that should notice, and undo it.
2. **Look at each error that no test noticed:**
   - A test is missing: add one that uses the app or the function as its user does.
   - The code does nothing: delete it.
   - It makes no difference, or only a picture would show it: leave it.
3. **Update the table** in the same pull request.

A new test must not depend on luck: what loads in the background needs `waitFor`, not `isShown`.

| Area | Classes | Last check | Noticed before | Noticed after |
| --- | --- | --- | --- | --- |
| Screens | `screens/*` | not yet | | |
| Widgets and Android code | `androidApp`, `shared/src/androidMain` | not yet | | |
| Components | `components/*` | not yet | | |
| Parsing of guides | `Guide*Parser*`, `GuideHtml*`, `GuideNode*`, `GuideRepository*`, `GuideTable*`, `GuideAnchors*`, `GuideEarned*`, `GuideLink*`, `GuideSearch*`, `PictureGroups*` | 2026-12-28 | | 442 of 450 |
| Profile, games and network | `Game*`, `ProfileRepository*`, `NetworkClient*`, `PageLoader*`, `SiteLink*`, `SitePages*`, `ScreenRequest*` | 2026-12-28 | | 267 of 278 |
| Saved data | `Saved*`, `Files*`, `JsonFile*`, `LastProfile*`, `GuidePlaces*`, `PictureUrls*`, `Session*`, `AppSettings*` | 2026-12-28 | | 243 of 253 |

The numbers are from `mutants` with the classes of the row (commas between them), which counts errors in code that runs
without the UI tests. Small data classes with other names are left out. The code for iOS is not in the table, because the
tests cannot run it.
