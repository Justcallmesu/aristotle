# W2c review report

Reviewer: fresh, read-only (code-review-and-quality). Base: HEAD `f9da684` (W2b4) plus the uncommitted W2c diff (11 modified files, 2 new tests). Gradle was not run. Bytecode was read with `javap` from `~/.gradle/caches`: compose-ui 1.11.4 `DialogWrapper`/`values.xml`, material3 1.4.0 `ListItemKt` and `ModalBottomSheetDialogWrapper`. Platform theme values come from `~/Android/Sdk/platforms/android-36/data/res`. Scratch work is in `~/.hermes/profiles/pm/cache/scratch/w2crev/`.

## Verdict: **CHANGES-REQUIRED**

Two MAJOR findings, each a small fix:
- MAJOR-1: replacing `ListItem` dropped TalkBack merging on every row that cannot be clicked.
- MAJOR-2: in the Light theme, `FloatingDialog` now puts dark bar icons over a 60 % scrim, at about 2.4:1 contrast.

Everything else is MINOR/NIT. The layout work matches the board well, and both W2b4 carry-overs were handled.

---

## Findings

### MAJOR-1: rows that cannot be clicked lost TalkBack merging, so title and body are now two focus stops
`SettingsScreen.kt:463-484` (`SettingRowLayout`), reached through `SettingRow` (`:488`) and `UpdateRow.kt:81`.

- **Before:** material3 1.4.0 `ListItem` wraps its content in `Modifier.semantics(mergeDescendants = true) {}`. `javap` shows `ListItemKt`, `iconst_1` → `SemanticsModifierKt.semantics(Modifier, Z, Function1)`. Every old `SettingRow`, `CategoryRow` and `UpdateRow` was therefore one TalkBack node ("title, body"), even with no click.
- **After:** `SettingRowLayout` is a plain `Row`. Rows that pass `clickable`/`toggleable` still merge, because those modifiers merge. Rows that pass neither are no longer merged.
- **Rows affected:**
  - "Notifications are off" row (`SettingsScreen.kt:274`)
  - About → app name (`:412`), Version (`:414`), Server version (`:421`), Source (`:432`)
  - the Update row (`UpdateRow.kt:81`)
  - every saved address (`SettingsConnection.kt:94-108`): the address and its "Wi-Fi (LAN) · typed · worked …" line are now read separately
- **Why it matters:** the build brief's invariant is "TalkBack unchanged". Users swiping through About or the saved addresses now get twice the stops, and the address is split from its source/"worked" line. `SettingsBlocksUiTest` checks only geometry, so nothing caught this.
- **Fix:**
  - Add `.semantics(mergeDescendants = true) {}` to the `Row` in `SettingRowLayout`, next to the `clip`. This is harmless for click rows, which already merge.
  - The trailing `IconButton`/`TextButton` stay their own nodes, as before.
  - Add one UI assertion, for example `onNode(hasText(title) and hasText(body))` exists for a row with no click.

### MAJOR-2: `DialogBarIcons` should give `FloatingDialog` light icons always; following the theme is right only for Select text
`FloatingDialog.kt:75` (call), `:116-129` (function and KDoc); `DialogBarIconsTest.kt:56`.

The two cases have different backgrounds behind the bars.

**FloatingDialog has a 60 % scrim.**
- With `decorFitsSystemWindows = false`, compose-ui 1.11.4 `DialogWrapper` picks `FloatingDialogWindowTheme`, which sets `android:backgroundDimEnabled=true`.
- The dim amount comes from the activity theme (`Theme.Material.Light` / `Theme.Material`): `backgroundDimAmount = 0.6` (`themes_material.xml:53/429`).
- The window is full screen and draws no bar backgrounds of its own, so the status and navigation icons sit over the activity behind it, dimmed by 60 % black.

Contrast, computed in `w2crev/contrast.py` with sRGB alpha blending of the dim layer:

| Theme | Bars sit over | Light icons (white) | Dark icons (SystemUI ≈ #99000000) |
|---|---|---|---|
| Light (parchment `#F5EEDF`) | ≈ `#625F59` | **6.4 : 1** | **2.4 : 1** (pure black would be 3.3 : 1) |
| Dark (ink `#17130F`) | ≈ `#090806` | 20 : 1 | 1.03 : 1 |

- Always-light icons give ≥ 6.4:1 in both themes.
- Following the theme gives 2.4:1 in Light, below the 3:1 non-text minimum.
- If the dim were blended in linear light instead, it would be 2.7 (white) vs 3.9 (dark). Neither choice reaches 4.5 then, and the usual sRGB composition clearly favours white.

The platform agrees. As I recall AOSP `DisplayPolicy` (not re-read for this review), when a dimming window covers the full-screen app, the light-status-bar appearance is cleared, so icons go light. That is what the W2b4 reviewer pointed to.

The KDoc's reason does not apply. "As Material's sheet window does" is not a like-for-like comparison. `ModalBottomSheetDialogWrapper` sets `isAppearanceLightStatusBars = isDark(contentColor)`, but the M3 sheet scrim is `scrim` at 32 % alpha, which leaves parchment light enough for dark icons. Our dialog uses the window's 0.6 dim.

**Select text** (`MessageActions.kt:289`) draws an opaque `surface` across the whole window, so the dim is hidden. Following the theme is correct there: dark on parchment is 5.5:1, light on ink 18.5:1.

**What is already safe:**
- **Nothing to restore on close.** The appearance is a property of the dialog's own window. When that window is removed, the system goes back to the activity window's own appearance, which `MainActivity.followTheme` still owns.
- **The activity window cannot be touched.** Inside a compose `Dialog`, `LocalView` is the `AndroidComposeView` whose parent is the `DialogLayout`, and `DialogLayout` is a `DialogWindowProvider`. Anywhere else (activity, `Popup`), the parent is a `ComposeView` or `PopupLayout`, so the `as?` cast returns early. `WindowCompat.getInsetsController(window, view)` acts on the dialog window: `Window.getInsetsController()` on API 30+, the dialog decor below that.
- `SideEffect` re-runs when `LocalDarkTheme` changes, and the live-switch test covers it.

**Fix:**
- Give `DialogBarIcons` a parameter, for example `DialogBarIcons(overScrim: Boolean)`.
- `FloatingDialog` sets both `isAppearanceLight*` to `false`. Select text keeps `!dark`.
- Change `DialogBarIconsTest.kt:56` to expect `(false, false)`. The test then also fails on the old code (Robolectric's default is light icons) and becomes a real guard, which leads to MINOR-3.
- Rewrite the KDoc to give the scrim reason.

### MINOR-1: the Settings hero is indented 8 dp more than the board and the row text
`SettingsScreen.kt:209-213`

- The board's `.w-hero` sits outside `.w-sc` with `padding: 0 20px`, so the "Settings" text starts 20 dp from the screen edge. That lines up with row text: 8 dp gutter + 12 dp row padding.
- In the code the hero is inside the scroll column, which already has `Spacing.blockGutter` (8). Its own `start = Spacing.xl` then puts it at 28 dp.
- **Fix:** use `start/end = Spacing.m`, or move the hero out of the guttered column.
- The bottom gap is fine: 8 + column gap 6 = the board's 14.

### MINOR-2: the fingerprint block title is `bodyLarge`; the board uses the block-title font
`SettingsConnection.kt:143`

- The board's `connection()` builds the fingerprint block with `bt("Certificate fingerprint", …)`, i.e. `.bt` Literata 22/28.
- The diff changed the old `titleSmall` to `bodyLarge`, which is neither the old style nor the board's.
- The other block titles in this wave (PCs, Saved addresses) use `AristotleTextStyles.blockTitle`, so this one is inconsistent.
- **Fix:** use `AristotleTextStyles.blockTitle`. Optionally add a heading; the old title had none, so that is not a regression.
- The mono 4×4 grid (`AristotleTextStyles.fingerprint`, Atkinson Mono) is unchanged and correct.

### MINOR-3: the Light cases in `DialogBarIconsTest` pass on the old code, so they guard nothing alone
`DialogBarIconsTest.kt:56`, `:71`

- Robolectric's default appearance is light bars, so `(true, true)` holds with or without `DialogBarIcons`.
- The Dark cases and the live switch are real guards; they were RED in the builder's scratch copy.
- With the MAJOR-2 fix, the FloatingDialog Light case becomes a real guard.
- The Select-text Light case stays vacuous unless the test first forces dark appearance on the window, or opens on Dark and switches to Light (the reverse of the existing live test).

### MINOR-4: a fixed 14-character limit does not prevent ellipsis at large font scale
`SubPageTopBar.kt:23`, `:40`

- The rule matches the board exactly: `wave2-lib.py:25`, `len(title) > 14` → `.t.two`.
- Checked against today's strings:
  - English ≤14: Notifications 13, Appearance, Language, Security, Stocks, About, Running, Scheduled, What's new. These get 28/36.
  - English >14: Connection & PCs 16, Open-source licences 20, Keep Aristotle running 22, Connection history 18, New scheduled job 17. These get 22/28.
  - Indonesian: "Koneksi & PC" 12 → 28; "Riwayat koneksi" 15, "Lisensi sumber terbuka" 22, "Tugas terjadwal baru" 20, "Biarkan Aristotle tetap berjalan" 32 → 22.
- The longest, "Biarkan Aristotle tetap berjalan", already ellipsizes on a 360 dp phone at 1.0×. The space is about 294 dp after the 48 dp button, gaps and insets; Literata 22 sp is roughly 11 dp per character.
- At font scale ~1.5×, 13–14 character titles at 28 sp ("Notifications", the user's cron job names via `CronScreen.kt:218`) also ellipsize. The old `titleLarge` 22 sp did not.
- TalkBack still reads the full title, and the behaviour follows the board, so this is not a blocker.
- **Suggestion:** pick the style by measured overflow (`onTextLayout { hasVisualOverflow }` → drop to `blockTitle`) rather than by `length`, or at least note the trade-off.

### NIT-1: `SettingsBlocksUiTest` test 1 is named "four blocks" but checks one block edge
`SettingsBlocksUiTest.kt:61`

- It asserts that Connection and Notifications touch and that there is a gap of ≥ 16 px−1 before Appearance. The `16` is in px at the test density, so for 6 dp it depends on the density. Please confirm that `px(16)` is meant as px rather than dp.
- It does not count four blocks, and it does not check Stocks alone or Security+About.
- Cheap to extend: assert a gap before Stocks and before Security.

### NIT-2: `private` → `internal` on `SettingsList` and `AppearanceSection` is acceptable
`SettingsScreen.kt:199`, `:314`

- This is visible within the module only, and its neighbours `RowGroup`, `SettingRow` and `CategoryRow` were already `internal`.
- An `@VisibleForTesting` would record why. Optional.

### NIT-3: the placement test can only fail on a rename, never pass by mistake
`FloatingDialogSourceTest.kt:51-68`

- The regex needs the literal `CompositionLocalProvider(LocalAppLockOn provides appLock)`, and the brace matching runs after strings and comments are blanked.
- Renaming the `appLock` variable gives a false RED, not a false GREEN. It catches the real failure: `AristotleApp(` moved outside the provider, or a second call site.
- Fine as is.

---

## Checks the brief asked for

**1. Behaviour per row vs `HEAD`.**
- Text, click targets, `onClickLabel`, `enabled`, switch values and callbacks (`SwitchRow` still `toggleable(role = Switch)`; channel switches `onCheckedChange = null`), routes and sheets are unchanged. `categorySummary()` is a verbatim extraction.
- `SubHeader` → `RowGroup(title=…)` keeps heading semantics.
- `PcListRow` keeps role, `onClickLabel` and `stateDescription`; it only gains `clip` and the 64 dp height.
- The Update row keeps its progress bar, all `UpdateButton` states and the body text. Its min height goes from `ListItem`'s two-line 72 to 64.
- One difference was found: MAJOR-1, the lost merge.

**2. Look vs board.**
- **List:** a blank-title bar with a square back button; hero `displaySmall` (indent: MINOR-1); four `p8` blocks matching `settingsBlocks`; 64 dp category rows with icon in `onSurfaceVariant` and a chevron; gutter 8 and gap 6; no captions or dividers.
- **Sub pages:**
  - one block per old `RowGroup`, with block titles inside the block (padding 4/12 matches the board);
  - rows use `.rw` 8/12 padding, a 16 dp gap, 56 dp for one line and 64 dp for two (P22);
  - square back button and Literata title, with `.w-top` gap 6 and padding 0 8 0 4 matched.
- **Connection & PCs:**
  - the fingerprint grid stays mono (title style: MINOR-2);
  - addresses are grouped Wi-Fi then Tailscale (`KIND_ORDER`), the last-good address first in each group;
  - the source and "worked" text are unchanged, as the code had them.
- **`SubPageTopBar` spread:** Pair (re-pair only), Running, Cron list, detail and form, Licences, What's new, Battery guide and Connection history all get the new bar with an unchanged signature. Long titles and font scale: MINOR-4.

**3. `DialogBarIcons`.** See MAJOR-2. Restore-on-close and the cast are both safe.

**4. Tests.**
- `SettingsBlocksUiTest` guards geometry only (NIT-1); it does not guard a11y (MAJOR-1).
- `DialogBarIconsTest`: the Dark and live cases are real, the Light cases vacuous (MINOR-3).
- The placement test is sound (NIT-3).
- `internal` is OK (NIT-2).

**5. Scope.**
- Only the listed files changed, plus `tickets.md` (ignored as instructed).
- Stocks settings are untouched: `StocksSettings.kt` is not modified and does not use `RowGroup`/`SettingRow`. The Stocks page keeps `listGutter` and `Spacing.l` through `blocks = page != SettingsPage.Stocks`, and gets only the shared top bar, which is expected.
- `SwitchSheet.kt`'s `SwitchRow` is a separate private composable and is unaffected.
- No unrelated changes.
