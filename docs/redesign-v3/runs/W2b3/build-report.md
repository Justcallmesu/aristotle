# W2b3 build report

## Final status (Q91-a option A applied): gate GREEN
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL, exit 0** (5m 19s).
2087 unit tests, 0 failures, 0 errors, 0 skipped (summed from `app/build/test-results`).

**Q91 fix (spec row Q91-a):**
- `StockColors.kt:30` light `loss` `0xFFB0281E` → `0xFFAF271D`. The class KDoc quotes only "≥ 5.4:1", so no number to change.
- `docs/design/v2/stocks-notes.md:19`: light loss `#AF271D`, light contrast `L 5.75–5.81 / 5.41–5.46` (surface / Low; dark unchanged). HTML mockups and CSS (`base.css`, `wave2-style.css`) keep the old hex, per the PM.
- `StocksSheets.kt:392-393` KDoc figures updated: preview on Lowest 6.44 / 6.50 / 6.44; `onBlock` (`surfaceContainer`) 5.12 / 5.17 / 5.12.
- Tests: grep of `android/app/src` for `B0281E` and the old numbers found no pins. `StockContrastTest` unchanged (threshold still 5.4, no surface dropped).
- `StockContrastTest` re-run alone: passes. Light numbers (gain / loss / flat), my computation with the reviewer's formula:

| Light surface | gain | loss | flat |
|---|---|---|---|
| surface #F5EEDF | 5.754 | 5.806 | 5.755 |
| surfaceContainerLow #F0E7D5 | 5.411 | 5.461 | 5.413 |
| surfaceContainerLowest #FFFBF3 (preview, block) | 6.440 | 6.498 | 6.441 |
| surfaceContainer #EBE1CD (onBlock, not used for stock text) | 5.123 | 5.169 | 5.124 |

  Dark (loss, gain, flat unchanged by this fix; computed with the same formula):

| Dark surface | gain | loss | flat |
|---|---|---|---|
| surface #17130F | 10.558 | 10.037 | 11.059 |
| surfaceContainerLow #1F1A15 | 9.861 | 9.374 | 10.329 |
| surfaceContainerLowest #110E0B (preview) | 10.993 | 10.451 | 11.515 |
| block = surfaceContainerHigh #2D2721 | 8.428 | 8.012 | 8.828 |
| onBlock = surfaceContainerHighest #38312A (not used for stock text) | 7.312 | 6.952 | 7.660 |

  All ≥ 5.4. Correction to the KDoc: the dark-preview figure "≥ 10.4" refers to Lowest, which is correct.
- The scratch RED runs below were done before this colour change; they don't involve `loss`.

Everything below is the earlier stop-state record, kept for the evidence (its "stopped" statements are superseded by the above).

---

# (Earlier) W2b3 build report: STOPPED (brief stop condition hit)

Stop rule: "stop and report if any stock surface besides the preview is below 5.4". It fired. The full gate, the RED runs and
the W2b report corrections were **not** done.

## Blocker
Light `loss` (#B0281E) on `surfaceContainerLow` (#F0E7D5) is **5.3961:1**, under Q91's 5.4. This is not from W2b: the palette and
surface are the same at HEAD. The reviewer's table rounded it to 5.40.

| Light surface | gain | loss | flat |
|---|---|---|---|
| surface #F5EEDF | 5.754 | 5.737 | 5.755 |
| surfaceContainerLow #F0E7D5 | 5.411 | **5.396** | 5.413 |
| surfaceContainerLowest #FFFBF3 (preview, block) | 6.440 | 6.422 | 6.441 |

Dark is fine on every surface checked. `surfaceContainerLow` is where the stock cards sit (`StocksHome.kt:340,416`,
`StockDetailScreen.kt:539,568`, `BriefScreen.kt:81`).

Options for the PM (I did not pick one; each changes the palette or the spec):
1. Darken light `loss` slightly in `StockColors.kt`, e.g. a few steps from `B0281E`; then re-check on Low.
2. Amend Q91's threshold to 5.39, or drop `surfaceContainerLow` from the Q91 surface list.
3. Keep the test but have it skip Low in light. I don't recommend that: it hides a real miss.

## Done in the tree (uncommitted, not gated)
1. **MAJOR-1 colour:** `StocksSheets.kt` `PreviewBlock` now paints `MaterialTheme.colorScheme.surfaceContainerLowest`; KDoc restored with
   the reason (light 6.44 / 6.42 / 6.44, dark ≥ 10.4; `onBlock` is 5.12 / 5.11).
   New `ui/theme/StockContrastTest.kt`: WCAG ratio of `gain`/`loss`/`flat` ≥ 5.4 on `surface`, `surfaceContainerLow`,
   `surfaceContainerLowest`, `AristotleSurfaces.block`, plus whatever colour `PreviewBlock` paints (read from its source, so putting
   `onBlock` back fails it), in light and dark. No stock text sits on `onBlock` today. **Currently RED for light loss on Low (above).**
2. **MAJOR-2 guards:**
   - `FloatingSheetUiTest`: `show(gesturesEnabled, dismissOnOutsideTap, secure)`. New tests: margin tap and scrim tap with
     `dismissOnOutsideTap = false` leave `dismissed == 0` (and no "Close sheet" node); swipe down with `gesturesEnabled = false` does not
     dismiss, with a control swipe that does dismiss when gestures are on; `secure = true` sets `FLAG_SECURE` on the dialog window, default does not.
   - `ui/chat/PromptSheetWindowTest.kt` (Robolectric): the `PromptSheet` dialog window has `FLAG_SECURE` for a sudo prompt, not for clarify or a withdrawn secret.
     Robolectric does expose the dialog window's flags (`ShadowDialog.getLatestDialog().window.attributes.flags`).
   - `FloatingSheetSourceTest`: pins `PromptSheet` passing `gesturesEnabled = false`, `dismissOnOutsideTap = false`, `secure = secret`, and
     the component's mapping of the three parameters (`SecureOn`/`Inherit`, `shouldDismissOnClickOutside`, `sheetGesturesEnabled`, the margin detector gate).
3. **NIT-3:** `StocksSheets.kt` `HoldingPickRow` (`:192`) and the watch-action `ListItem` (`:239`) now `.clip(MaterialTheme.shapes.medium).clickable(...)`;
   import added. Pinned by a `FloatingSheetSourceTest` test.

## Gradle evidence
`./gradlew --no-daemon --offline testDebugUnitTest --tests *StockContrastTest *FloatingSheetUiTest *FloatingSheetSourceTest *PromptSheetWindowTest`:
30 tests, 1 failed (`StockContrastTest` light, loss on Low 5.40). All the new sheet, prompt, secure and ripple tests passed in the real tree.
Not run: `lintDebug`, `assembleDebug`, the full suite (no full gate yet, by PM instruction).

## RED evidence (scratch copy `~/.hermes/profiles/pm/cache/scratch/w2b3red/android`, targeted classes only)
Each mutation was applied in the scratch copy only; the real tree is unmutated.

| # | Mutation | Result |
|---|---|---|
| a1 | M25: `FloatingSheet.kt` `securePolicy = SecureFlagPolicy.Inherit` | `FloatingSheetUiTest > secure true puts FLAG_SECURE on the sheet's own window` FAILED (`:197`); 17 run, 1 failed. `PromptSheetWindowTest` **passed**: the activity's flag from `SecureWhileShown` leaked through `Inherit`. |
| a2 | Same M25, after the fix below | `PromptSheetWindowTest > a sudo prompt's window is secure` FAILED (`:63`); 3 run, 1 failed. The clarify and withdrawn tests still pass. |
| b | `shouldDismissOnClickOutside = true`, margin-tap gate removed, `sheetGesturesEnabled = true` | 3 FAILED of 17: `with gesturesEnabled false a swipe down does not dismiss` (`:190`), `with dismissOnOutsideTap false a tap on the scrim above the block does not dismiss` (`:171`), `with dismissOnOutsideTap false a margin tap does not dismiss and no scrim is offered` (`:158`). |
| c | `PromptSheet.kt` calls `FloatingSheet(onDismissRequest = ...)` with no guard arguments | `FloatingSheetSourceTest > the prompt sheet turns off swipe and outside dismissal and is secure only for a secret` FAILED (`:92`). |
| d | `HoldingPickRow` `.clip(...)` removed | `FloatingSheetSourceTest > the stock sheet rows clip their ripple to the row shape` FAILED (`:101`). (c and d ran together: 10 run, exactly those 2 failed.) |

**Fix from a1:** `PromptSheetWindowTest.show` now wraps the sheet in `CompositionLocalProvider(LocalActivity provides null)`, so
`SecureWhileShown` cannot flag the activity window and only the sheet's own `securePolicy` can set `FLAG_SECURE` on the dialog window
(the assertion already reads `ShadowDialog.getLatestDialog().window.attributes.flags`, the dialog window). Only the test file changed (also copied to scratch); a2 is the re-proof.
Not re-run on the real tree after this edit (needs a green-path run in the gate).
Housekeeping: the first scratch run failed to find `CHANGELOG.md` and `docs/quotes.json` (the build reads `../CHANGELOG.md`, `../docs/quotes.json`), so I copied both next to the scratch `android/`.

## Report corrections (MINOR-1/2) to carry into the final W2b3 report
- The old component already had `windowInsetsPadding(BottomSheetDefaults.windowInsets)` (`HEAD:FloatingSheet.kt:56`); the insets pin is a regression guard, not a RED fix.
- The keyboard is lifted by Material's `imePadding()` at the dialog root, not by the Box's insets.
- The prompt sheet lost drag-handle tap-to-lower (`dragHandle = null`); Back remains the only way to lower it. Accepted: security over convenience.

## Files
Modified: `ui/stocks/StocksSheets.kt`, `FloatingSheetUiTest.kt`, `FloatingSheetSourceTest.kt`.
New: `ui/theme/StockContrastTest.kt`, `ui/chat/PromptSheetWindowTest.kt`. Scratch only: `~/.hermes/profiles/pm/cache/scratch/w2b3_exact.py`.
