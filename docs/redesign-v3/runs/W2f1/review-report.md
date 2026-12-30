# W2f1 review (fresh context, read-only; Gradle not run)

**Verdict: APPROVE-WITH-FINDINGS** (no BLOCKER/MAJOR; 2 MINOR, 2 NIT).

Reviewed `git diff android/` on `1b0571b` plus the new `StatePagesBlocksUiTest.kt`, against `build-brief.md` / `build-report.md`.

## Checks
1. **Behaviour unchanged.** Yes. The `ErrorPage` diff is one line (style `headlineSmall` -> `pcName`, `ErrorPage.kt:63`) plus the KDoc (:37). Texts, order, `heading()` + Polite `liveRegion` on the title only, 28 dp strip->title gap, body, cue, details and the pinned full-width `ErrorActionButton` are all untouched. Callbacks and `ErrorAction` mapping are untouched. Only two callers exist (`ConnectionPage.kt:87`, `ChatScreen.kt:921`), and `LoadFailed` passes no title-affecting modifier. Neither caller sits inside a top bar. The page is a `weight(1f)` vertical-scroll column with the action pinned below, so a longer title only grows the scroll area. The longest Indonesian titles ("Tidak bisa menyambung ulang ke sesi ini" 39 chars, "Profil chat ini sedang tidak berjalan" 37, "Penyandingan tidak bisa dibuka" 30) wrap to 2 lines at 28 sp on about 312 dp. Nothing is clipped. Max app text scale is 1.15 (`Theme.kt:26-28`). The longest single word, "Penyandingan", still fits at 1.15 x a 1.3 system font scale on a 360 dp phone (estimate, no render).
2. **Style choice.** `AristotleTextStyles.pcName` (`Type.kt:182`, Literata 28/36) is the one the brief names and `SubPageTopBar` is documented to use. It is scaled by `TextSize.scale` with the 11 sp floor via `.scaled(scale)`, the same path as `headlineSmall` (`Type.kt:102`). Differences from the old style: size 24->28, line height 32->36, weight W500->W400. The weight change is inherent in the style switch and the build report does not list it (see N1).
3. **`CredentialsUnavailablePage`.** Start/end 24 dp, top 28 dp (`Spacing.xxl + Spacing.xs`), title->body gap `Spacing.m` and body `bodyLarge` muted all match `ErrorPage`. It keeps `safeDrawing`; `ErrorPage`'s callers apply insets separately, so the effective top offset is equivalent. Full-width Retry + Pair again inside the scroll column is a reasonable reading of the brief and is disclosed as a deviation.
4. **Tests.** They guard what they claim: size, line height and family from the real layout result, heading, live-region count, widths, order and clicks. Findings below.
5. **Report completeness.** Changes, kept board gaps, deviations and RED list are complete. No unrelated changes: `tickets.md` is a PM edit and is out of scope; the diff is two main files plus one test.

## Findings
- **MINOR M1: `StatePagesBlocksUiTest.kt:80,132`: no wrap or large-text coverage.** The title is "Title here", so every title test passes on one line at Robolectric's default width and scale 1. The brief's main layout risk (long Indonesian titles at 28 sp, app text Large) is never exercised. The "Literata 28" claim is checked only at scale 1. Suggest one case with a 39-char title under `AristotleTheme(textSize = Large)` asserting it wraps and the action stays visible. This is not a blocker because the layout is scroll + pinned action.
- **MINOR M2: `StatePagesBlocksUiTest.kt:93`: family assertion is self-referential.** It compares against `AristotleTextStyles.pcName.fontFamily`, so it would also pass for any style with the same family (e.g. `blockTitle`). The size and line-height asserts do catch that swap. Weight (W400) is not asserted.
- **NIT N1: `build-report.md` deviations.** Add the title weight change W500->W400 (and line height 32->36) to the report.
- **NIT N2: `StatePagesBlocksUiTest.kt:160,165`: fully-qualified names inline** (`androidx.compose.ui.semantics.SemanticsNode`, `Rect`, `ApplicationProvider`, `Context`) instead of imports. Cosmetic.

## Test reliance on default width
Tests 3 and 5 compute expected widths from the root width and the density, not a hard-coded 320, so they don't depend on the default. They would pass for any width, which is fine. Test 5 uses `positionInRoot` to avoid the clipped `boundsInRoot`, a sound choice. Per the build report, M5/M7 were not re-run on the final test 5 and the cue line has no mutation test. This is disclosed and the risk is low, since both are simple width and callback asserts.

## Untested claims
- Wrapping / large text (M1). The Gradle gate result is taken from the build report, not re-run.
- The pairing page's bottom area and safeDrawing behaviour on a real device.
