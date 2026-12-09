# RD3 — v3 foundation: theme tokens + shared components (Android)

Repo: /home/justcallmesu/project/personal/Aristotle. Read first: `PROJECT.md`, `docs/redesign-v3/spec.md` (Q165–Q175, P1–P10),
`docs/design.md` §2 (type: `displaySmall`, `pcName`, `blockTitle`, `meterValue`), §3 (shape table: `BlockShape`, `LargeButtonShape`,
`BarShape`, `BarItemShape`, `SquareIconButtonShape` 14), §4 ("Block spacing", "Block surfaces", Controls, Elevation), §5 "Shared v3
components" and the floating-bar semantics (P9). design.md is binding: copy values from it, never from this brief.

## Goal
The tokens and four shared composables that the Home (RD4) and Chat (RD5) restyles will use. No screen changes layout in this ticket.

## Files you may create/edit
- `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/theme/` : `Shape.kt`, `Spacing.kt`, `Type.kt`, `Theme.kt`, and a new
  `Surfaces.kt` (`AristotleSurfaces` CompositionLocal: `block`, `onBlock`, provided in `AristotleTheme` from `LocalDarkTheme`, values
  are `colorScheme` roles only, no hex; read it like `AristotleTextStyles`, see `Type.kt` `LocalAristotleStyles` for the pattern).
- New files in `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/`: `Block.kt`, `SquareIconButton.kt`,
  `FloatingBar.kt`, `LargePrimaryButton.kt`. Pattern to copy for shape/semantics style: `ui/components/GroupedRows.kt`.
- Tests under `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/theme/` and `.../ui/components/` (pattern:
  `ui/components/GroupedRowsTest.kt`, `ui/theme/TypeScaleTest.kt`).
- Your report `docs/redesign-v3/runs/RD3/build-report.md`. Nothing else (no screens, no strings, no docs).

## Build
1. `Shape.kt`: add `BlockShape`, `LargeButtonShape`, `BarShape`, `BarItemShape`; `SquareIconButtonShape` 12 → 14. Keep
   `ComposerShape` in place for now (RD5 removes its last user); mark it with a one-line comment "superseded by BlockShape (design.md §3), removed in RD5".
2. `Spacing.kt`: `blockGap`, `blockGutter`, `blockPadding`, `barInset`, `barBottom`; `Sizes.barHeight`, `barItem`, `squareButton`,
   `largeButton`, and one `Sizes`/`Spacing` value for the bar-clearing bottom padding (64 + 8 + 12) so screens never re-add it.
3. `Type.kt` (P1): `displaySmall` slot = Literata 400 36/44, −0.25 tracking (scaled like the others); new `AristotleTextStyles`
   `pcName`, `blockTitle`, `meterValue` (tnum) and add them to `all`. Do NOT change `titleLarge`, `headlineMedium` or any other existing slot.
4. Components exactly per design.md §5 "Shared v3 components":
   - `Block(modifier, content)`.
   - `SquareIconButton(icon, label, onClick, filled = true, enabled = true)`: 40 dp visible, 48 dp touch from
     `minimumInteractiveComponentSize` (never `heightIn(48)`), `contentDescription = label`.
   - `FloatingBar`: mode items (`Role.Tab`, inside one `selectableGroup`, `selected` state) and action items (`Role.Button`, outside
     that group), P9. Active mode item = 48 dp `primary` square with the filled icon; no shadow, no tonal elevation. Design the API so
     RD4 passes modes and actions as two lists (e.g. `FloatingBar(modes, selectedMode, onSelectMode, actions)`); icons as painter or
     ImageVector, labels as strings.
   - `LargePrimaryButton(text, icon, onClick, enabled)`: 48 dp visible, full width, `LargeButtonShape`; disabled look = M3 default
     disabled colours (P7 relies on `enabled = false`).
5. `Theme.kt`: provide `AristotleSurfaces`.

## Acceptance tests (Robolectric/Compose, as the existing tests run)
1. `AristotleSurfaces` in light = `surfaceContainerLowest` / `surfaceContainer`; in dark = `surfaceContainerHigh` / `surfaceContainerHighest`
   — through `AristotleTheme(darkTheme = …)`, the app's own theme (not a test-built copy).
2. Shape radii: every new token and `SquareIconButtonShape` = the design.md §3 value (one test, table-driven).
3. Type: `displaySmall`, `pcName`, `blockTitle`, `meterValue` sizes/weights/family per design.md §2, and `titleLarge` is still 500
   (P1 guard), at text size 1.0 and 1.15 (scaled like `TypeScaleTest`).
4. `FloatingBar` semantics: two mode items with `Role.Tab` and `selected` true/false, two action items with `Role.Button`; clicking
   a mode calls `onSelectMode` with it; clicking an action calls its own callback; the selected item reports selected.
5. `SquareIconButton` and `LargePrimaryButton` touch targets ≥ 48 dp (pattern: `ui/theme/TouchTargetTest.kt`); `LargePrimaryButton`
   with `enabled = false` is not clickable.
6. The repo linter (`lintDebug`) clean on every new file, test files included; no suppressions.
Show each new test RED before the code exists (run it against the old tree in a scratch copy of `android/`, never via git), and say so
in the report.

## Verify
`cd android && ./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug` exit 0. Wait on it with the process tool's wait,
never a long `sleep`. The PM runs the real gate after you.

## Hard rules
- Never `git checkout/restore/stash/reset`; no commits, no pushes. To undo your own edit, restore from your own copy.
- Never broad `pkill`/`killall`/`pkill -f`; kill only PIDs you started (Gradle daemons you started via `--stop` is fine).
- Shell: one simple command per call, or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
  nested `$(...)`. Never retry a blocked command in the same form.
- No installs, no SDK downloads (`android.builder.sdkDownload=false` if Gradle tries).
- Do not edit skills, memory or agent config. Put any skill tip in the report.

## Stop and ask (in the report, then stop) if
- a design.md value is missing or contradicts this brief (design.md wins; report it);
- an existing test must change its expected value (other than none expected here);
- `SquareIconButtonShape` 12 → 14 breaks an existing test: list it, do not edit it.

## Report
Files changed/created, tests added (names) with RED evidence, gate result, deviations, open questions.
