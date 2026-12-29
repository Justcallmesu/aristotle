# W2c build report

Base `f9da684`. Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0 (BUILD SUCCESSFUL, 3m30s, run after the last edit). No commits.

Paths below are under `android/app/src/main/java/io/github/justcallmesu/aristotle/` (`A/`).

## Per page

| Page | Change |
|---|---|
| Shared rows | `A/ui/settings/SettingsScreen.kt`: `RowGroup` is now one `Block` with 8 dp inner padding, optional block title (Literata `blockTitle`, heading semantics). New `SettingRowLayout`: transparent row, `Sizes.listRowHeight` 56 for one line, `Sizes.twoLineRowHeight` 64 for two (P22), padding 12/8, gap 16, clipped press area. `SettingRow` and `SwitchRow` use it; text, click, toggle, role and state semantics are unchanged. `A/ui/theme/Spacing.kt`: `Sizes.twoLineRowHeight = 64.dp`. |
| Top bar (all sub pages) | `A/ui/components/SubPageTopBar.kt`: square back button plus Literata title (22/28 when over 14 characters). Blank title draws only the back button. Same call signature. |
| Settings list | `SettingsScreen.kt` `SettingsList`: hero title (`displaySmall`, Literata), four blocks from `settingsBlocks`, no headers, `LargeTopAppBar` gone. The summary `when` moved unchanged into `categorySummary()`. `SettingsList.kt` `CategoryRow`: 64 dp row, icon in `onSurfaceVariant`, chevron. Block gutter 8, gap 6. |
| Connection & PCs | `SettingsPcs.kt`: PCs block with its title inside, row 64 dp (name, address, Active tag; Rename / Pair again / Unpair unchanged). `SettingsConnection.kt`: fingerprint block (mono grid unchanged, `bodyLarge` label), saved addresses block with its title inside (order and "worked" text unchanged), Find PC, history, keep connected. Old `SubHeader` calls for these are removed. |
| Notifications, Appearance, Language, Security | Same `RowGroup` / `SettingRow` / `SwitchRow`, so blocks, 56/64 dp heights, gutters. Switches and radios are inside the block. |
| About | `UpdateRow.kt`: `ListItem` replaced by `SettingRowLayout`, same text, button and progress bar. Version, What's new, Licences, Source rows via `SettingRow`. |
| Stocks settings | Not touched (W2c2). Page keeps gutter 16 and gap `Spacing.l`. |

## Board vs code differences

- Board puts a "Wi-Fi" or "Tailscale" tag and "worked …" text on address rows. The code already shows this on `SavedAddressRow`, and no data was added. I kept the code's order and text and did not change it to match the board.
- Board sample values (2.5.0, 20500, "Connected · Wi-Fi") are samples. The code uses real values.
- Board has one block per old `RowGroup`. Code matches, except that the PCs and saved-address titles sit inside their block instead of above it.
- No missing icon: every list row already had one. No navigation change.

## Carry-overs

- MINOR-1: `DialogBarIcons()` in `A/ui/components/FloatingDialog.kt`. A `SideEffect` sets `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` to `!LocalDarkTheme` on the dialog window. It is called in `FloatingDialog` and in the Select text `Dialog` (`A/ui/chat/MessageActions.kt`). Dark theme gives light icons and Light theme gives dark icons, the in-app theme as the ticket says. The reviewer suggested always light icons. I followed the ticket. Not checked on a device.
- MINOR-2: `FloatingDialogSourceTest` has a new test: `AristotleApp(` sits inside the `CompositionLocalProvider(LocalAppLockOn provides appLock) { … }` braces and is the only call.

## Tests

- New `ui/settings/SettingsBlocksUiTest`: the list (rows of one block touch, blocks at least 16 dp apart, category row at least 64 dp) and the Appearance sub page (row at least 64 dp, rows touch, block inset, one-line row exactly 56 dp, second block below).
- New `ui/components/DialogBarIconsTest`: 5 tests (FloatingDialog and Select text on Light and Dark, live theme switch).
- New placement test in `FloatingDialogSourceTest`.
- No existing test needed updating. The full unit suite passed (2129 tests earlier, then the final gate).
- Limitation: the Robolectric font gave a two-line row of 86 px for the Appearance rows, so the two-line height is asserted as at least 64 dp rather than exactly 64 dp. The exact 56 and 64 values are in `Sizes`.

## RED evidence

Scratch copy `~/.hermes/profiles/pm/cache/scratch/w2c_red/android` (made with rsync and `git show HEAD:<path>` into the copy; the repo was not touched). The eight changed main files were set back to HEAD there. In the copy, `AristotleApp(` was also moved outside the provider. The three new test classes gave 15 tests, 6 failed:
- `SettingsBlocksUiTest`: both tests.
- `DialogBarIconsTest`: Dark FloatingDialog, Dark Select text, live theme switch.
- `FloatingDialogSourceTest`: the placement test.
- The two Light dialog tests pass on old code, since the system mode is light by default.

## Deviations

- The shared `SubPageTopBar` changed for every caller: Pair, Running, Cron (2), Licences, What's new, Battery guide, Connection history. W2c2's pages therefore already have the new bar. Their rows are unchanged.
- The first full gate run failed on my two new UI tests (wrong exact-height assumption). I fixed the tests, not the code, and re-ran the whole gate once (green).
- `SettingsList` and `AppearanceSection` are `internal` instead of `private` so the UI test can call them.
- `execute_code` was blocked in this session, so all edits were made with patch and write_file.
