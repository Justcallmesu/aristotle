# W2g1 — Cron list + job page onto wave-2 blocks (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `deb3f5b`. Read `PROJECT.md`, `docs/redesign-v3/spec.md` (**W2-Q1a /
W2-Q2a**: look only, both ways — nothing added or removed; where the board draws something the code lacks or differs, keep the code and
list the gap), `docs/design.md:126` ("no pills"), `docs/design.md` §5 Home floating bar (:213, :237). Board reference only:
`docs/design/v3-redesign/wave2-pair.py` :110-:171 and `wave2-style.css` :94-:105, :165-:170; `wave2-notes.md:20` ("list rows in one
block ...; job page facts as label/value pairs; 'New job' in a floating bar"). Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

Code: `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/cron/CronScreen.kt` only (363 lines). `CronFormPage.kt` is W2g2:
do not touch it. `DeleteDialog` already uses `FloatingDialog` (W2b2): unchanged. Pattern files: `ui/components/Block.kt` (`Block`),
`ui/stocks/StockDetailScreen.kt:266` (`BlockSlot`, 8 dp slot, text at 28 dp), `ui/stocks/StocksHome.kt:210` (`BlockItem`, rows inside one
block), `ui/stocks/AlertsScreen.kt:72` (`QuietBlock`), `ui/components/FloatingBar.kt` (bar tokens: `BarShape`, `Sizes.barHeight`,
`surfaceContainerHighest`, no shadow; `Spacing.barInset` / `barBottom` / `barClearance` in `ui/theme/Spacing.kt`).

## Scope
- **List**: all job rows in one `Block` (rows inside, no dividers). Job name in Literata 20: no such style exists (PM checked
  `ui/theme/Type.kt`: `quote` 20/30 is the loading quote, do not reuse it), so add **one** style `listTitle` =
  `style(LiterataFamily, 20f, 26f, FontWeight.W400).scaled(scale)` with a one-line KDoc beside `blockTitle` (`Type.kt:185`; board
  `.job .n` 400 20/26). This is the only `ui/theme` change allowed. One line, ellipsis as now. The schedule ·
  next-run line and the result line keep their text, order, colours (failed = `error`) and max lines. Each row's `Switch` stays (board
  draws none: gap). Row stays one clickable `Role.Button` with min height `Sizes.sessionRowHeight`.
- **Top**: `SubPageTopBar` + the profile / timezone quiet line unchanged.
- **Banners** (offline, unscoped, warning; on the job page also legacy-unsafe and `job.issue`): the private `Banner` becomes an inset
  block look (`Block`-family shape on the 8 dp slot, same text style/colour, `surfaceContainerHighest` or the inset colour the other wave-2
  notices use — copy whichever `StaleNotice` (`ui/stocks/ScreenerScreen.kt:303`) uses). Same text, same order, same conditions.
- **Problem** and **empty** bodies: inside one block each; same texts, styles, `Retry` button (filled, unchanged). No "New job" button
  in the empty block (board draws one: gap — the floating bar already offers it).
- **"New job"**: replace the `ExtendedFloatingActionButton` with a floating bar look: a private composable in `CronScreen.kt` built from
  the `FloatingBar` tokens (BarShape, `Sizes.barHeight`, `surfaceContainerHighest`, no elevation, `Spacing.barInset` sides,
  `Spacing.barBottom` + navigation-bar inset) holding one full-width item with the add icon + `cron_new` label in `primary` / `onPrimary`
  (board `.fbar.w .it.add`). It is a `Role.Button`, min 48 dp touch target, same `onClick` (`viewModel::newJob`), same visibility condition
  (:108) exactly. **Do not change `FloatingBar.kt`** (Home uses it). The list bottom padding becomes `Spacing.barClearance` + the bottom
  inset (was `FAB_CLEARANCE`); remove `FAB_CLEARANCE` if unused. The snackbar must not sit under the bar: place it above the bar while the
  bar shows.
- **Job page**: the active row (toggleable, `Role.Switch`, status line) in its own block (board draws none: keep it, gap). Facts in one block
  (label/value pairs, same labels, values, conditions, mono values, failed colour; spacing may become the board's 14 dp gap). Prompt label
  (keeps `heading()`), preview box, cut note in one block. The timezone and "PC only" quiet lines stay as quiet text between blocks. Delete
  in its own block, still `OutlinedButton` in `error` colour (board draws an error button: keep the role), same enabled condition.

## Invariants
Every string, order, condition, enabled state, callback, `BackHandler`, lifecycle effects, pull-to-refresh, `LazyColumn` keys,
TalkBack semantics (row = one button; switch keeps `contentDescription = cron_active`; prompt label heading). Existing tests keep passing
(grep `test/` for `Cron`); a test pinning the old look is updated with the reason in the report.

## Tests and verify
New `test/.../ui/cron/CronBlocksUiTest.kt` (render through the existing test seams the Cron tests already use; if `CronScreen` needs a
`CronViewModel` that cannot be faked without main-code changes, stop and report): rows share one block (block colour by pixel at 10 dp in
from the slot's left edge, beside two different rows), job name style, Switch still there and still calls toggle, row click opens; New job
bar shows exactly when the old FAB did (online+jobs; hidden offline / unscoped / problem / loading / form / job open), is full width,
calls `newJob`; list's last row scrolls clear of the bar; banners in a block; job page facts in one block, Delete still error-coloured,
enabled only as before. Each RED on a single one-line mutation in a scratch copy of `android/` refreshed from the working tree; results
recorded as they finish; several short runs.
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time waited with the
process tool, never left running. `PcStatusPollerTest` / `PcSwitcherTest` timing flakes (S43): report the text, rerun once.

## Stop and report if
A text or control would have to be added, removed or reordered; a shared component (anything under `ui/components`, or `ui/theme` beyond
`listTitle`) would have to change; the screen cannot be rendered in tests without a seam bigger than turning private composables
`internal` and passing callbacks instead of the view model (that much is allowed, the W2e5 `SettingsEdits` way; no behaviour change).

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`, `docs/design.md`. Scratch `~/.hermes/profiles/pm/cache/scratch/w2g1/`
(copy `CHANGELOG.md` and `docs/quotes.json` beside it: the build reads them).

## Report → `docs/redesign-v3/runs/W2g1/build-report.md`
Change with `file:line`, deviations and kept board gaps, tests (exact count) + single-mutation RED list, gate result.
