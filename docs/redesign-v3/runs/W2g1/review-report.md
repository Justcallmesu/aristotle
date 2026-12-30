# W2g1 review: Cron list + job page on wave-2 blocks, "New job" floating bar

Reviewer: fresh context, read-only. Base `deb3f5b`. Read `git diff android/`, the new `CronBlocksUiTest.kt`, `git show HEAD:…/CronScreen.kt`,
the build brief and report, the pattern files (`Block.kt`, `FloatingBar.kt`, `Spacing.kt`, `Shape.kt`, `StockDetailScreen.kt:266`,
`StocksHome.kt:210`, `AlertsScreen.kt:72`, `ScreenerScreen.kt:303`, `SettingsScreen.kt:440-480`, `SessionsScreen.kt:245-315`) and the
worker's `scratch/w2g1/results.jsonl`. No Gradle run.

## Verdict: APPROVE-WITH-FINDINGS

Behaviour is unchanged. Every text, order, condition, enabled state and callback matches HEAD, and the "New job" visibility condition is
HEAD :108 verbatim (now `showNew`, :115). `BackHandler`, the lifecycle effects, the snackbar `LaunchedEffect` and `DeleteDialog` are not
touched. The bar copies Home's tokens and insets exactly. There are no blockers or majors. What is left: one near-duplicate helper, one
`design.md` "no pills" breach on one-line notices, one look change the report does not list, and some test gaps.

## Findings

### MINOR-1: `BlockRow` near-duplicates the canonical `SettingRowLayout`
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/cron/CronScreen.kt:171-186`
`BlockRow` is line for line `SettingRowLayout` (`ui/settings/SettingsScreen.kt:461-480`): the same `clip(shapes.medium)`, the
`then(modifier)`, `heightIn` and `padding(m, s)`, and the same `spacedBy(l)` Row with a weighted text Column and a trailing slot. Only the
`semantics(mergeDescendants = true)` (redundant here because `clickable` / `toggleable` merge anyway) and a `minHeight` parameter differ.
Twelve stocks files already import `SettingRowLayout` / `RowGroup` across packages. The job page row is exactly
`SettingRowLayout(twoLine = true)`. The list row can pass `Modifier.clickable(…).heightIn(min = Sizes.sessionRowHeight)`: the outer
min wins over the inner 64 dp. The worker's stated reason (`ListItem` carries its own container colour) explains dropping `ListItem`,
not adding a second row frame. **Fix:** use `SettingRowLayout` (and `RowGroup` for the list block, as `AlertsScreen.kt:84` does) and
delete `BlockRow`.

### MINOR-2: one-line notices render as pills (`docs/design.md:126`)
`CronScreen.kt:366-372` (`Banner`)
`Banner` is a `Block` (`BlockShape` = 28 dp radius) holding one `bodyMedium` 20 dp line with `Spacing.m` vertical padding. A one-line
notice is 44 dp tall, so the 28 dp corners clamp to 22 dp and the block becomes a capsule. That breaks "each radius is below half its
control's height". It happens for short `state.warning` / `job.issue` texts from Hermes (the test's own "No gateway runs" is one line)
and for every banner on wide or landscape windows. The three bundled strings wrap to two lines at 360 dp (64 dp tall, radius below
half) and are fine. `StaleNotice`, the copied reference, is borderline as well (52 dp). **Fix:** give the notice a minimum height
above 56 dp (`Sizes.listRowHeight`, as `QuietBlock` → `RowGroup` + `QuietRow` gets 72 dp), or put it in a `RowGroup` row.

### MINOR-3: job-page active row min height went from 56 to 64 dp, and the report does not say so
`CronScreen.kt:253` (HEAD :225 `Sizes.listRowHeight`)
The brief (§4) names `listRowHeight` for the job page. The row now uses `Sizes.twoLineRowHeight`. 64 dp is arguably right for a
two-line row (P22, and what `SettingRowLayout(twoLine = true)` gives), but this "look only" ticket changes it silently. No test pins it.
**Fix:** keep it and list it under Deviations in `build-report.md`, or restore `listRowHeight`.

### MINOR-4: tests never exercise a non-zero navigation-bar inset
`CronBlocksUiTest.kt:269-284, 333-358`
Robolectric gives zero insets. So the bar's `windowInsetsPadding(safeDrawing Bottom + Horizontal)` (`CronScreen.kt:405`), the list's
`insets.calculateBottomPadding()` (:158) and the snackbar's inset term (:119) can each be deleted and stay GREEN. The brief asks about
gesture-nav and 3-button insets. By reading, the code matches Home (`SessionsScreen.kt:249, 309-311`) and is correct, but nothing
guards it. **Fix (optional):** wrap the content in a `WindowInsets`-providing test host, or add a source pin. Otherwise, list it under
"not covered".

### MINOR-5: two invariants the brief names have no test
- The list `Switch` keeps `contentDescription = cron_active` (`CronScreen.kt:204`). The tests find it only by `isToggleable()`
  (`CronBlocksUiTest.kt:258`). Unchanged code, but it is a stated TalkBack invariant.
- One line with ellipsis: `assertEquals(1, name.lineCount)` (`CronBlocksUiTest.kt:233`) runs on "Digest", which fits anyway. It would
  not catch `maxLines` or `overflow` being dropped. The report admits the ellipsis gap.

### NIT-1: the "Not covered by tests" list is partly wrong
`build-report.md:34` lists "bar and banner … fills" as untested. The banner fill *is* tested: `assertOnBlock` pixel checks at
`CronBlocksUiTest.kt:367-368`. The bar container (`surfaceContainerHighest`) and item (`primary` / `onPrimary`) colours are indeed
untested. The list leaves out MINOR-3, MINOR-4 and the `contentDescription` pin.

### NIT-2: an unrelated assertion
`CronBlocksUiTest.kt:448`: the failed-fact test also asserts that the Prompt label exists. That has nothing to do with the test's name;
drop it.

### NIT-3: snackbar padding expression
`CronScreen.kt:119`: hoist `val navBottom = bottom.asPaddingValues().calculateBottomPadding()` as `SessionsScreen.kt:248` does. The
inline `+ if (…) … else 0.dp` is hard to read in a 150-column line.

## Checks that passed

1. **States**: loading, problem, empty, offline, unscoped, warning, refreshing, legacy-unsafe, issue, busy, completed, paused, overdue
   and prompt-cut keep the same texts, order and conditions. Delete's enabled condition is the same (`:263`). The page toggle's
   `value` / `enabled` / `Role.Switch` and the list `Switch` `checked` / `enabled` / `onCheckedChange` are the same. Facts keep the same
   rows, mono values and failed colour. The prompt label keeps `heading()`. The cut note moved inside the prompt block, in the same
   order. The page `BackHandler`, `LifecycleResumeEffect` and `LifecycleEventEffect` (STOP and START) are untouched.
2. **One `LazyColumn` item for all rows** (`:159-167`): the same pattern as `AlertsScreen.kt:73`. `PullToRefreshBox` still wraps a
   scrollable `LazyColumn`, so pull-to-refresh works as before. Trade-offs, all FYI for realistic job counts (tens):
   - Every row is composed and measured, not only the visible ones.
   - Any `state` change recomposes all rows. HEAD did that for the visible rows too: `state` and `ZonedDateTime.now()` feed every row.
   - Scroll restoration on a refresh is now a pixel offset inside the one item, not anchored to the first visible job's key. It only
     shows if rows above change height or order during a poll. Create and delete go through other pages, which already reset the list.
   - TalkBack: each row is one merged `Role.Button` (`clickable` merges), and the `Switch` stays its own toggleable node with its
     description. Off-screen rows are reached through the `LazyColumn` scroll action, as on Alerts and Settings.
   - Touch targets: rows are still at least 72 dp tall but 16 dp narrower on each side (8 dp slot + 8 dp block padding), which is
     harmless.
   - Already true in HEAD, not this change: the empty body is a plain `Column`, so pull-to-refresh does not fire on an empty list, and
     opening a job drops the list scroll state.
3. **`NewJobBar`** (`:402-431`):
   - Same condition as HEAD :108. Hidden on the form and the job page, so it is never drawn over them.
   - One full-width `clickable(Role.Button)` item, 48 dp tall. The icon has `contentDescription = null` and the label is read once.
   - Tokens match `FloatingBar.kt:62-66`: `BarShape`, `Sizes.barHeight`, `surfaceContainerHighest`, no tonal or shadow elevation.
   - Insets match Home exactly: `safeDrawing` Bottom + Horizontal, then `barInset` on the sides and `barBottom` below.
   - No pills: 24 dp < 32 dp for the bar, 16 dp < 24 dp for the item.
   - The list keeps `barClearance` + inset (84 dp, close to the old 88 dp FAB clearance), so the last row scrolls clear of the bar.
   - The snackbar sits `barClearance` above the inset while the bar shows (about 12 dp above the bar's top).
   - `FloatingBar.kt` is unchanged. A `labelLarge` label fits the 48 dp item at 1.3× (`design.md` §2).
4. **Rows and blocks**:
   - Text sits 28 dp from the screen edge everywhere: 8 slot + 8 block + 12 row, 8 + 20 `blockPadding` for facts, prompt, problem,
     empty and banners. This matches `BlockSlot` / `RowGroup`, and the tests pin it.
   - No dividers. Row ripple clipped to `shapes.medium`.
   - Larger list, Delete, active-row and empty blocks are all tall enough for the 28 dp radius. Only MINOR-2 breaks this.
   - Long names ellipsize earlier at 20 sp Literata (about 250 dp of text width at 360 dp). This is the intended look.
5. **`listTitle`** (`Type.kt:187-188`):
   - `style(LiterataFamily, 20f, 26f, W400).scaled(scale)`, with KDoc next to `blockTitle`.
   - Added to `AristotleStyles.all` (:198), so `TypeScaleTest` (`everyStyle`) covers scaling automatically.
   - `V3ThemeTokensTest` table edited, with the reason given. No other `ui/theme` change.
6. **Tests**:
   - 20 `@Test` methods, as claimed.
   - They run the real `CronScreen` and `CronViewModel` over a fake `RelayLink`, with no new seam.
   - Pixel checks 10 dp from the slot edge show both rows on one block with no divider.
   - `results.jsonl` holds 29 runs: 28 RED plus the first `row-height` run, GREEN as disclosed and fixed by `row-height-plain`. That
     matches "28 of 28 RED".
7. **Report accuracy**: `CronScreen.kt` line numbers in `build-report.md` (:115, :156, :173, :191, :240, :291, :332, :366, :375, :388,
   :402) all match the working tree. The deviations are accurate except for the omissions in MINOR-3 and NIT-1.

## Not checked
No Gradle, device or screenshot run. Visual claims (the pill corner, large text) come from reading the code and doing the size
arithmetic.
