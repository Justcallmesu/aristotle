# W2f2 review report: Pair + fingerprint onto wave-2 blocks (look only)

Reviewer: fresh context, read-only. Base HEAD `3f48ad9`; reviewed `git diff android/` (PairScreen.kt, FingerprintCard.kt) and the new
`PairBlocksUiTest.kt`, compared with `git show HEAD:<path>`. Gradle not run. Contrast and the M3 field colours were checked by script and by
`javap` on `material3-android-1.4.0`. Scratch: `~/.hermes/profiles/pm/cache/scratch/w2f2rev/`.

## Verdict: APPROVE-WITH-FINDINGS

Behaviour matches HEAD: texts, order, callbacks, enabled/busy states, error mapping, live regions, focus request and repair mode.
The block look follows the pattern, and the field outline contrast holds on the block colour as the field actually draws it.
There is one scope violation: the `heading()` the brief said not to add. The PM must decide on it before commit; reverting it is a one-line
change. The test file has 15 tests, not 20, and two of its pixel/coverage claims are weaker than they read.

## Findings

### MAJOR

**M1. `heading()` added to the pair title, against the brief.** `ui/pair/PairScreen.kt:179` (and import :42).
- HEAD has no heading semantics on `pair_title`. The build brief (:17-18) says: "if HEAD has no `heading()` do not add one, list it".
- This changes behaviour, not only the look. TalkBack now says "heading" and the title becomes a heading-navigation stop, on a ticket where
  nothing is to be added (W2-Q2a).
- The build report contradicts itself. Line 12 says "The title had no heading semantics at HEAD"; Deviations, line 64, says it was added
  "because HEAD has `heading()`". Line 64 is wrong.
- The consistency argument (`ui/StatePages.kt:52` marks its `pcName` titles) is reasonable, but it is the PM's call. No test pins it either way.
- Fix: drop `.semantics { heading() }` and list it as a gap/suggestion. Or the PM ratifies it explicitly in the ticket/commit. In that case
  add one test assertion so it is pinned.

### MINOR

**m1. The "gap between the two blocks" assertion passes because of the block's corner, not the gap.**
`PairBlocksUiTest.kt:192` (with `betweenSlots` :161).
- The sample y is `(or.bottom + (or.bottom + 22 dp)) / 2` = `or.bottom + 11 dp`. The scan block's Column has 16 dp bottom padding
  (`PairScreen.kt:191`), so that point is still inside the scan block, 5 dp above its bottom edge.
- At x = 10 dp in from the block edge with a 28 dp `BlockShape`, the point lies outside the rounded corner (distance from the corner centre
  ≈ 29.2 dp > 28). It reads the page colour whether a 6 dp gap exists or not.
- A mutation that removes the `BlockSlot` gap would survive this assertion.
- Fix: sample at `or.bottom + 16 dp + 3 dp` (inside the 6 dp gap). Or sample at the page's horizontal centre, so the corner cannot matter.
- The fingerprint-block gap check (:289) samples at name.bottom + 19 dp, which is inside the 16..22 dp gap, so that one is genuine.

**m2. The test count and coverage claims are overstated.** Build report :25 and review brief :21 say 20 tests;
`PairBlocksUiTest.kt` has **15** `@Test`s (`grep -c @Test`).
- Test names promise more than they check:
  - `Continue is full width, calls its action and is off while busy` (:212) and `Pair is full width, … off while busy` (:228) do not test busy.
    Separate tests do that.
  - `the scanned fingerprint and the matched fingerprint stay inside the form block` (:294) renders only `scanned = true`.
    `FingerprintConfirmed` (manual path) is never rendered.
- The `surfaceContainerLow` → `AristotleSurfaces.onBlock` change on both insets (`FingerprintCard.kt:92`, `:125`) is not pinned by any test.
- Fix: correct the count in the build report, rename or split the two button tests, add a `confirmed(scanned = false)` case, and assert the
  inset fill is `onBlock` by pixel.

**m3. Nothing guards the scan button now that it sits inside a block. The m05/m06 RED runs were two-line mutations.**
- The `sed` for m05 and m06 also changed `ScanButton` (`PairScreen.kt:338`; build report :48-49, scratch `results.txt`). The tests went RED
  only because of the `PrimaryRow` half.
- On its own, `ScanButton(enabled = true)` would survive. No test (new or existing) asserts that Scan is disabled while busy, and
  `calls.scan` is counted (:98) but never asserted.
- These are HEAD behaviours this change moved, and they are in the brief's invariants ("enabled/busy state").
- Fix: one test, Scan calls `onScan` and is disabled while busy. Re-run m06 on the `ScanButton` line alone.

**m4. `ui.pair` now imports a layout helper from a feature package.** `PairScreen.kt:59` imports `ui.stocks.BlockSlot`; this is its first use
outside `ui/stocks`.
- The brief sanctioned `BlockSlot`, so this does not block. But the pairing flow now depends on the Stocks package.
- Suggestion (not in this ticket): move `BlockSlot`/`BlockItem` (`ui/stocks/StockDetailScreen.kt:266`, `ui/stocks/StocksHome.kt:210`)
  into `ui/components` next to `Block`. Record it in `docs/suggestions.md`.

**m5. design.md no longer describes the code.** `docs/design.md:346-349` still says: fingerprint card `medium`/`surfaceContainerLow`,
actions "They don't match" then "They match", manual entry "below a divider".
- The new KDoc `FingerprintCard.kt:33` cites "design.md §5" for the block + stacked buttons, which design.md does not say.
- The workers were not allowed to edit design.md, so the PM should update :346-349 when committing, or log it for W2R.

### NIT

**n1.** The step decision is made in two places: `PairForm` skips `StepArea` for `Compare` (`PairScreen.kt:215`), and `StepArea` keeps a
dead `is PairStep.Compare -> Unit` branch (:318) with a comment. The branch is needed for `when` exhaustiveness, so it is acceptable. A
cleaner option is to make the `Compare` decision once, e.g. `PairForm` uses one `when (state.step)` to choose between the form block's
step area and the fingerprint slot.

**n2.** `no divider is drawn in the pair screen source` (:206) is a source-only pin and does not cover `FingerprintCard.kt`. The brief asked
for this form, so it is acceptable; noted as a weak pin.

**n3.** The form-block and fingerprint-block Columns use `vertical = Spacing.l` (16 dp), not `Spacing.blockPadding` (20 dp) as in `ChartBlock`.
Other wave-2 blocks also vary (`SessionsScreen.kt:602` uses the same 16), so this is consistent enough. Mention it only if W2R normalises
block padding.

## Checks against the review brief

1. **Behaviour (HEAD vs working tree)**
   - **Texts:** every string resource is unchanged. Title, lead, scan label, scan errors, "or type it in", field labels/help/errors,
     `code_error_help` (still under the code field when `CodeFieldError.Invalid`), step labels (Continue/Connecting…, Pair/Try again/Pairing…),
     fingerprint title/body/match/no-match and the busy "Pairing…", and the message texts incl. `pair_message_wrong_pc`.
   - **Error mapping:** `addressErrorText`, `codeSupportText`, `scanErrorText` and `messageText` are untouched. The Unavailable scan error is
     still `onSurfaceVariant`; other scan errors are still `error`.
   - **Order:** wordmark or repair banner → notice → title → lead → scan button → scan error → "or type it in" → address → code (+help) →
     device name → step area (Continue, or the Confirmed inset + Pair/Try again) or the fingerprint comparison → message. Same as HEAD.
     The comparison moved from the end of the form column into its own slot directly after it, and the message moved from the form padding
     to its own padded line after the last block. Both keep their position in the sequence.
   - **Reading/focus order:** everything stacks vertically, with nothing side by side across blocks. `Block` is an M3 `Surface`, as the
     HEAD fingerprint card already was. So TalkBack and keyboard traversal order is unchanged.
   - **Enabled states:** fields, Scan, PrimaryRow and both fingerprint buttons are still `!busy`.
   - **Callbacks:** onScan, onContinue, onPair, onFingerprintMatches and onFingerprintMismatch are unchanged.
   - **Live regions:** the scan error (:199), the message (:240) and `NoticeBanner` are still Polite.
   - **Focus:** `LaunchedEffect(state.scanError)` → `addressFocus.requestFocus()` and the `focusRequester` on `AddressField` are unchanged.
   - **Repair mode:** `SubPageTopBar`, `BackHandler` and `NoticeBanner(repair.note)` are unchanged.
   - **Replace dialog:** unchanged.
2. **Additions/removals**
   - `heading()` (M1).
   - No other semantics change. Keyboard/IME options and field types are unchanged.
   - Touch areas: the Continue/Pair/Try again and fingerprint buttons are now full width, as the brief asked.
   - The message line gained 8 dp vertical padding, but it is not clickable.
   - The fields are 16 dp narrower (block gutter 8 + padding 20 versus the form gutter of 20). Height and touch area are unchanged.
3. **Look**
   - **Slots:** the scan, form and fingerprint blocks use `BlockSlot` (8 dp gutter, 6 dp gap) with `Spacing.blockPadding` (20 dp)
     horizontally, so the text sits at 28 dp. That matches the pattern.
   - **Outside the blocks:** the lead text, title, banners and message stay at the 20 dp form gutter, as the board draws them
     (`wave2-pair.py:17`, `padding:0 20px`).
   - **Field outline**, verified in material3 1.4.0 bytecode:
     - `OutlinedTextFieldTokens.OutlineColor` = `ColorSchemeKeyTokens.Outline`, and the default container colours are `Transparent`.
     - The app sets no `OutlinedTextFieldDefaults.colors` override for these fields.
     - So the drawn border is `outline` directly on the block. Recomputed: light 8A7763 on FFFBF3 = **4.15:1**, dark 96846F on 2D2721 =
       **4.09:1**. The worker's numbers are correct, and light improves on HEAD (3.71:1 on `surface`).
     - Error border (6.33 / 8.68) and focused border (12.71 / 10.35) also pass.
   - **Insets:** `FingerprintFromQr`/`FingerprintConfirmed` on `onBlock`: `onSurfaceVariant` text there is 6.41 (light) / 6.82 (dark).
   - **No pills:** `ButtonShape` is 12 dp on ≥40 dp buttons, `BlockShape` is 28 dp on blocks well over 56 dp, insets are `medium` 16 dp.
     No `CircleShape`/50%.
   - **Clipping at 360 dp / large text:** everything is inside the existing `verticalScroll`, with the repair top bar outside it as at HEAD.
     - Block content width at 360 dp is 304 dp. HEAD's fingerprint card content was 288 dp, so the 4×4 grid has more room than before.
     - Titles and labels wrap.
     - Nothing new can clip horizontally. Not rendered at 2× font by me (code reading only).
4. **`FingerprintGrid`**
   - Untouched (`FingerprintCard.kt:65-85`, identical to HEAD apart from its line number).
   - `SettingsConnection.kt:151` still calls it inside its own Settings layout, so the Settings look is unchanged.
5. **Tests**
   - What holds: the RED list in `results.txt` matches the report for m01-m14. m13 survived at first, was fixed by asserting `textAlign`, and
     m13b went RED. Pixel checks sample at 10 dp inside the slot as in W2e5.
   - Weak spots: m1, m2, m3, n2 above.
   - No existing test renders `PairContent`. The `PairScreen.kt` source pins (`Mp6bUiSourceTest`, `PcSettingsUiTest:282`,
     `FloatingDialogSourceTest:82`) target `ReplaceDialog`/imports that did not change.
   - Gate: I did not re-run it. The build report records `lintDebug testDebugUnitTest assembleDebug` exit 0, and the PM is re-running it.
