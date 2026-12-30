# W2e2 review 2: fix round (fresh context)

Base `5f8d5ee`. I read `review-report.md`, `fix-brief.md` and the "Fix round" section of `build-report.md`, then compared the
working tree with `git show HEAD:`. This is a read-only review and I did not run Gradle, so the gate result is the PM's. Paths
are under `android/app/src/main/java/io/github/justcallmesu/aristotle/` unless another path is given. Test paths are under
`android/app/src/test/java/io/github/justcallmesu/aristotle/`.

## Verdict: APPROVE-WITH-FINDINGS

There is no BLOCKER and no MAJOR. Every finding from review 1 that was sent to the fix round is fixed, and the stale notice
behaves as it did at HEAD. One finding should still be fixed in this ticket. The rebuilt stale notice is a 28 dp-radius `Block`
only 48 to 56 dp tall, so it is drawn as a pill (MINOR-1). That is the same design.md "no pills" break that the PM made
must-fix for the partial note, and HEAD did not have it. The fix is one line. The other findings are about test strength.

## 1. Review-1 findings sent to the fix round
| Item | Status | Evidence |
|---|---|---|
| MINOR-1 partial note was a pill | Fixed | `ui/stocks/ScreenerScreen.kt:117` uses `QuietBlock(...)`. `QuietBlock` → `RowGroup` → `QuietRow` (`SettingRowLayout(twoLine = false)`, 56 dp) gives a 72 dp block, and 28 < 36. |
| MINOR-2 stale notice off the 28 dp line, not a block | Fixed, but see MINOR-1 below | `:313-315` is `BlockSlot { Block { Row(start = Spacing.blockPadding) } }`. The icon is at 8 + 20 = 28 dp, the same as the `OfflineLine` icon (`:342`, 8 + 20). |
| MINOR-3 board-vs-code list | Fixed | `build-report.md:72-77` adds the "Nothing matched" type and paragraphs, chip set and wrapping, subline, the code-only elements, and the bottom padding. |
| MINOR-4 untested branches | Fixed | `ScreenerBlocksUiTest.kt:279` (Loading with a problem), `:288` (Empty+All with flags), `:224` (NoBars arguments 80 / "16:20"). |
| NIT-1 report TalkBack / path / padding | Fixed | `build-report.md:30` (two stops, as at HEAD), `:50` (path), `:77` (`l` → `xxl`). |
| NIT-2 visibility and name | Fixed | `ModeChoice` `:378` and `FilterRow` `:394` are `private` again. `ScreenerPageBody` is `internal` (`:137`). The other `PageBody` left in the tree is `private` in `ui/chat`, so it cannot collide. |
| NIT-3 assertion that could not fail | Fixed | `ScreenerBlocksUiTest.kt:223` checks the clickable button node's left edge `== 28 dp`. Semantics are applied after the button's outer padding, so the check can fail. |

## 2. The rebuilt `StaleNotice` (`ui/stocks/ScreenerScreen.kt:302-336`) compared with HEAD
I compared it line by line with `git show HEAD:…/ScreenerScreen.kt` (HEAD `:308-344`):
- **Texts**: kept. The words are the `text` parameter, the call site is unchanged (`:121`), the countdown is `screener_scan_in` and
  the button label is `screener_scan_now`.
- **Countdown**: kept. The `LaunchedEffect(state.cooldownUntil)` do/while loop and `left = state.scanWaitSeconds(now)` are
  byte-identical.
- **Scan now**: kept. It is still `TextButton(onClick = onScan, enabled = state.canScan(now), shape = ButtonShape)`.
- **Live region (TSC3b MINOR-6)**: kept. There is exactly one `liveRegion`, on the words `Text` (`:323`), with the comment kept.
  The countdown and the button are outside it.
- **Icon**: kept. `ic_info`, 18 dp, `onSurfaceVariant` tint, `contentDescription = null`.
- **Colours**: the words are `onSurface` and the countdown `onSurfaceVariant`, as before. Every colour is explicit, so the
  content colour of the new surface changes nothing. The background moved from `surfaceContainerHighest` with `shapes.medium`
  (16 dp) to `AristotleSurfaces.block` with `BlockShape` (28 dp). The brief asked for this ("like the offline line").
- **TalkBack**: kept. `Block` is a non-clickable M3 `Surface`, the same as HEAD's `Surface`, so the traversal group and the
  stops (the words, the countdown, the button) are the same.
- **Horizontal position**: the icon is at 28 dp and the words at 58 dp. These are the same absolute positions as at HEAD
  (16 + 12), and the icon is on the line `OfflineLine` uses. The only vertical difference from HEAD is look: there is no 4 dp
  above, and the slot adds 6 dp below.

## 3. Partial note / `NoteBlock`
`NoteBlock` has no references left in `src/` (grep). The partial note uses the canonical `QuietBlock` (`AlertsScreen.kt:72`). I
checked every import in `ScreenerScreen.kt`: `Surface` (`:102`), `Spacer`/`height` (`ChoiceBlock`) and `Note` (`Footer`) are
all still used. No dead code is left.

## 4. `StaleNoticeSourceTest.kt` change
The change is needed. At HEAD the test located `private fun StaleNotice(` and the `Surface(` header. Both are gone: the
function had to become `internal` for the render test, and the `Surface` became `Block`. Without the change,
`indexOf("Surface(")` returns -1 and the test throws. These checks are kept: one `liveRegion`, none in the countdown/button
part, and the exact `semantics { liveRegion = LiveRegionMode.Polite }` statement. The "not on the whole notice" check now looks
at the `Row(` header. That is one of the three wrappers around the whole notice, so the guard is a little weaker (MINOR-2).

## 5. New tests in `ScreenerBlocksUiTest.kt`
- `:279` Loading with a problem guards what it claims. Dropping `problem?.let { stocksErrorText(it) } ?:` leaves no error-text
  node and shows "Loading", so the test goes RED.
- `:288` Empty+All with flags guards what it claims. Dropping `|| flags.isNotEmpty()` at `ScreenerScreen.kt:170` removes the
  footer, so `onNodeWithText("Change in settings")` fails. The text "Settings" in the state block does not contain
  "Change in settings" as a substring, so it cannot satisfy that lookup.
- `:224` NoBars: count 80 and the "16:20" fallback are pinned by the exact string.
- `:223` button bounds: see NIT-3 above.
- `:299` partial note: the source pin (`:367`) checks that the screen uses `QuietBlock`, and the render checks `QuietBlock`
  itself. The height threshold is loose (NIT-1).
- `:308` stale notice:
  - the block pixel catches `Block` → `Column`;
  - the words at exactly 58 dp catch `BlockSlot` → `Column` and a change to the icon start;
  - the click catches `onScan` → `{}` and a disabled button.
  - It does not check the notice's height, which is why MINOR-1 is green.

## 6. Scope
The only diff against HEAD is the expected one: `ScreenerScreen.kt`, `ScreenerParts.kt` (`CandidatesBlock`, from round 1),
`StaleNoticeSourceTest.kt` and the new `ScreenerBlocksUiTest.kt`. `tickets.md` and `suggestions.md` are the PM's. No string,
ViewModel, navigation or data change. Home's `ScreenerHomeSection`, `CandidateRow`, `StateBlock` and `Note` have no diff lines.

## Findings

**MINOR-1: the rebuilt stale notice is a pill (design.md:126, Q174 "no pills").** Location: `ui/stocks/ScreenerScreen.kt:314-315`.
- The `Row` has only start/end padding. Its height is the larger of the words (20 dp per line plus `Spacing.s` above and below)
  and the `TextButton`, which is 48 dp because of `minimumInteractiveComponentSize`.
- One line of words gives a **48 dp** block and two lines give **56 dp**. `BlockShape` is 28 dp, so the corners are clamped to
  24 dp (a full stadium) or are exactly half the height. Either way it is a pill. Only three lines escape.
- When does this happen?
  - English "Yahoo refused the 10:45 scan. Showing prices as of 10:20." on a ~411 dp phone with no cooldown gets ~245 dp of
    width and wraps to two lines.
  - Landscape or a tablet gives one line.
- HEAD drew this notice with `shapes.medium` (16 dp) and had no pill. The offline line avoids it because it has `vertical = Spacing.s`
  inside the block (8 + 48 + 8 = 64 dp or more).
- The test at `ScreenerBlocksUiTest.kt:308` renders on Robolectric's narrow default screen. There the sample text wraps to three
  lines, and the height is never checked, so the test cannot see this.
- **Fix**: add `vertical = Spacing.s` to the `Row` padding at `:315`, as `OfflineLine` does. A one-line notice is then 64 dp, and
  28 < 32. Add a render check with a short one-line text that asserts `slot.height - blockGap > 56 dp`.

**MINOR-2: `StaleNoticeSourceTest` no longer checks the outer wrappers.** Location:
`ui/stocks/StaleNoticeSourceTest.kt:26-27`.
- The "not on the whole notice" check looks only at the `Row(` header.
- Moving the live region to `Block(modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })`
  passes every assertion:
  - the count stays 1;
  - the countdown part is untouched;
  - the `Row` header has no live region;
  - the exact statement string is still present.
- At HEAD the checked header (`Surface`) was the outermost wrapper, so this move was caught.
- **Fix**: check the whole header part instead, e.g. `body.substring(body.indexOf("BlockSlot"), body.indexOf("Icon("))` must
  not contain `liveRegion`. Or assert that the single `liveRegion` sits between `text,` and `left?.let`.

**NIT-1: the partial-note height threshold is loose.** Location: `ScreenerBlocksUiTest.kt:304`.
- `slot` is the tagged box around `QuietBlock`, so it includes the 6 dp `blockGap`. A 50 dp block passes even though it is a
  pill (28 ≥ 25).
- It still went RED on the old 40 dp `NoteBlock` (46 < 56).
- Assert `slot.height - px(6) > px(56)`.

**NIT-2: the stale render test names the icon but does not assert it.** Location: `ScreenerBlocksUiTest.kt:308,314`. The icon is
only implied by the words at 58 dp. That is enough to catch the icon-start mutation, but the name says more than the test
checks.

**NIT-3: the build report still uses round-1 names.** Location: `build-report.md:12,15,32`. These lines still list `NoteBlock`,
`PageBody` and `ModeChoice`/`FilterRow` as `internal`. The Fix round section corrects them, but the Changes section reads as
current.

**NIT-4: the test imports are out of order.** Location: `ScreenerBlocksUiTest.kt:27,37`. `onAllNodesWithText` sits after
`onNodeWithText`, and `StocksError` sits before `ScreenerBody`. This is the same kind of issue as S39.

**FYI**
- I could not see the scratch mutation files (`scratch/w2e2/` has been pruned), so the 13 REDs listed are the builder's claim.
  Reading the tests, I agree that each listed mutation would go RED.
- The fix round adds no new duplicate helper. `StaleNotice` becoming `internal` is only for the render test, like the other
  W2d–W2e `internal`s.
