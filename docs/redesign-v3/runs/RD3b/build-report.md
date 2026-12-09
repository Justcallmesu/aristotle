# RD3b build report — shared components + small follow-ups

Base `28916a3`, working tree uncommitted. Paths under `android/app/src/main/java/io/github/justcallmesu/aristotle/` are shortened to `ui/…`.

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL, exit 0 (final run after the last edit; see "Deviations" for the one earlier red run).
Lint: no warning or hint on any file this round touched (the `ModifierParameter` warning on `FloatingBar.kt` is gone); no suppressions.

## Items
**A1 (MAJOR-1) disabled ghost.** `ui/components/SquareIconButton.kt`: colours come from the pure `squareIconButtonColors(tone, scheme, block)`; the ghost's `disabledContainer` is `Transparent`, content stays `onSurface` at 38 %.
Tests: `V3ComponentsTest.aDisabledGhostStaysTransparentAndTheFilledTonesDimLikeMaterial`, `eachSquareToneDrawsItsContainerAndContent`. RED: compile error in the scratch copy (symbol missing at base).

**A2 (P16 / MINOR-2) tones.** `enum class SquareTone { Block, Ghost, Primary, Error }`, new `tone` parameter on `SquareIconButton` (default `if (filled) Block else Ghost`, so `AttachButton`'s `filled = false` is untouched). `ui/chat/Composer.kt` `SendButton` (`Primary`) and `StopButton` (`Error`) now call it; same labels (`composer_run` / `composer_send` / `composer_stop`), same `enabled` expressions and `onClick`s. `FilledIconButton`, `IconButtonDefaults` and `SquareIconButtonShape` imports left `Composer.kt`.
Tests: `ComposerButtonsAndModelLineTest.sendIsAPrimarySquare…`, `stopIsAnErrorContainerSquare…`, `theComposerNoLongerDrawsItsOwnFilledIconButtons`; `V3ComponentsTest.squareIconButtonPassesItsToneEnabledAndOnClickOn`. RED (assertion, scratch copy with base main files): all three composer tests failed.

**A3 (MINOR-3).** `Sizes.barClearance` KDoc now says the navigation-bar inset is not included and the 12 dp is the `barInset` gap above the bar. No test (comment).

**A4 (MINOR-4).** `ui/theme/Surfaces.kt`: `AristotleSurfaces` = `blockSurfaces(LocalDarkTheme.current, MaterialTheme.colorScheme)`; `LocalAristotleSurfaces` and its `Theme.kt` provider deleted; KDoc says why dark uses High (NIT).
Test: `V3ThemeTokensTest.theSurfacesAreDerivedFromTheDarkFlagAndSchemeInForceNotProvidedSeparately`. RED (assertion): failed at base.

**A5 (MINOR-5).** `ui/components/FloatingBar.kt`: one `RowScope.BarGroup(count, modifier, content)` replaces the two weighted rows; `BarItem` is one `Box(size, clip, background, then(modifier))` with the icon, no `Surface` or inner `Box`; colours from the pure `barItemColors(selected, scheme)`; `LocalContentColor` is provided so the ripple shows on the active square. Roles, `selectableGroup` scope, labels unchanged. The `interaction` parameter is now `modifier` (lint `ModifierParameter`).
Tests: `theActiveBarItemIsAPrimarySquareAndTheOthersHaveNoContainer`, `aBarItemIsAFortyEightDpClippedSquareDrawnFromItsColours`, `floatingBarModesAreTabs…`.

**A6 (MINOR-6).** `LargePrimaryButton(text, onClick, modifier, icon: Painter? = null, enabled)`; icon and gap drawn only when set; gap is `Spacing.s`. Parameter order changed (`icon` moved after `modifier`); the one caller (`PcBlock.kt`) uses named arguments, so it compiles unchanged.
Test: `largePrimaryButtonClicksThroughAndTheIconIsOptional`.

**A7 NITs.** `SquareIconButton` KDoc reworded (belongs on the page `surface`); `Surfaces.kt` KDoc fixed; `Sizes.squareButton` is not unused (`ProfileAvatar.kt` and a Home test use it), so it stays, with a KDoc saying `SquareIconButton` does not apply it; `V3ThemeTokensTest` reversed `assertEquals` moved to its own test with the right order; `Triple` of lists replaced by a small `V3Style` class; `V3ComponentsTest` asserts carry messages where several lines could fail. The surface recomposition NIT is gone with the local (A4).

**A8 (MINOR-1) survivors.** Run on a scratch copy of the final tree with all of S1, S2, S3, S5, S6 (filled branch swapped, `enabled` ignored), S7, S8 applied at once: six tests failed, i.e. every mutant family was caught:
- S1 label→null and S5 selected→false: `everyBarItemIsNamedAndTheModesPassTheirSelection`
- S2 group moved to the outer row: `floatingBarModesAreTabsInOneSelectableGroup…`
- S3 40 dp item: `aBarItemIsAFortyEightDpClippedSquareDrawnFromItsColours`
- S6: `squareIconButtonPassesItsToneEnabledAndOnClickOn`
- S7 onClick dropped: `largePrimaryButtonClicksThroughAndTheIconIsOptional`
- S8 light fallback: `V3ThemeTokensTest.theSurfaces…`
Not isolated: S1 and S5 share one test, S6a and S6b share one test, so the run shows each test failed, not that each single mutant would fail alone. S4 (drop `.clip`) is pinned by the same size/clip assertion. S9 (typography snapshot) was not in the brief's list and is not done.

**B.** `ComposerShape` removed from `ui/theme/Shape.kt`; no user, no test pinned its value (`ChatV3LayoutTest` only asserts `Composer.kt` does not mention it, still true). Test: `V3ThemeTokensTest.theComposerShapeIsGone`.

**C.** Removed `composer_waiting_chip` and `chat_needs_answer` from EN and ID (lint flagged both as unused; no Kotlin user). Added `chat_model_line_description` (EN "Profile %1$s, model %2$s, %3$s reasoning. Change model"; ID "Profil %1$s, model %2$s, penalaran %3$s. Ganti model"). `ChatScreen.kt` `ModelLine` uses it when it has a profile and an effort; otherwise it keeps `composer_model_chip` (no new string for the partial cases).
Tests: `theModelLineReadsProfileModelAndEffortWhenItHasThemAll`, `theModelLineStringTakesProfileModelAndEffortInBothLanguages`, `theUnusedWaitingAndNeedsAnswerStringsAreGone`. RED (assertion): all three failed at base.

**D (P15).** `ui/sessions/HomeBar.kt`: pure `homeBarSlots(mode, stocksOnline)` — Chats = Scheduled, More; Stocks = News, Holdings, More, plus Add to watchlist only while `stocksOnline` (v2's FAB showed only when `state.reachable`). Stocks' More menu = Alerts, AI track record, Broker fees, Settings (same icons, strings, destinations as v2's `StocksBottomBar` menu). `StocksBottomBar` and its imports removed from `ui/stocks/StocksHome.kt`.
Wiring: `StocksHomeBody` registers a `StocksBarActions(online, nav, onAdd)` through a `LocalStocksBarSink` composition local with a `DisposableEffect` (cleared on leaving); `HomeStocks` (in `SessionsScreen.kt`) provides the sink around the body and exposes `barActions`, which `SessionsScreen` passes to `HomeFloatingBar`. I did this because `AristotleApp.kt` is outside the whitelist and builds `StocksNav` and the view model; `HomeStocks`'s third constructor parameter is renamed `content` (the caller passes a trailing lambda, so it compiles unchanged).
Tests (`HomeBarActionsTest`): `chatsKeepsScheduledAndMore`, `stocksHasNewsHoldingsMoreAndAddToWatchlist`, `stocksOffersNoAddToWatchlistWhileTheServerIsUnreachable`, `stocksMoreMenuHolds…InThatOrder`, `theBarSendsEachSlotToTheSameDestinationAsTheV2StocksBar`, `theStocksBodyHasNoBottomBarAndHandsItsActionsToHome`, `homeProvidesTheSinkAroundTheStocksBody…`. RED: compile error at base (`BarSlot`, `homeBarSlots` missing).

**E.** `docs/design.md`: §3 `ComposerShape` row removed; §5 `SquareIconButton` tones (and the broken code span fixed), `FloatingBar` item description and actions per mode, `LargePrimaryButton` optional icon, Home limits row keeps the "resets in…" lines (P11), Floating bar (on) per mode (P15), status stack names the link when not online and shows without live work (P13), top-bar model line description (P14), composer Send/Stop tone names.

## Existing tests changed (old → new)
- `V3ComponentsTest.floatingBarModes…` order check: `if (actions.isNotEmpty())` → `BarGroup(actions.size` (the two `if` rows became `BarGroup`).
- `V3ComponentsTest.floatingBarHasNoShadow…`: the pin `color = if (selected) scheme.primary else Color.Transparent` → the pure `barItemColors` test; test renamed.
- `V3ThemeTokensTest.theThemeProvidesTheSurfaces…`: pinned `LocalAristotleSurfaces provides …` → pins the derived getter and the absence of the local (renamed).
- `V3ThemeTokensTest`: `Triple` → `V3Style`, reversed `assertEquals` moved to `theDefaultTextSizeScalesByOne`.
- `ChatV3LayoutTest`, `HomeV3SourceTest`, `TouchTargetTest`, `Mp6cSweepTest`: unchanged.

## Deviations
- Send / Stop icons are now Material's default 24 dp inside the 40 dp square (were 18 dp `chipIcon`): `V3ComponentsTest` forbids `.size(` in `SquareIconButton`, and design.md wants one square-button look. Visual only; not asked for.
- `SquareIconButton` keeps `filled` and adds `tone` (default derived from `filled`), because `ChatV3LayoutTest` pins `filled = false` in `AttachButton` (not in the whitelist).
- `composer_model_chip` stays (the model line's fallback description), so it is not removed.
- P15 wiring goes through a composition local rather than a plain parameter (see D). An earlier gate run failed `HomeV3SourceTest` at line 76 because I had re-indented a block in `SessionsScreen.kt` and that test pins the indentation; I reverted the re-indent and moved the provider into `HomeStocks`. Final run is green.
- Scratch RED: first run failed at compile (missing symbols), which counts as RED for `V3ComponentsTest` and `HomeBarActionsTest`; a second run without those two showed 8 of 14 assertion failures for the other two classes. The scratch tree needed `CHANGELOG.md` one level above `android/`.
- `Sizes.squareButton` kept (it has users).
