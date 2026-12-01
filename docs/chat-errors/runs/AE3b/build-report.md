# AE3b build report

Gate: `GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE3b/gate-self` = **RED, 1 failure of 1553, not mine**:
`ChatWatcherRaceTest > aWatcherRefusalAnsweredBeforeTheChatsAcceptedResumeStillRecordsTheChatsSubscription` (AE2e's area: `data/SessionWatcher.kt` / chat feed). Because that test failed, Gradle stopped before `lintDebug`/`assembleDebug`, so I ran `./gradlew --no-daemon lintDebug assembleDebug` separately: BUILD SUCCESSFUL, lint clean, no suppressions. `ErrorPageTest` 12/12 green in the gate run. Re-run the gate once AE2e's test is green.

## Items
1. **Effective scale** — `LinkPath.kt:58-67` adds `BASE_LABEL_SP`, `effectiveScale(system, app)` (product), `stacked(effective)` (threshold still 1.15). `LinkPath.kt:93-94` derives the app factor from `MaterialTheme.typography.labelMedium.fontSize / 12` (`Theme.kt` is outside my files, so no new local; the 11 sp floor only affects Small, which is far below the threshold). Test: `ErrorPageTest.theStripStacksOnThePhoneFontScaleTimesTheAppTextSize` (1.0/Large, 1.1/Large = stacked, 1.2/Default, 1.2/Small, 1.3/Small, ...).
2. **Spacing** — `ErrorPage.kt:55-80`: no `spacedBy`, no `Spacer`. Top 28, strip→title 28 (`STRIP_TO_TITLE` = `xxl+xs`, `ErrorPage.kt:90`), title→body 12 (`m`), body→cue 16 (`l`), →details 16 (`l`). Cue only adds its gap when present. No new `Spacing` token; 28 is composed from two.
3. **Tile word at bottom** — `LinkPath.kt:132-136`: `fillMaxHeight()` + `Arrangement.SpaceBetween` in `TileColumn`.
4. **bodyLarge** — `ErrorPage.kt:71`; `docs/design.md` §5 (line 213) now says `bodyLarge`.
5. **No end dot** — `RetryCue.kt:83` `drawStopIndicator = {}`.
6. **NITs** — `remember(problem, profile)` at `ChatScreen.kt:812`, `remember(kind)` for `specOf` in `ConnectionPage.kt` (`ConnectionPage`); busy tile name now `onSurfaceVariant` (only Failing keeps its content colour) and NotReached status `FontWeight.Normal` (`LinkPath.kt` `nameColor`, `Status`); clock icon (`ic_schedule`, `Sizes.chipIcon` 18 dp, decorative) on the retry line (`RetryCue.kt:68-69`); ID `conn_retry_soon` = "Segera mencoba lagi" (`values-in/strings.xml:95`).
7. Left as is: snackbar over the pinned button, list-page bottom bar, `BusyRetry.kt:110`.

## Tests
- Changed: `ErrorPageTest.theStripStacksOnlyAboveFontScale1_15` renamed `theStripStacksOnlyAboveEffectiveScale1_15`. Same assertions; it still tests the 1.15 boundary of `stacked`, whose argument is now the effective scale. Added the table test above.
- `LinkPath`/`LoadFailedCopy` tests unchanged and green.
- `docs/design.md` §5 also notes the effective scale, bottom-aligned status, icon and bar without end dot.

Pre-edit copies: `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae3b/`.

## Not verified
Device look: 28 dp rhythm, bottom-aligned tile words, `bodyLarge` wrapping at 393 dp and 1.3×, stacking with system 1.1 × app Large, bar without dot, icon alignment in the cue line. No screenshot tooling exists.
