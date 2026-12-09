# RD3b — fix round: shared components + small follow-ups (redesign v3)

Repo /home/justcallmesu/project/personal/Aristotle, base `28916a3`. Read: `PROJECT.md`, `docs/redesign-v3/spec.md` (P11–P16),
`docs/redesign-v3/runs/RD3/review-report.md` (findings), `docs/design.md` §3–§5. A reviewer is reading commits `aeae18e` / `28916a3`
read-only at the same time; nobody else edits the tree.

## Items
A. RD3 review findings, in `ui/components/` + `ui/theme/`:
   1. MAJOR-1: a disabled ghost `SquareIconButton` stays transparent.
   2. P16 / MINOR-2: `SquareIconButton` gets a colour choice (e.g. a small `SquareTone` enum: Block, Ghost, Primary, Error) so the
      composer's Send (`primary`/`onPrimary`) and Stop (`errorContainer`/`onErrorContainer`) use it; then move RD5's Send / Stop in
      `ui/chat/Composer.kt` onto it (same enabled rules, same content descriptions; behaviour unchanged).
   3. MINOR-3: `barClearance` KDoc says it excludes the navigation-bar inset (callers add it); fix the "barInset" wording.
   4. MINOR-4: `AristotleSurfaces` derives from `LocalDarkTheme` + `MaterialTheme.colorScheme` (no separately-provided local that can
      fall back to light), keeping the same values.
   5. MINOR-5: `FloatingBar` — one item composable for both kinds and no Box→Surface→Box nesting; roles/semantics unchanged (P9).
   6. MINOR-6: `LargePrimaryButton` icon optional; spacer from `Spacing`.
   7. NITs from the report that touch these files (KDoc accuracy, unused `Sizes.squareButton` if still unused, test assertion order).
   8. MINOR-1: strengthen tests so the reviewer's predicted survivors S1, S2, S3, S5, S6, S7, S8 are caught (labels non-null,
      `selectableGroup` only around modes, 48 dp item, selected wiring, filled/ghost branch, onClick wired, provider not behind a flag).
      Prefer pure functions extracted from the composables (e.g. item colours from (tone, selected, enabled)) over more source text.
B. `ui/theme/Shape.kt`: remove `ComposerShape` (no users since RD5) and any test that only pinned it.
C. Strings (EN `values/strings.xml` + ID `values-in/strings.xml`): remove `composer_waiting_chip` and `chat_needs_answer` if lint
   still flags them unused; add the P14 model-line description (profile, model, effort; e.g. EN "Profile %1$s, model %2$s, %3$s
   reasoning. Change model", ID equivalent in the style of the file) and use it in `ui/chat/ChatScreen.kt`'s top-bar model line.
D. P15 Stocks bar: Stocks mode's floating bar actions = News, Holdings, More (Alerts, AI track record, Broker fees, Settings — the
   existing `StocksBottomBar` menu), Add to watchlist; remove `StocksBottomBar` from `ui/stocks/StocksHome.kt`; Chats mode keeps
   Scheduled + More. Files: `ui/sessions/HomeBar.kt`, `ui/sessions/SessionsScreen.kt` (wiring only), `ui/stocks/StocksHome.kt`.
   Same destinations, same enabled/offline rules as the v2 Stocks bar. The bar's action list per mode is a pure function with a test.
E. design.md sync (you may edit `docs/design.md` for these only): §5 SquareIconButton tones (P16), FloatingBar actions per mode
   (P15), limits row keeps the reset lines (P11), status stack first line names the link when not online (P13), model line
   description (P14), `ComposerShape` row removed from §3; fix the broken code span near the SquareIconButton entry.

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/*`, `ui/theme/Shape.kt`, `ui/theme/Spacing.kt`,
`ui/theme/Surfaces.kt`, `ui/theme/Theme.kt`, `ui/chat/Composer.kt`, `ui/chat/ChatScreen.kt` (model line description only),
`ui/sessions/HomeBar.kt`, `ui/sessions/SessionsScreen.kt` (bar wiring only), `ui/stocks/StocksHome.kt`, `res/values/strings.xml`,
`res/values-in/strings.xml`, tests for these, `docs/design.md` (item E only), report `docs/redesign-v3/runs/RD3b/build-report.md`.

## Rules
- Behaviour unchanged except P15's move. Existing tests pinning behaviour must not change; layout pins for removed things may go
  (list old → new in the report).
- New tests RED first in a scratch copy of `android/` (old file via `git show 28916a3:<path> > <scratch path>`), never via git in the
  tree. Lint clean on every new file, no suppressions.
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0 (process wait, no long sleep).
- Never `git checkout/restore/stash/reset`, no commits/pushes. Kill only PIDs you started. No installs.
- Shell: one simple command per call or a script file run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
- Do not edit skills, memory or agent config. Load `antislop-code`.
- Stop and report if a removal (string, shape) still has a user, or P15 needs a Stocks behaviour change.

## Report
Per item A1–E: what changed, test names, RED evidence; existing tests changed; gate result; deviations.
