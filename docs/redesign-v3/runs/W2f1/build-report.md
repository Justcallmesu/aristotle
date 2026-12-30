# W2f1 build report: state pages onto the wave-2 look (look only)

Base `1b0571b`. No commits. Nothing stopped the build: no title wraps differently enough to need another layout, no shared component, nothing added or removed.

## Change

| File:line | Change |
|---|---|
| `ui/components/ErrorPage.kt:63` | Title style `MaterialTheme.typography.headlineSmall` (Literata 24) → `AristotleTextStyles.pcName` (Literata 28/36). Heading + polite live region, 28 dp strip→title gap, `bodyLarge` muted body, cue, details, pinned full-width action all untouched. |
| `ui/components/ErrorPage.kt:37` | KDoc says "Literata 28 title" instead of `headlineSmall`. |
| `ui/StatePages.kt:44` | `CredentialsUnavailablePage` top padding `Spacing.xxxl` (32) → `Spacing.xxl + Spacing.xs` (28), same start/end/top as `ErrorPage`. |
| `ui/StatePages.kt:49` | Title style → `AristotleTextStyles.pcName`; still `heading()`. |
| `ui/StatePages.kt:55` | Body `bodyMedium` → `bodyLarge`, still `onSurfaceVariant`. Title→body gap stays `Spacing.m` (same as `ErrorPage`). |
| `ui/StatePages.kt:59,62` | Retry (filled `Button`) and Pair again (`TextButton`) get `fillMaxWidth()`; order and callbacks unchanged. Imports `fillMaxWidth`, `AristotleTextStyles` added. |
| `test/.../ui/components/StatePagesBlocksUiTest.kt` | New, 5 Robolectric UI tests (below). |

No strings, ViewModel, navigation, `ErrorAction` mapping or cue behaviour changed. No existing test pinned the old style, so none was edited.

## Kept board gaps (per brief)
- 4505 "Check again" stays `FilledTonalButton` (design.md :459); the board draws filled.
- List pages keep the Phone / Server / Hermes strip; the board sample shows Phone / Hermes / Chat.
- Board "ei" lines vs our cue / details lines: kept ours.
- The action stays pinned at the bottom (thumb zone); the board stacks it under the text. On `CredentialsUnavailablePage` the buttons follow the text in the scroll column, as before. Only their width changed.
- `BlankPage` unchanged. `CredentialsUnavailablePage` has no link strip, as on the board.

## Deviations
- On the pairing page the buttons are full width inside the scrolling column, not bottom-pinned. The brief asked for full width only.
- Pairing page bottom padding stays `Spacing.xxl` (it has no pinned action box), and it keeps its `safeDrawing` inset.

## Tests (`StatePagesBlocksUiTest`, 5, all green)
1. ErrorPage title: `fontSize` 28 sp, `lineHeight` 36 sp, Literata family (from the text layout result at scale 1); body is `onSurfaceVariant` and the `bodyLarge` size.
2. ErrorPage title is a heading with the Polite live region, and exactly one live region exists (cue `Every(10)` shown).
3. ErrorPage action is full width (page width minus 2×16 dp) and calls back.
4. Pairing page title: 28 sp / 36 sp / Literata, heading; body muted `bodyLarge`.
5. Pairing page: Retry and Pair again each fill the width between the 24 dp margins, Retry is above Pair again, and both click through to their own callback. Positions use `positionInRoot` because `boundsInRoot` is clipped by the scroll viewport.

## Single-mutation RED (scratch copy `~/.hermes/profiles/pm/cache/scratch/w2f1/android`, refreshed from the working tree before each run; log in `scratch/w2f1/results.md`)
Each mutation made exactly one test fail. Baseline GREEN (5/5) first.

| # | One-line mutation | Failing test, message |
|---|---|---|
| M1 | ErrorPage title style → `headlineSmall` | #1: font size expected 28.0.sp but was 24.0.sp |
| M2 | ErrorPage: delete `heading()` | #2: Failed to assert (Heading is defined) |
| M3 | ErrorPage: `val full = Modifier` (no `fillMaxWidth`) | #3: expected 288.0 but was 114.0 |
| M4 | Pairing title style → `headlineSmall` | #4: font size expected 28.0.sp but was 24.0.sp |
| M5 | Pairing Retry loses `fillMaxWidth` | #5: Retry spans the page expected 272.0 but was 114.0 |
| M6 | Pairing body colour → `onSurface` | #4: muted body colour mismatch |
| M7 | Pairing Retry `onClick = onPairAgain` | #5: expected 1 but was 0 |
| M8 | ErrorPage body colour → `onSurface` | #1: muted body colour mismatch |
| M9 | Pairing Retry `.offset(y = Dp(400f))` (plus one `offset` import line) | #5: Retry is above Pair again: Rect(24,642,296,682) vs Rect(24,302,296,342) |

Notes:
- M9 first ran against a version of test 5 that read `boundsInRoot`. It failed on width 0 (clipped), not on order. I switched the test to `positionInRoot`, refreshed the scratch copy and re-ran M9, which gave the result above. M1–M8 ran on the earlier test 5 version. Only M5 and M7 touch it. They assert width and callback, which the later version still checks the same way, and I did not re-run them.
- Not mutation-tested separately: the cue line and the "only one live region" count (the count assertion would fail if a second live region were added; I did not run that mutation).

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL**, exit 0 (6m 4s), single run, no `PcStatusPollerTest` / `PcSwitcherTest` flake, no rerun needed. `ErrorPageTest` (12 cases) and the other named suites pass inside that run.

Files: modified `ErrorPage.kt`, `StatePages.kt`; new `StatePagesBlocksUiTest.kt`; this report. `tickets.md` shows modified from before this run (PM edit), not touched by me. No Gradle process left running.
