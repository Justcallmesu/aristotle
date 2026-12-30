# W2f2 build report: Pair + fingerprint onto wave-2 blocks (look only)

Base HEAD `3f48ad9`. Nothing committed. No stop condition was hit.

## Stop-rule checks
- **Field contrast.** Outlined-field border `outline` on the block colour: light `8A7763` on `FFFBF3` = **4.15:1**, dark `96846F` on `2D2721` = **4.09:1**. Both are ≥ 3:1 (design.md §1). Calculated with `scratch/contrast.py`. The fields have no container fill of their own over the block. This is not rendered: the 4.15 / 4.09 values come from the theme colours, not from the field widget's own drawing.
- No text or control was added, removed or reordered. Only the fingerprint buttons stacked, as the brief allows.
- No shared component beyond `Block` / `BlockSlot` was needed. `FingerprintGrid` is untouched.

## Changes
`ui/pair/PairScreen.kt` (`PairForm` body, `OrTypeItIn`, `PrimaryRow`):
- :177: the page title uses `AristotleTextStyles.pcName` instead of `headlineSmall`. It is plain text with no heading semantics, as at HEAD (the `heading()` I first added was removed in the fix round, see below).
- :189-:205: scan block. `BlockSlot { Block { … } }` holds `ScanButton`, the scan error line (still a polite live region, :199) and "or type it in".
- :207-:221: form block. It holds the address, code (+ help), device name and `StepArea`.
- :223: when the step is `Compare`, `FingerprintCard` is its own `BlockSlot` under the form block. It moved out of `StepArea` (:318 is now `Compare -> Unit`). Order is unchanged: fields, then the comparison.
- :351: "or type it in" is a centred `labelMedium` caption with the same string and colour. The two `HorizontalDivider`s and their import are gone.
- :362: `PrimaryRow` is a full-width `Button`, replacing the end-aligned one. It covers Continue, Pair and Try again. The unused `Row` import was removed.
- The lead text, wordmark, `NoticeBanner`s and the pair `message` line (still a polite live region, under the step area) are unchanged. They are outside blocks and padded `formGutter`, as before.
- `ReplaceDialog` still sits before `PairForm`, so `Mp6bUiSourceTest`'s source pin holds.

`ui/pair/FingerprintCard.kt`:
- :35: `FingerprintCard` is now a `Block`. The old `surfaceContainerLow` medium card is a different colour from the block, so it was not already one. The actions are stacked full width: filled "They match, pair" on top, then "They don't match" as a text button. The busy label and enabled states are kept.
- :92, :125: `FingerprintConfirmed` and `FingerprintFromQr` keep their layout and content. They sit inside the form block, so their fill is now `AristotleSurfaces.onBlock` instead of `surfaceContainerLow`. That keeps them an inset on the block.

New test `test/.../ui/pair/PairBlocksUiTest.kt` (19 tests after the fix round; the first version had 15, not the 20 I first reported, Robolectric, light theme). The pixel checks use a dialog window and sample at 10 dp in from the slot's left edge, as in W2e5. It checks:
- the title is 28 sp / 36 sp `pcName`;
- the scan button, "or type it in", the three fields and Continue are on the block colour, in two blocks with a page-colour gap between them;
- "or type it in" is centred, by position and by `textAlign`;
- there is no `HorizontalDivider` in the pair screen source;
- Continue, Pair and Try again are full width, call their action, and are disabled while busy;
- the 401 state shows the code error and its help line;
- the fingerprint actions are stacked match-over-no-match, full width, each calls its own callback, and both are disabled while busy;
- the fingerprint comparison is a block under the form block;
- `FingerprintFromQr` stays inside the form block;
- the scan error and the pair message are still polite live regions, and the message sits below Continue.

No existing test pinned the old look, so none was edited.

## Single-mutation RED checks
Each mutation is one `sed` expression applied to a scratch copy of `android/`, refreshed from the working tree before each run. The new test class ran, and every mutation made at least one test fail. Raw results are in `~/.hermes/profiles/pm/cache/scratch/w2f2/results.txt`.

| # | Mutation | RED test(s) |
|---|---|---|
| m01 | title style back to `headlineSmall` | title is 28 sp `pcName` |
| m02 | `HorizontalDivider()` added in `OrTypeItIn` | no divider in source |
| m03 | scan `Block` → `Box` | scan button / or / fields / Continue in blocks |
| m04 | form `Block` → `Box` | the same test, plus the fingerprint-below-form and `FingerprintFromQr` tests |
| m05 | `PrimaryRow` not full width | Continue, Pair and Try again width tests. The edit also hit the one-line `ScanButton` at :338, because the `sed` pattern matched both lines. |
| m06 | `PrimaryRow` `enabled = true` | Continue and Pair disabled while busy (the same `sed` also hit `ScanButton`) |
| m07 | "They don't match" not full width | fingerprint actions stacked |
| m08 | match button wired to `onMismatch` | fingerprint actions stacked |
| m09 | "They don't match" enabled while busy | fingerprint actions off while busy |
| m10 | `FingerprintCard` `Block` → `Box` | fingerprint comparison is a block |
| m11 | scan error loses its live region | scan error polite live region |
| m12 | `CodeFieldError.Invalid` maps to the wrong string | refused-code error + help |
| m13 | caption `TextAlign.Start`, first run | **survived**: the test only compared bounds, and the text fills the width |
| m13b | the same mutation after I added the `textAlign` assertion | "or type it in is a centred caption" |
| m14 | pair message loses its live region | pair message polite live region |

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: **BUILD SUCCESSFUL** (6m 15s, exit 0). No `PcStatusPollerTest` / `PcSwitcherTest` flake appeared, so no rerun was needed. Earlier focused runs of `PairBlocksUiTest` and `Mp6bUiSourceTest` were also green.

## Deviations
- **Pair title `heading()`:** none now. I had added it, wrongly (HEAD has none and the brief said not to add one). It was removed in the fix round. Consider it a suggestion for W2R: `StatePages.kt` marks its `pcName` titles as headings, the pair title is not.
- **Fingerprint inset fill:** `FingerprintConfirmed` and `FingerprintFromQr` now use `AristotleSurfaces.onBlock` instead of `surfaceContainerLow`, because they sit inside the form block.
- **Fingerprint card spacing:** the spacing inside `FingerprintCard` uses `blockPadding` horizontally and `l` vertically, like the other blocks. Spacing was not specified in the brief.
- **Fingerprint comparison position:** the comparison is its own block after the form block, not inside it. The form block's fields stay visible above it, as at HEAD.

## Board gaps kept (not built, by the brief)
- `ScanButton` is tonal in code (design.md :347); the board draws it filled.
- Continue is filled in code; the board draws it tonal.
- The removed-by-PC banner block (title line "… removed this phone" + tonal Dismiss) is missing in code. The board's `pair_fail` block also has a title line + body + tonal "Try again", while the code shows only the error text.
- The board draws the fingerprint grid and its actions as two blocks. The code has one card.
- The board's check icon on the "They match, pair" button is not in the code.

## Files
- Modified: `ui/pair/PairScreen.kt`, `ui/pair/FingerprintCard.kt`
- Added: `android/app/src/test/.../ui/pair/PairBlocksUiTest.kt`, this report
- Scratch only: `~/.hermes/profiles/pm/cache/scratch/w2f2/` (copy of `android/`, `CHANGELOG.md`, `docs/quotes.json`, scripts, logs, results), and `scratch/contrast.py`

## Fix round (review `runs/W2f2/review-report.md`)
Test count: the first version of `PairBlocksUiTest.kt` had **15** tests, not the 20 stated earlier in this report. It now has **19**. The two review/scan lines before the correction are fixed above.

Main code: the only edit is removing `Modifier.semantics { heading() }` from the pair title (`PairScreen.kt:177`) and the unused `heading` import. Nothing else changed in main code. `docs/design.md` was not touched.

Test changes (`PairBlocksUiTest.kt`):
1. **M1:** new test "the page title is plain text, not a heading" (`SemanticsProperties.Heading` must not be defined).
2. **m1:** the gap assertion samples a pixel at the page's horizontal centre, 19 dp under "or type it in" (16 dp block padding + 3 dp into the 6 dp gap), and expects the page colour.
3. **m2:** the two button tests no longer claim "off while busy" (renamed "Continue is full width and calls its action" / "Pair is full width and calls its action"). The busy checks stay in their own tests.
4. **m2:** the inset test is split. The scanned case (`FingerprintFromQr`) and the typed case (`FingerprintConfirmed`) are separate tests. Each asserts the inset pixel equals `onBlock` and differs from the block colour.
5. **m3 (M130):** new tests "the scan button calls its action" and "the scan button is disabled while busy".
6. **n2:** the no-divider source pin now covers `PairScreen.kt` and `FingerprintCard.kt`.

Single one-line RED checks (line-addressed `sed`, scratch copy refreshed from the working tree; raw results in `scratch/w2f2/results.txt`, section "Fix round"):

| # | Mutation (one line) | RED test |
|---|---|---|
| f01b | `PairScreen.kt:177` title gets `semantics { set(SemanticsProperties.Heading, Unit) }` (the first attempt, `heading()`, did not compile for lack of an import, so it counts as no result) | title is plain text, not a heading |
| f02 | `PairScreen.kt:187` scan `BlockSlot {` → `BlockItem {` (no 6 dp gap) | the scan-block / form-block test (gap pixel) |
| f03 | `PairScreen.kt:190` `ScanButton(enabled = true, …)` (**exactly M130**) | the scan button is disabled while busy |
| f04 | `PairScreen.kt:190` `onClick = {}` | the scan button calls its action |
| f05 | `FingerprintCard.kt:125` `FingerprintFromQr` fill `onBlock` → `block` | the scanned fingerprint inset test |
| f06 | `FingerprintCard.kt:92` `FingerprintConfirmed` fill `onBlock` → `block` | the typed-in fingerprint inset test |
| f07 | `FingerprintCard.kt:89` `HorizontalDivider()` added to `FingerprintConfirmed` | no divider in the pair screen or fingerprint card source |

Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` after the edits: **BUILD SUCCESSFUL** (6m 22s, exit 0). No `PcStatusPollerTest` / `PcSwitcherTest` failure, so no rerun. No Gradle process is left running.

