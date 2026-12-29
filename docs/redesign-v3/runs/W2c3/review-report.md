# W2c3 review report

Reviewer: fresh, read-only (code-review-and-quality). Base: HEAD `f9da684` plus the uncommitted W2c + W2c3 diff, snapshotted to `~/.hermes/profiles/pm/cache/scratch/w2c3rev/` before the PM's mutation run (no `/*M3x*/` markers in the snapshot). Gradle was not run. Bytecode was read with `javap` from compose-ui 1.11.4 (`LayoutNode`, `DialogWrapper`, `values.xml`).

## Verdict: **APPROVE-WITH-FINDINGS**

- All W2c findings are closed: MAJOR-1, MAJOR-2, MINOR-1/2/3/4 and the NIT.
- The PM's mutations M37–M41 should each be killed by the new tests. This is from reading the tests, not from running them.
- Four MINORs remain:
  - the top-bar title can now grow without limit;
  - the wrap test checks only layout flags;
  - one surviving P22 mutation;
  - one stale source-test marker left by W2c.
- None of them blocks the commit. Each fix is small.

---

## Findings

### MINOR-1: the sub-page title has no line limit, and it can be user text
`SubPageTopBar.kt:37-41`, reached from `CronScreen.kt:218` (`SubPageTopBar(job.name, …)`) and `LicencesScreen.kt:74` (`open?.name`).

- W2c3 removed `maxLines = 1` and the ellipsis, and set no other cap.
- A cron job name is whatever the user typed in the form. There is no length limit in `ui/cron/`, and the same name is ellipsized to one line in the list (`CronScreen.kt:167`).
- The bar sits outside the `verticalScroll` (`CronScreen.kt:217-221`). A 120-character name at font scale 2.0 is roughly 10 lines × 56 dp, which is most of a portrait screen and all of a landscape one, and none of it scrolls.
- The build brief asked for "wraps to a second line instead of being cut". An unlimited wrap goes beyond that.
- **Fix:** `maxLines = 3, overflow = TextOverflow.Ellipsis` (or 2). This keeps the MINOR-4 fix for every real Settings title. TalkBack still reads the full text. The test assertion then becomes `maxLines >= 2`.

### MINOR-2: the title-wrap test checks only layout flags, so two ways of cutting the title pass
`SettingsBlocksUiTest.kt:205-215`

- The test asserts `layoutInput.maxLines == Int.MAX_VALUE` and `overflow != Ellipsis`. It does not check that the text actually wrapped or that the bar shows it.
- Two mutations still pass:
  - `softWrap = false`: one line, the end clipped;
  - `.heightIn(min = …)` → `.height(Sizes.topBarHeight)` on the `Row`: the second line falls outside the 64 dp bar.
- The class already runs with `@GraphicsMode(NATIVE)`, so real line breaking is available.
- **Fix:** also assert `layout.lineCount >= 2`, `!layout.hasVisualOverflow`, and that the bar node is at least as tall as `layout.size.height`.

### MINOR-3: `SettingRow`'s `twoLine = body.isNotEmpty()` → `false` survives every test
`SettingsScreen.kt:499`; tests at `SettingsBlocksUiTest.kt:123-137` and `:153-167`.

- The exact 64 dp test (`:139-151`) calls `SettingRowLayout(twoLine = …)` directly, so it never runs `SettingRow`'s own choice.
- The `SettingRow` tests check two-line rows only with `>= 64 dp`. Robolectric's text makes those rows about 86 px, so they pass even with a 56 dp minimum.
- Changing it to `true` is killed by the 56 dp check on `"one"`. Changing it to `false` is not.
- On a device, a real two-line row is about 24 + 20 + 16 = 60 dp. That mutation would silently break P22 on every Settings row with a body.
- **Fix:** in `SettingRow is two-line only when it has a body`, use `content(fontScale = 0.5f)` (the brief's own suggestion for M37) and assert exactly `px(64)` for `"two"`.

### MINOR-4: a stale end marker in `PcSettingsUiTest` makes the "fingerprint before addresses" order check meaningless
`android/app/src/test/.../ui/pcs/PcSettingsUiTest.kt:56`

- The test cuts `ConnectionSection` with `PcUi.between(…, "SubHeader(stringResource(R.string.settings_saved_addresses))")`.
- W2c deleted `SubHeader`, and `substringBefore` returns the whole rest of the file when the marker is missing. So `section` now runs to the end of `SettingsConnection.kt`.
- The test is still GREEN, but moving `FingerprintBlock(pin)` below the saved addresses would no longer fail it. The marker used to stop the cut there, so `indexOf` returned −1 and the test failed.
- This is W2c's change, not W2c3's, but it is part of this uncommitted tree.
- **Fix:** end at `title = stringResource(R.string.settings_saved_addresses)`. Also assert that `section` is shorter than the file, so a future rename fails RED.

### NIT-1: `DialogBarIconsTest`'s class KDoc is out of date
`DialogBarIconsTest.kt:23`: "a dialog window draws its … icons from the in-app theme". That is now true only for Select text. FloatingDialog is always light (MAJOR-2). Reword it.

### NIT-2: a wrapped title keeps the back button centred, and the text has no vertical padding
`SubPageTopBar.kt:31-32`

- With 2–3 lines at large font scale, the square button drifts to the middle of the bar.
- The text touches the bar's top and bottom edges, because the `Row` padding is horizontal only.
- This is cosmetic. Consider `Alignment.Top` with the button centred in the first 64 dp, plus a small vertical padding on the text. It matters less once MINOR-1 caps the lines.

### NIT-3: the MAJOR-1 test uses stand-in rows
`SettingsBlocksUiTest.kt:191-203`

- The test builds `SettingRow("Version", …)` and an address-like row with `trailing = Text("Delete")`. It does not use the real `AboutSection`/`SavedAddressRow`, which are private.
- Both go through the shared `SettingRowLayout`, so M39 is still killed.
- No test asserts that a toggle row (`SwitchRow`) is still one node with `Role.Switch` and a toggle state, or that the real address row's `IconButton` stays its own node. I verified both in code (below). An assertion is optional.

### FYI
- `ic_arrow_back.xml` is not `autoMirrored`, so in RTL the back arrow would point the wrong way. This predates the change, and the app ships only English and Indonesian.
- Otherwise the RTL layout is sound: `Row` mirrors, padding uses `start`/`end`, and the text is start-aligned.

---

## Checks the brief asked for

### 1. W2c findings
- **MAJOR-1: closed.**
  - `SettingRowLayout` (`SettingsScreen.kt:470-477`) adds `.semantics(mergeDescendants = true) {}` before `.then(modifier)`.
  - **No double merge.** compose-ui 1.11.4 `LayoutNode` has one `SemanticsConfiguration` per layout node (`calculateSemanticsConfiguration`, `javap`). The merge flag and the `clickable`/`toggleable` config from `modifier` are on the same `Row`, so they become one node. `Role`, `onClickLabel`, `stateDescription` and the toggle state stay on it.
  - **Trailing controls stay separate.** `IconButton` (including the disabled delete), `TextButton` and `UpdateButton` are `clickable`. Clickable semantics merges its own children whether enabled or not, so each stays its own focus stop, as with `ListItem`.
  - **Headings are unchanged.**
    - `RowGroup` titles (`:446-451`), the hero (`:201`) and `SubPageTopBar`: each sits outside any merged row.
    - The fingerprint title: now a heading, inside a plain `Column`.
  - The new test passes only if a node merges title and body. M39 removes the merge and is killed.
- **MAJOR-2: closed.**
  - `DialogBarIcons(overScrim)` has one parameter and no duplicate function. `light = !overScrim && !dark`, so `FloatingDialog` is `(false, false)` in both themes and Select text follows the theme.
  - The KDoc gives the scrim reason, and the wrong M3-sheet comparison is gone.
  - The KDoc's "platform draws its icons from the system night mode" is accurate: `values/themes.xml:11` and `values-night/themes.xml:8` set `windowLightStatusBar`.
  - The new behaviour also matches the platform, which clears light status-bar icons under a dimming window.
  - `DialogBarIconsTest:56` (FloatingDialog on Light → light icons) fails on HEAD and on the W2c tree, because Robolectric's default is light. M40 is killed by it.
  - M41 is killed by `:71` and by the switch test.
- **MINOR-1: closed.** The hero has `start = Spacing.m` (12) inside the 8 dp gutter, so it starts 20 dp from the edge, matching the board and the row text.
- **MINOR-2: closed.** The fingerprint title is `AristotleTextStyles.blockTitle` plus `heading()`. Padding `m` inside the block's `s` gives 20 dp, matching the default `.w-blk` padding of 20.
- **MINOR-3: closed.** The switch test now runs Light → Dark → Light under Select text, so the Light leg is a real guard.
- **MINOR-4: fixed as asked.** Titles wrap instead of ellipsizing. Side effects: MINOR-1, MINOR-2 and NIT-2 above.
- **NIT (four blocks): closed.** `zipWithNext` now checks every block boundary (a gap of at least 16 dp, through `px()` = dp × density). If two blocks were merged into one `RowGroup`, the test would fail.

### 2. New tests
- **`SettingsBlocksUiTest`:**
  - The exact-height test uses the real `SettingRowLayout` inside the real `RowGroup`, not a test copy. The 4 dp spacer makes the minimum height the only constraint. M37 is killed.
  - The pixel test reads the real `RowGroup` in a dialog window. Block → Column/Box gives a transparent pixel, so M38 is killed. It checks colour only, not shape, which is enough here.
  - The merge test: see NIT-3. The `SettingRow` gap: see MINOR-3.
  - Row bounds come from `positionInRoot`, which is correct for blocks scrolled out of view.
- **`DialogBarIconsTest`:** sound. Fix the stale KDoc (NIT-1).
- **Title-wrap test:** layout flags only, which is not enough (MINOR-2).

### 3. Other screens and scope
- **`SubPageTopBar`** is shared by Pair, Running, Cron list/detail/form, Licences, What's new, Battery guide and Connection history. Its signature is unchanged. The only regression risk is a long dynamic title (MINOR-1).
- **`SettingRowLayout`** is used only by `SettingsList.kt` and `UpdateRow.kt`, both in the settings package. `GroupedRows` is still used by Stocks and is untouched.
- **No unrelated production changes.** `tickets.md` was ignored as instructed. The only stale test found is the one in MINOR-4.
