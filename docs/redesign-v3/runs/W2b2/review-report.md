# W2b2 review: every AlertDialog moved onto the shared FloatingDialog

Reviewer: fresh context, read-only. Base `b946625` plus the uncommitted W2b2 diff (11 call-site files, the new
`ui/components/FloatingDialog.kt` with its 2 test files, and 4 updated tests). I did not run Gradle. Library behaviour was
read with `javap` from material3 1.4.0 and compose-ui 1.11.4 in `~/.gradle/caches`. The PM's mutation markers in
`FloatingDialog.kt` (`/*M31*/` was present while I read it) were ignored. All line numbers below come from the clean
version.

## Verdict: **APPROVE-WITH-FINDINGS**

No BLOCKER or MAJOR. All 12 dialogs keep their text, callbacks, `enabled` rules, arm timers, validation, keyboard actions
and Back / outside-tap flags. The component matches the board: `--raised` via `Block`, 28 dp, 20 dp inset, padding
24/20/12, `headlineSmall` set in Literata 24/32 W500, `bodyMedium` set in Atkinson 14/20 `onSurfaceVariant`, buttons
right-aligned 8 dp apart, destructive buttons in `error`. Nothing in the pairing or secret-prompt paths changed
(`PromptSheet.kt` is not modified). The findings are one small behaviour change (tapping beside the dialog), test gaps
against the brief, one inaccurate keyboard claim, and a spec wording conflict.

## Findings

### MINOR-1: A tap in the 20 dp side gutters no longer dismisses a dismissable dialog
`FloatingDialog.kt:52,55`. With `usePlatformDefaultWidth = false`, compose-ui 1.11.4 makes the dialog window full width
(`DialogLayout.updateProperties`: width -1, height -2). The 20 dp gutter is `padding` inside the composed content, so
the content root is the full screen width. `DialogWrapper.onTouchEvent` dismisses only when
`!DialogLayout.isInsideContent(event)`, and `isInsideContent` tests against the bounds of that root (`getChildAt(0)`), so
a tap on the scrim next to the block counts as inside and does nothing. The old `AlertDialog` used a wrap-content window,
and a tap beside it was a real outside tap. Back, Cancel and taps above or below the block still work, so this is a small
regression for Unpair, Delete address, Rename and the rest.

`FloatingDialogUiTest.kt:144-159` cannot see it: it taps at (-50, -50), outside the window altogether.

Fix: report the gutter outside the measured content. For example, use a `layout {}` modifier that measures the Block at
`maxWidth - 2 × Spacing.xl` and reports that width, then check in Robolectric that `DialogLayout` centres it. Or accept
the change explicitly. Either way, add a test that taps at x = 10 dp, y = the block's centre.

### MINOR-2: No test pins any real dialog's Back / outside-tap rule (brief item 4)
The brief asked for "at least Unpair and one non-dismissable dialog… say which". `FloatingDialogUiTest` tests only the
component with its two flags. The one non-dismissable rule in the app, `dismissOnClickOutside = false` in
`CrashDialog.kt:50`, can be deleted and every test stays green (`grep dismissOnClickOutside` in `src/test` finds only the
component test). The same is true for Unpair's defaults. This was not pinned before W2b2 either, but this ticket was the
place to do it. A one-line source pin per call site, or a Robolectric test of `CrashReportDialog`, closes it. The build
report should also name the non-dismissable dialog, which is Crash: outside tap off, Back on.

### MINOR-3: The keyboard mechanism is described wrongly, and `imePadding()` is pinned as if it does the work
`FloatingDialog.kt:32-33` (KDoc: "the block rises above the keyboard") and `build-report.md:85` ("Compose's dialog window
uses adjustResize"). In compose-ui 1.11.4, `DialogWrapper.updateParameters` sets soft input mode **0 (unspecified)** when
`decorFitsSystemWindows = true`, which is the default here (checked in the `DialogProperties(Boolean, Boolean, Boolean)`
bytecode). It uses ADJUST_RESIZE / ADJUST_NOTHING only when `decorFitsSystemWindows = false`. `DialogLayout` also passes
insets through untouched in that mode. So the system's positioning of the floating window is what keeps the Rename
fields visible, exactly as with the old `AlertDialog`. `imePadding()` is most likely a no-op: the overlap is 0 once the
window has moved. It is not harmful, and because it sits before the Surface it never paints a tall block.

There is no regression versus HEAD, but the comment and `FloatingDialogSourceTest.kt:49` present `imePadding()` as the
guarantee. Reword the KDoc, and keep the device check of both Rename dialogs on the QA list. Nobody has verified the
keyboard case: no adb, and Robolectric does not simulate the IME.

### MINOR-4: Spec W2-Q4 literally says "dialogs unchanged"
`docs/redesign-v3/spec.md:36` reads "…; dialogs unchanged." The build brief quotes it as "dialogs follow the same block
language", which is the board's group text (`wave2-sheets.py:117`, option `d` "Dialogs (same in A and B)"). W2b2 follows
the board, and "unchanged" most likely meant "the same in A and B". As written, though, the spec row contradicts this
ticket, and a later reviewer could revert W2b2 on its strength. This is a PM doc fix, not a code fix. Suggested wording:
"dialogs take the board's block look (same in A and B)".

### NIT-1: Unused import
`ui/pair/PairScreen.kt:56` imports `DialogButton`, but `ReplaceDialog` does not use it. If the PM keeps Replace as it is,
drop the import. Alternatively, Replace's Cancel (`:146`) could become `DialogButton`: it looks the same and reads
consistently.

### NIT-2: The source test's caller list leaves out a changed file
`FloatingDialogSourceTest.kt:58`: the "no caller draws a confirm in error itself" check lists 5 files but omits
`StocksSheets.kt`. That file is exactly where the old code drew `Text(..., color = MaterialTheme.colorScheme.error)` by
hand. Add it, and match `colorScheme.error` in general, not only `contentColor = …error`.

### NIT-3: Gap above the buttons is 12 dp, the board shows 10
`FloatingDialog.kt:72`. The board's last `<p>` has `margin-bottom: 10px` before `.brow`; the code uses `Spacing.m` = 12
dp. That is on the 4 dp grid and invisible in practice. Leave it unless the PM wants pixel parity.

### NIT-4: No UI test for a long body
`Mp6cSweepTest.kt:157` pins the literal source string `weight(1f, fill = false).verticalScroll(...)`. The behaviour,
title and buttons staying on screen while the body scrolls, is correct by construction: `DialogLayout` measures with a
bounded max height (`getMaxDialogHeightExcludingInsets`), so `weight` applies. Still, nothing exercises it. Consider a
Robolectric test with about 60 lines of body text that asserts the confirm button `assertIsDisplayed()`.

## Checks against the brief

1. **Behaviour per dialog** (each compared against `git show HEAD:<file>`): no text changed, no callback changed, and the
   `enabled` rules are kept: Rename PC `canSave`, Unpair `next != null`, session Rename `!busy && isNotBlank` and Cancel
   `!busy`, Model and Stop `armed`, Cron `armed`. The `onDone` keyboard actions are unchanged.
   - M3 1.4.0 `AlertDialog` passes its `DialogProperties()` straight into `BasicAlertDialog`. The defaults are Back true,
     outside true, secure policy Inherit. `FloatingDialog` uses the same defaults and only adds
     `usePlatformDefaultWidth = false`. So, apart from MINOR-1, every dialog dismisses exactly as before. Crash still
     ignores outside taps and still dismisses on Back.
   - The Crash dialog is composed only in `AristotleApp.kt:131`, under `AristotleTheme` (`MainActivity.kt:61`), and
     `MainActivity` is the only `setContent`. The dialog composition inherits `LocalDarkTheme` and the colour scheme.
   - Pairing: `ReplaceDialog` lost only `shape = extraLarge`; its actions are unchanged. No security-relevant change.
2. **Look:**
   - `Block` = `BlockShape` 28 dp + `AristotleSurfaces.block` (light `surfaceContainerLowest`, dark `surfaceContainerHigh`),
     which is exactly `--raised` (`wave2-mockups.html:34,43`).
   - Spacing tokens: `Spacing.xl` 20 dp (gutter and sides), `xxl` 24 dp (top), `m` 12 dp (bottom), `s` 8 dp (gap).
   - Fonts: `headlineSmall` is Literata 24/32 W500, matching `.dlg h4` (500 24/32 display). Button text is `labelLarge`,
     Atkinson 14/20 W600, matching `.btn`. `ButtonShape` 12 dp = `--r-btn40` soft.
   - **Emphasis:** Save, Send, Switch and Continue now look like Cancel apart from position and label. That is the board's
     and Material's standard dialog pattern, and the confirm stays rightmost. Stop's red fill became red text, matching
     `.btn.err`. No primary action now reads like Cancel in a way that matters.
   - **Replace-PC keeping filled / tonal (PM decision):** agree. It is a three-way choice with a recommended action and no
     board counterpart, and flattening it to three text buttons would remove the hierarchy the user needs there.
     `Mp6bUiSourceTest` already pins it.
3. **Long text and Rename:**
   - The scrollable body with `weight(1f, fill = false)` inside a content-wrapping Block works: the max height is bounded,
     so title and buttons stay and the body scrolls.
   - The fields sit inside the scroll region. A focused field is brought into view by the scroll container, as with the
     old Rename PC.
   - Nested scroll is safe: `StopProcessDialog`'s command box applies `heightIn(max)` before its own `verticalScroll`, so
     it never gets an infinite height constraint (`StatusStack.kt:331`).
   - For the IME, see MINOR-3.
4. **Tests:**
   - `FloatingDialogSourceTest`: the `(?<!\w)AlertDialog\(` regex also catches fully qualified calls and excludes
     `BasicAlertDialog`. It is good apart from NIT-2.
   - `FloatingDialogUiTest`: it measures the inset, radius and colour (light theme; dark is covered through
     `V3ThemeTokensTest` and the shared Block), the button colours from `TextLayoutResult`, and the flag pass-through. A
     swapped flag pair would fail it. The build reports RED evidence for these.
   - `PromptSheetWindowTest`: `SecureWhileShown()` is called only at `PromptSheet.kt:341`, and only it writes
     FLAG_SECURE to the activity window, because the sheet's Inherit policy copies the flag the other way. Deleting it
     fails the first `assertTrue` of `the activity window is secure while a sudo prompt shows…`. The clarify → secret test
     runs with `LocalActivity = null`, so only `secure = secret` (`PromptSheet.kt:108`) can flag the sheet window. It
     fails if the sheet's policy is fixed at first composition or hard-coded to false.
   - Old pins: `PcSettingsUiTest`, `Mp6cSweepTest` and `ChatRd5cSourceTest` were changed only as far as the move required.
     `ChatRd5cSourceTest` needs `FloatingDialog` in the window regex, otherwise the Model and Stop window checks would lose
     their anchor. None of them was weakened.
5. **Flaky `LinkManagerTest` / `PcSwitcherTest`:** both are pure-JVM data tests (`data/`). They have no Robolectric
   runner and no `ui` imports, and they use real-time `runBlocking` / `withTimeout`. This diff touches only `ui/` code
   and `ui/` tests, so nothing in it reaches them. `PcSwitcherTest` already had a flake loop in MP4
   (`docs/multi-pc/runs/MP4/pm-gate-mut-multipc-MP4.sh:17`). The only conceivable link is extra CPU load from 8 more
   NATIVE-graphics Robolectric tests in the same Gradle run. That is a timing-margin problem in those tests, not a W2b2
   defect.

## FYI
- `ui/chat/MessageActions.kt:280` (`SelectTextScreen`) is the only remaining raw `Dialog(` call. It is a full-screen view,
  not an alert dialog, so it is correctly out of scope.
- `FloatingDialog` uses the `Inherit` secure policy, the same as the old dialogs. When Q-AL1 (secure every sheet and
  dialog window under the app lock) is built, `FloatingDialog.kt:49-53` is now the single place to change for dialogs.
