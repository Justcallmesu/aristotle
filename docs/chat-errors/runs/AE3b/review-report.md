# AE3b review report (fresh context, read-only)

**Verdict: PASS. 0 BLOCKER, 0 MAJOR, 0 MINOR, 3 NIT.** All five AE3 MINORs and the four NITs in scope are closed. Nothing blocks the commit.

I read the diffs (LinkPath, ErrorPage, RetryCue, ChatScreen, ConnectionPage, `values-in/strings.xml`, ErrorPageTest, `docs/design.md` §5), `Theme.kt`, `Type.kt`, `Spacing.kt`, `LoadFailedCopy.kt`, `ChatLoadProblem.kt`, and `pm-gate-mut.out`. I did not run Gradle and saw no rendered pages, because the project has no screenshot tool. I relied on the PM gate (`PASS android` in `pm-gate-mut.out`).

## Checks
1. **Effective scale.** Correct for every app text size.
   - `Theme.kt:24-29` sets `TextSize.scale` to 0.9 / 1.0 / 1.15. `Type.kt:86` defines `labelMedium` at 12 sp, `Type.kt:109` applies `scaled(scale)`, and `Type.kt:58-62` floors it at 11 sp.
   - So `labelMedium.fontSize.value / 12` gives Default 1.0 and Large 1.15 exactly, and Small 0.917 (floor, not 0.9). Small is far below the threshold, and 0.917 is the true rendered ratio.
   - `LocalDensity.fontScale` is the system scale. The product is what the tile text really grows by. The `LinkPath.kt:93-94` wiring is right, and `MaterialTheme` is the app theme there.
2. **Spacing** (`ErrorPage.kt:58-80`). Top 24+4 = 28. Strip to title is `STRIP_TO_TITLE` = 28. Title to body is `m` = 12. Body to cue is `l` = 16. Details are `l` = 16 from the body when there is no cue, otherwise from the cue.
   - The double gap is gone, with no `Spacer` and no `spacedBy`. The cue adds its gap only when present (`cue != RetryCue.None`). The 28 dp is built from two existing tokens, so no new token was needed.
3. **Status at the bottom** (`LinkPath.kt:131-136`). `fillMaxHeight` plus `SpaceBetween` is correct.
   - The `Surface` content gets min height 0 and max = the row's `IntrinsicSize.Min` height, so `fillMaxHeight` is needed and not redundant.
   - `heightIn(min = 88 dp)` still sets the intrinsic minimum, so the row sizes correctly. Stacked rows (`TileRow`) are unaffected.
4. **`bodyLarge`** (`ErrorPage.kt:71`). Applied once, to the shared layout, so it covers both list and chat pages. `design.md:213` says `bodyLarge`. No other `bodyMedium` mention for error pages remains in the doc.
5. **No end dot** (`RetryCue.kt:83`). `drawStopIndicator = {}`, the same as the app's other determinate bars.
6. **`remember` keys.**
   - `ChatScreen.kt:812`: `LoadFailedCopy.of(problem, profile)` depends only on those two. `ChatLoadProblem` is a data-class hierarchy, so equality is structural, and a cause change or a new `details` rebuilds the copy.
   - The copy holds resource IDs, not resolved strings, so a locale change cannot go stale (`stringResource` runs outside the `remember`).
   - The countdown is not in the copy: `cueOf(problem, retryingIn)` is computed outside `remember` (`:821`), so there is no stale cue.
   - `ConnectionPage.kt:86`: `remember(kind)` is fine, since `specOf` takes only `kind` and `PageKind` is an enum.
7. **Clock icon and ID string.** `ic_schedule` exists and is decorative (`contentDescription = null`). `Sizes.chipIcon` is 18 dp, which matches the board. `conn_retry_soon` ID is "Segera mencoba lagi".
8. **AE3 regression.** None found.
   - The cue rules are unchanged: busy = countdown + bar, 4503 = static line, others none.
   - Semantics: the title is the only heading and live region. The cue is still `clearAndSetSemantics` with static text, and the new icon is decorative, so there is no extra node.
   - The pinned action box is unchanged, and `ErrorPage` is still the one shared layout.
9. **`design.md` §5** (`:209-213`) matches the code: effective scale, status at the bottom, icon, `bodyLarge`, bar without an end dot.
10. **M10** (`pm-gate-mut.out:22-29`). Killed by `ErrorPageTest.theStripStacksOnThePhoneFontScaleTimesTheAppTextSize` (line 39), and the source was restored with a matching sha. The effective-scale table includes the review's 1.1 × Large case. See NIT-1 for what that mutant does not cover.

## Findings

| # | Sev | Where | Evidence | Fix |
|---|---|---|---|---|
| NIT-1 | NIT | `ui/components/LinkPath.kt:93`, `:63` | The wiring (`labelMedium.fontSize / 12`) is untested. The tests cover only the pure `effectiveScale` / `stacked`, so M10 proves the product rule and not that the composable passes the app factor. A change to `appScale = 1f` would stay green. `BASE_LABEL_SP = 12f` also duplicates the magic `12f` at `Type.kt:86`, so the two can drift apart. | Optional: take the base from one shared constant in `Type.kt`, or expose a small pure `appTextScale(fontSize)` and test it with the Small floor (11/12). |
| NIT-2 | NIT | `ui/components/RetryCue.kt:68-69` | The `Row` uses `CenterVertically`. With bodyLarge-era large text, a wrapped cue line makes the fixed 18 dp icon float at the middle of two lines. The board shows a one-line cue. | `verticalAlignment = Alignment.Top` with a small top offset, or leave it, since the cue strings are short. |
| NIT-3 | NIT | `ui/components/LinkPath.kt:180` | The `let { if … copy … else copy … }` allocates a `TextStyle` per tile on every recomposition. The busy page recomposes each second. The cost is negligible, but the `remember` fix at `ChatScreen.kt:812` was made for exactly this reason. | `val weight = if (…) FontWeight.Normal else FontWeight.SemiBold` and a single `copy(fontWeight = weight)`. |

## Not verified
- Device look: the 28 dp rhythm, bottom-aligned tile words, `bodyLarge` wrapping at 393 dp and 1.3×, stacking with system 1.1 × app Large, bar without dot, and the icon against the text baseline.
- TalkBack order. The code review shows no change to semantics.
- The build report's own gate run was RED on AE2e's `ChatWatcherRaceTest`, which is not this ticket's file. `pm-gate-mut.out` shows `PASS android` for the later gate runs, and I did not re-run it.
