# W2g1 build report: Cron list + job page on wave-2 blocks

Base `deb3f5b`. Look only: no text, control, order, condition or callback was added, removed or changed. Nothing committed.

## Change

`android/app/src/main/java/io/github/justcallmesu/aristotle/`

- `ui/theme/Type.kt:187-188`: new `listTitle` = `style(LiterataFamily, 20f, 26f, FontWeight.W400).scaled(scale)` with a one-line KDoc, next to `blockTitle`; added to `AristotleStyles.all` (:198). This is the only `ui/theme` change.
- `ui/cron/CronScreen.kt`:
  - **List** (:156 `JobList`, :173 `BlockRow`, :191 `JobRow`): all rows in one `Block` on a `BlockSlot`, no dividers. The name uses `listTitle`, one line with ellipsis. The schedule · next-run line and the result line are unchanged (text, order, `error` for failed, max lines). Each row keeps its `Switch` (`contentDescription = cron_active`). Each row is one `clickable(Role.Button)` with min height `Sizes.sessionRowHeight`. Bottom padding is `Sizes.barClearance` + the bottom inset. `FAB_CLEARANCE` is removed.
  - **Banners** (:366 `Banner`): inset `Block` on the slot, the same surface as `StaleNotice` (`ScreenerScreen.kt:303`, the `Block` colour, not `surfaceContainerHighest`). Text style and colour (`bodyMedium` / `onSurface`) are unchanged, as are text, order and conditions.
  - **Problem and empty bodies** (:375, :388): one block each. Same texts and styles, filled `Retry` unchanged.
  - **"New job"** (:402 `NewJobBar`, used at :115-120): `ExtendedFloatingActionButton` replaced by a private bar. `BarShape`, `Sizes.barHeight`, `surfaceContainerHighest`, no elevation, `Spacing.barInset` sides, `Spacing.barBottom` + the navigation-bar inset. One full-width 48 dp item (`BarItemShape`, `primary` / `onPrimary`, add icon + `cron_new`), `clickable(Role.Button)`, `onClick = viewModel::newJob`. The visibility condition is the old one verbatim (`showNew`, :115). The snackbar gets `Sizes.barClearance` above the inset while the bar shows.
  - **Job page** (:240 `JobPage`, :291 `Facts`, :332 `PromptBlock`): the active row (`toggleable`, `Role.Switch`, status line) in its own block. Facts in one block (same labels, values, conditions, mono values, failed colour). The prompt label (`heading()`), preview box and cut note in one block. The timezone and PC-only lines stay quiet text between blocks. Delete in its own block, still an `error`-coloured `OutlinedButton` with the same enabled condition. Banners (legacy-unsafe, `job.issue`) are blocks.
- Tests:
  - New `ui/cron/CronBlocksUiTest.kt`.
  - `ui/theme/V3ThemeTokensTest.kt`: `listTitle` added to the existing style table, the family assertion and the `all` check (no new test method).

Not touched: `CronFormPage.kt`, `FloatingBar.kt`, `ui/components/*`, `DeleteDialog`. No composable was made `internal` and no callback seam was added. `CronScreen` is public and the tests run the real screen and the real `CronViewModel` over a fake `RelayLink`, as `CronViewModelTest` does.

## Deviations
- **List rows are no longer separate `LazyColumn` items.** One `LazyColumn` item (`key = "jobs"`) holds the block, and rows are keyed with `key(job.id)` inside it. This is the only way to put every row in one `Block`. Pull-to-refresh and the scroll container are unchanged. All rows compose at once (a handful of jobs, no paging).
- **Banner surface** is the `Block` colour, as `StaleNotice` does, not `surfaceContainerHighest`.
- **Facts spacing** stays at `Spacing.m` between pairs, not the board's 14 dp. The brief said "may".
- **`ListItem` replaced by a private `BlockRow`** (clip `medium`, padding m / s, `spacedBy(l)`), because `ListItem` carries its own container colour. Semantics are unchanged: one button per row, and the page switch is one `Role.Switch` node.
- **Existing `V3ThemeTokensTest` edited** to cover the new style (reason: `listTitle` joins `AristotleStyles.all`).

## Board gaps kept (code wins)
- The board draws no `Switch` on list rows: kept.
- The board draws no active row on the job page: kept, in its own block.
- The board draws a "New job" button in the empty block: not added. The floating bar offers it.
- Board facts gap of 14 dp: not adopted (see deviations).
- Not covered by tests: bar and banner text colours / fills (`primary`, `onPrimary`), the ellipsis on a long job name, the quiet lines' own padding.

## Tests

- `CronBlocksUiTest`: **20** tests, all green:
  - rows in one block with no divider
  - name style and row button / 72 dp
  - 72 dp for a row without a result line
  - failed-result colour
  - switch toggles, row click opens
  - bar: width, role, click, bottom offset
  - bar hidden offline / unscoped / on a problem after a list / while the first list is pending / on a job page
  - last row scrolls clear of the bar
  - snackbar above the bar
  - banners in blocks
  - problem body and Retry
  - empty body
  - job page blocks (active row, facts, prompt, delete, banner; quiet lines outside)
  - page switch toggles
  - Delete error colour and armed enabling
  - failed fact colour
- `V3ThemeTokensTest`: 8 tests, green (one now includes `listTitle`).
- Single-mutation RED (scratch copy of `android/` at `~/.hermes/profiles/pm/cache/scratch/w2g1/`, each mutation changes one line in `CronScreen.kt`, results in `results.jsonl`). **28 of 28 RED** after the one rerun noted below:

| Mutation | Test that went RED |
|---|---|
| row-divider (divider before each row) | rows in one block, no divider |
| name-style (`bodyLarge` for `listTitle`) | job name style |
| row-role (`Role.Tab`) | job name style / row button |
| row-height-plain (min height 48) | row without a result line ≥ 72 dp |
| row-open (no-op) | switch / row click opens |
| row-toggle (no-op) | switch toggles; snackbar test |
| result-colour (no error) | failed result colour |
| bar-online / bar-unscoped / bar-form / bar-job | the matching hidden-bar test (form: the New job test) |
| bar-jobs / bar-problem | pending-first-list / problem-after-list tests |
| bar-role / bar-click | New job bar test |
| bar-inset / bar-bottom | New job bar test (left / bottom offset) |
| list-clearance | last row scrolls clear of the bar |
| snackbar-clearance | snackbar above the bar |
| banner-padding | notices are blocks (28 dp) |
| retry-click | problem body Retry |
| empty-padding | empty body |
| facts-padding | job page blocks |
| fact-failed | failed fact colour |
| page-switch-role | page switch |
| delete-colour / delete-armed | Delete error colour and armed |
| prompt-heading | job page blocks (heading) |

The first `row-height` mutation (min height 48) went GREEN: every row in the test data was taller than 72 dp. I added the "row without a result line" test and reran it as `row-height-plain`, which went RED. The `row-height` line stays in `results.jsonl` as GREEN for that reason.

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: **BUILD SUCCESSFUL, exit 0** (log `scratch/w2g1/gate.log`). No `PcStatusPollerTest` / `PcSwitcherTest` flake appeared.

## Fix round (review `review-report.md`, `fix-brief.md`)

Main code, `CronScreen.kt` only:
- **MINOR-1:** `BlockRow` is deleted. The list row is `SettingRowLayout(modifier = clickable(Role.Button).heightIn(min = Sizes.sessionRowHeight), trailing = Switch…)`. The job page active row is `SettingRowLayout(modifier = toggleable(Role.Switch…), twoLine = true, trailing = Switch(onCheckedChange = null))`. `SettingRowLayout` is unchanged. Unused imports (`ColumnScope`, `Dp`) removed.
- **MINOR-3 (deliberate change from HEAD):** the job page active row is 64 dp (`Sizes.twoLineRowHeight`, via `twoLine = true`), where HEAD had 56 dp (`listRowHeight`). Pinned by a test.
- **MINOR-2:** `Banner` content is a `Box` with `heightIn(min = Sizes.listRowHeight)` (56 dp), text centred at the start, so a one-line notice is not a pill.
- **NIT-3:** `val navBottom = bottom.asPaddingValues().calculateBottomPadding()` hoisted, as `SessionsScreen.kt:248`.

Tests (`CronBlocksUiTest` 20 → **25**, new `CronDeleteSourceTest` **1**; 26 in the two classes; no change to other test files):
- MINOR-4: `screen(vm, navInset = 48)` hands the compose view a 48 dp navigation-bar `WindowInsetsCompat` (Robolectric works with it, no main-code change). The bar-position, last-row and snackbar tests now run with it. The bar bottom is asserted at `48 + 16` dp.
- MINOR-5: list `Switch` `contentDescription == cron_active` (new test). A long name (wraps at test width) asserts `lineCount == 1` and `isLineEllipsized(0)` (new test). The old "Digest" line assertion stays.
- NIT-2: the Prompt-label assertion is removed from the failed-fact test.
- MINOR-3: job page active row is 64 dp (new). MINOR-2: one-line banner ("No gateway runs", 840 dp wide, pixel run of the block colour) ≥ 56 dp (new).
- M138: `CronArm.keys` returns an empty set while offline or unscoped, so a view model never holds the Delete arm offline; `state.online` in Delete's `enabled` is redundant in practice. A behavioural test ("Delete is disabled while offline") passes but cannot catch M138. The condition is pinned in source instead: `CronDeleteSourceTest` reads Delete's `enabled =` line and requires `state.online`, `!state.unscoped`, `!busy` and `CronArm.deleteKey(job.id) in state.armed`. It goes RED on M138.

Single-line mutations (scratch copy refreshed from the working tree, results in `scratch/w2g1/fix-results.jsonl`, each pattern matched exactly one line). **16 of 16 RED:**

| Mutation | RED test |
|---|---|
| row-click (no `clickable`) | rows in one block, last row, switch/open, 72 dp, name/button |
| row-role (`Role.Tab`) | name style / row button |
| row-height (min 48) | 72 dp without a result line |
| row-toggle (no-op) | switch toggles; snackbar |
| row-open (no-op) | switch toggles / row opens |
| page-toggle (no-op) | page switch toggles |
| page-switch-role (`Checkbox`) | page switch |
| page-twoline (`twoLine = false`) | 64 dp page row |
| banner-min (min 0 dp) | one-line banner ≥ 56 dp |
| name-maxlines (dropped) | long name one line |
| name-ellipsis (dropped) | long name ellipsized |
| switch-desc (dropped) | list switch description |
| bar-inset (bottom inset dropped) | New job bar position |
| list-inset (bottom inset dropped) | last row clears the bar |
| snackbar-inset (`navBottom` → 0) | snackbar above the bar |
| M138 (`state.online` dropped) | `CronDeleteSourceTest` |

Corrected "not covered by tests" (NIT-1): the bar container (`surfaceContainerHighest`) and item (`primary` / `onPrimary`) colours; the quiet lines' own padding; large-font (1.3×) layout. Banner fills are covered (pixel checks). The navigation-bar inset is now covered for the bar, list and snackbar, not for the job page's `windowInsetsPadding(safeDrawing)`.

Gate: `./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` **BUILD SUCCESSFUL, exit 0** (`scratch/w2g1/gate2.log`). No `PcStatusPollerTest` / `PcSwitcherTest` flake. No Gradle process left running.
