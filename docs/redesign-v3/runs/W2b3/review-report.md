# W2b3 review report (fresh context, read-only)

Scope: the uncommitted W2b+W2b3 diff on HEAD `cbd92b8` (`tickets.md`, `spec.md`, `suggestions.md` ignored except spec row
Q91-a). I checked it against `W2b/review-report.md`, `W2b3/build-brief.md`, `W2b3/build-report.md`, spec Q91-a,
`docs/v2-stocks/spec.md` Q91 and `docs/spec.md` Q51.

How I checked:
- I did not run Gradle. I saw no `/*M2x*/` markers in the files I read.
- Material3 1.4.0 behaviour comes from the `javap` dumps under `scratch/w2brev/m3`.
- Contrast was recomputed with WCAG 2.x (`~/.hermes/profiles/pm/cache/scratch/w2b3rev/contrast.py`), using hex values
  read from `Color.kt` and `StockColors.kt`.
- The test XMLs in `app/build/test-results` (written 20:07 today) show green runs: `PromptSheetWindowTest` 3/3,
  `StockContrastTest` 3/3, `FloatingSheetUiTest` 14/14, `FloatingSheetSourceTest` 10/10. I did not produce these runs.

## Verdict: APPROVE-WITH-FINDINGS

- Both W2b MAJORs are closed, and NIT-3 is closed.
- There is no regression in the secret prompt.
- What remains is one MINOR (a test gap in Q51, present before this change) and some NITs.

## Check 1: W2b MAJOR-1 / Q91: closed

**The preview colour.** `StocksSheets.kt:397` `PreviewBlock` paints `colorScheme.surfaceContainerLowest` again. The KDoc
(`:390-393`) gives the reason, and its numbers are right.

**`StockContrastTest` computes real WCAG contrast:**
- sRGB linearisation (`:17`), relative luminance with the 0.2126 / 0.7152 / 0.0722 weights (`:19`), and (L1+0.05)/(L2+0.05) (`:21-24`).
- The 0.03928 knee is the WCAG 2.0 value. No 8-bit channel falls between 0.03928 and 0.04045, so the results match 2.1 exactly.
- Black on white checks out at 21:1 (`:74-77`).

**The colours come from the real theme, not copied hex:**
- the schemes are `AristotleLightColors` / `AristotleDarkColors`, the ones `AristotleTheme` uses (`Theme.kt:45`; there is
  no dynamic colour);
- the palettes are `StockColorsLight` / `StockColorsDark`;
- the block colours go through `blockSurfaces()`, the same function `AristotleSurfaces` calls.

**Both themes are tested, and the bound is still 5.4** (`:15`).

**Surface coverage, checked against my own grep of every `AristotleStockColors` use:**

| Stock text call site | Sits on | Tested |
|---|---|---|
| Detail price header `StockDetailScreen.kt:275`, chart readout `:383,:402` | `surface` (screen) | yes |
| Watch rows, holding rows, candidates, track-record average (all in `GroupedRows`); holdings, news and section cards; the verdict word (`AnalysisSection.kt:240` in `SectionSurface`) | `surfaceContainerLow` | yes |
| `TickerChip` (`StockParts.kt:111`): `AssistChip`, transparent container | the card (Low) or the screen (surface) | yes |
| Holding preview `StocksSheets.kt:404` | `surfaceContainerLowest` (read from the source by `previewSurface()`) | yes |

- No stock text sits on `onBlock`, High or Highest.
- The test also covers `block`, which no stock text uses. That is harmless.
- `previewSurface()` fails loudly on an unknown role (`requireNotNull`), so moving the preview back to `onBlock` turns it RED.

**My numbers.** They match the build report. Light, gain / loss / flat:

| Light surface | gain | loss | flat |
|---|---|---|---|
| `surface` | 5.754 | 5.806 | 5.755 |
| Low | 5.411 | **5.461** (was 5.396 with `#B0281E`) | 5.413 |
| Lowest | 6.440 | 6.498 | 6.441 |

Dark: the lowest figure is 8.01 (loss on High). `onBlock` would give 5.12 / 5.17 / 5.12 in light, so the KDoc is correct.

**Q91-a.** Only light `loss` changed (`StockColors.kt:30`: `B0281E` → `AF271D`).
- Dark `loss` and all the container colours are unchanged.
- No other Kotlin or XML file has the old hex.
- `stocks-notes.md:19` was updated (5.75–5.81 / 5.41–5.46 are correct). The mockups keep the old hex, as the spec row says.

## Check 2: W2b MAJOR-2: closed

**The flag is set on the dialog window, and the tests kill the mutants.**
- `FloatingSheetUiTest:195,201` and `PromptSheetWindowTest` read `ShadowDialog.getLatestDialog().window.attributes.flags`,
  which is the sheet's own window.
- With PM mutation M25 in place, `secure true…` failed (a1), and so did `a sudo prompt's window is secure` once the
  activity was nulled (a2).
- The three prompt tests also catch the other wrong mappings: `secure = true` (fails the clarify test), `secure = false`
  (fails the sudo test), and dropping `withdrawn == null` (fails the withdrawn test).

**Does nulling `LocalActivity` hide a real case?** Not for the live secret.
- With `secure = true` the dialog gets `SecureOn`. That does not depend on the activity window:
  `ModalBottomSheetDialogWrapper.setSecurePolicy` → `shouldApplySecureFlag(SecureOn, _)` is always true.
- `Inherit` copies the activity root's flag only when `updateParameters` runs from the dialog's `SideEffect`. That is
  timing-dependent, which explains why M25 survived while the activity was flagged.
- So nulling the activity is the correct isolation. Without it, the test could not prove the sheet's own guarantee.
- What the null does leave unguarded is the activity-window half (MINOR-1).

**The UI tests run with the guards off, and each one discriminates:**
- `:150` margin tap with `dismissOnOutsideTap = false`: `dismissed == 0`, the row is still shown, and there is no
  "Close sheet" node. That last assertion alone kills a flipped `shouldDismissOnClickOutside`.
- `:164` real tap at y = 10 px on the scrim: no dismissal.
- `:184` swipe with `gesturesEnabled = false`: no dismissal, and `:176` is a working control.

**Nested scroll is off too.** In 1.4.0 the sheet's `nestedScroll` connection is added only when `sheetGesturesEnabled`
(`ModalBottomSheetKt` bc 1272 `iload 8; ifeq`). So the prompt's `verticalScroll` content cannot drag the sheet down either.

**Source pins:**
- `FloatingSheetSourceTest`: the prompt passes `gesturesEnabled = false`, `dismissOnOutsideTap = false`, `secure = secret`,
  and the `secret` definition is pinned.
- The component's mapping of all three guards is pinned too. Its call extraction (`substringAfter("FloatingSheet(")…")
  {"`) captures the whole argument list.

## Check 3: NIT-3 and the report corrections

- **NIT-3: closed.** `StocksSheets.kt:193` and `:240` use `.clip(MaterialTheme.shapes.medium).clickable(…)`, the same
  pattern as the session `ActionRow` (`SessionSheets.kt:253`). A pin checks that these are the file's only two clickables.
- **MINOR-1/2 corrections: accurate.**
  - `HEAD:FloatingSheet.kt:56` already had `windowInsetsPadding(BottomSheetDefaults.windowInsets)` (and `:50` the zeroed
    `contentWindowInsets`).
  - The keyboard is lifted by M3's dialog-root `imePadding()`.
  - The prompt sheet lost the drag handle's tap-to-lower. Back remains, and this was accepted.
  - They sit in the "earlier" section of the build report (`:100-103`), which is fine, but the component KDoc still
    repeats the old IME claim (NIT-1).

## Check 4: secret prompt vs `git show HEAD:…/PromptSheet.kt`

**No regression.** W2b3 did not touch `PromptSheet.kt`. Against HEAD:

| What | HEAD | Now |
|---|---|---|
| Secure flag | `SecureOn` only while `secret` | same (`PromptSheet.kt:102,108` → `FloatingSheet.kt:67`) |
| Scrim tap | `shouldDismissOnClickOutside = false` | same (`:69`) |
| Swipe | `sheetGesturesEnabled = false` | same (`:61`) |
| Back | `shouldDismissOnBackPress = true` → the same `onDismissRequest` lambda | same |
| Activity window flag | `SecureWhileShown()` | still there (`:341`) |

- The margin detector is not installed when `dismissOnOutsideTap = false` (`FloatingSheet.kt:75`, keyed on the flag), so
  `hideThenDismiss` cannot be reached for the prompt.

## Findings

### MINOR-1: the activity-window half of Q51 is guarded by no test, and the new test removes it on purpose
`ui/chat/PromptSheetWindowTest.kt:47-51`; `ui/chat/PromptSheet.kt:341`

**What is untested.**
- Deleting `SecureWhileShown()` from `SecretBody` passes every test. Only `SecureOwnersTest` exists, and it tests the
  counter, not that the secret body acquires it.
- Neither test covers a prompt that turns into a secret inside an already-open sheet (clarify → sudo on the same dialog
  instance). There, the flag arrives only through M3's `SideEffect { updateParameters }`.

**Why it matters.** Q51 says "FLAG_SECURE while the sheet is open". The dialog flag is now well guarded, but the
belt-and-braces activity flag and the in-place transition are not. This gap predates the change (HEAD had no test), so it
is not a blocker.

**Fix.** Add two tests to `PromptSheetWindowTest`:
- One without the `LocalActivity` null: while a sudo prompt shows, the **activity** window has `FLAG_SECURE`, and it is
  cleared after the prompt becomes withdrawn.
- One that recomposes from `Prompt.Clarify` to `Prompt.Secret` in a single `setContent` and asserts the flag on the same
  dialog window.

### NIT-1: the component KDoc still makes the IME claim that the report now corrects
`ui/components/FloatingSheet.kt:35`: "the navigation-bar and keyboard insets are applied here". The keyboard is lifted by
M3's root `imePadding()`, which consumes the IME inset before this Box runs. A device tester who reads the KDoc will check
the wrong modifier. Say "the navigation-bar inset is applied here; Material lifts the dialog above the keyboard".

### NIT-2: the test checks the `flat` token, which no text renders
`ui/theme/StockContrastTest.kt:53`; `StocksSheets.kt:391-393`; `StockParts.kt:45`

- `changeColor` draws Flat in `onSurfaceVariant`, and `verdictColor` draws the neutral tone in `onSurface`.
  `StockColors.flat` is used nowhere outside `ui/theme`.
- So the "flat 6.44" in the preview KDoc describes a colour that is never drawn.
- The real flat ink passes anyway: `onSurfaceVariant` is ≥ 6.77 light / ≥ 9.19 dark on the tested surfaces.
- Either test `changeColor`'s actual outputs, or note that `flat` is reserved.

### NIT-3: stale comments in the tests
- `StockContrastTest.kt:46`: "the stock detail and sheets on Lowest" is wrong. The detail screen is `surface` / Low, and
  only the preview is on Lowest.
- `FloatingSheetUiTest.kt:41`: the class KDoc still lists "TalkBack's dismiss", which this change removed.

### NIT-4: the real-touch scrim test has no positive control at the same point
`FloatingSheetUiTest.kt:164`

- The existing scrim test (`:88`) uses a semantics `OnClick`, not a touch. The only proof that the y = 10 px touch reaches
  the scrim is mutation b, which changed three things at once.
- The guard holds overall, because `:150` asserts no "Close sheet" node.
- A sibling test, the same touch with `dismissOnOutsideTap = true` expecting `dismissed == 1`, would make `:164`
  self-evidently discriminating.

### FYI
- **Recents on Android 10-12 (present before this change, out of scope).** On those versions, `MainActivity.onPause`
  flags only the activity window when app lock is on. An open non-secret sheet with `Inherit` keeps its window unflagged
  until it next recomposes. Android's task snapshot keys off the main window, so recents is most likely still blanked, but
  a screenshot would show the sheet. The secret prompt is unaffected (`SecureOn`).
- **Change size.** About 233 / −120 lines across 16 files, one logical change. The new code fits the existing patterns
  (source pins through `PcUi`, Robolectric `ShadowDialog`).

## Not verified
- No Gradle run, no device, no TalkBack, no IME and no screenshot.
- The scratch RED runs (a1, a2, b, c, d) are taken from the build report; I did not reproduce them.
