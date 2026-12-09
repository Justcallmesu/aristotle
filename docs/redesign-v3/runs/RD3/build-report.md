# RD3 build report

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL (exit 0), 1858+ tests, lint clean, no suppressions. (`--offline` added: no network use.) The first full run failed two of my own new tests (their source scan read KDoc text); fixed by scanning code lines only, rerun green.

## Files
Edited (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/theme/`): `Shape.kt`, `Spacing.kt`, `Type.kt`, `Theme.kt`.
Created: `theme/Surfaces.kt`; `components/Block.kt`, `SquareIconButton.kt`, `FloatingBar.kt`, `LargePrimaryButton.kt`; tests `ui/theme/V3ThemeTokensTest.kt`, `ui/components/V3ComponentsTest.kt`; this report.

## What changed
- Shape: `BlockShape` 28, `LargeButtonShape` 14, `BarShape` 24, `BarItemShape` 16, `SquareIconButtonShape` 12→14; `ComposerShape` kept with the "superseded… removed in RD5" comment. No existing test broke.
- Spacing: `Spacing.blockGap/blockGutter/blockPadding/barInset/barBottom`; `Sizes.barHeight/barItem/squareButton/largeButton` and `Sizes.barClearance` (64+8+12).
- Type: `displaySmall` Literata 400 36/44 −0.25; `AristotleTextStyles.pcName`, `blockTitle`, `meterValue` (tnum), all in `all`. No other slot touched.
- `AristotleSurfaces` (`BlockSurfaces(block, onBlock)`), via `blockSurfaces(darkTheme, scheme)`, provided in `AristotleTheme`; roles only.
- API for RD4: `FloatingBar(modes: List<BarMode<T>>, selectedMode: T, onSelectMode, actions: List<BarAction>, modifier)`; `BarMode(value, label, icon, selectedIcon)`, `BarAction(label, icon, onClick)`; icons are `Painter`. `SquareIconButton(icon: Painter, label, onClick, modifier, filled, enabled)`, `LargePrimaryButton(text, icon: Painter, onClick, modifier, enabled)`, `Block(modifier, content)`.

## Tests (names)
`V3ThemeTokensTest`: `blockSurfacesAreColourSchemeRolesPerMode`, `theThemeProvidesTheSurfacesFromItsOwnDarkFlagAndScheme`, `shapeRadiiMatchDesignSection3` (table-driven), `spacingAndSizesMatchDesignSection4`, `v3TypeMatchesDesignSection2AtTextSize1And1_15` (incl. titleLarge/headlineSmall still 500), `existingSlotsAreUnchanged`.
`V3ComponentsTest`: `floatingBarModesAreTabsInOneSelectableGroupAndActionsAreButtonsOutsideIt`, `floatingBarHasNoShadowNoTonalElevationAndAPrimaryActiveItem`, `squareIconButtonKeepsMaterialsFortyDpAndItsFortyEightDpTouchArea`, `largePrimaryButtonIsFortyEightDpFullWidthAndDisablesThroughEnabled`, `blockIsASurfaceInBlockShapeOnTheBlockColour`.

RED: scratch copy at `~/.hermes/profiles/pm/cache/scratch/rd3red/android` with the new tests, the five new main files removed and Shape/Spacing/Type/Theme restored from `git show HEAD:` (read-only, written only to scratch). `testDebugUnitTest --tests *V3ThemeTokensTest --tests *V3ComponentsTest` → `compileDebugUnitTestKotlin FAILED`, `Unresolved reference 'blockSurfaces'`, `'blockTitle'`, `'meterValue'`… RED is a compile failure, not an assertion failure.

## Deviations (needs PM decision)
1. **No Robolectric / Compose ui-test in the project** (not in `build.gradle.kts`, none in the Gradle cache; "no installs"). Acceptance 1, 4, 5 could therefore not be written as Compose runtime tests ("existing tests" use none either). Substitutes:
   - 1: `AristotleTheme` computes `blockSurfaces(darkTheme, colorScheme)`; the test checks that function against the real `AristotleLightColors`/`AristotleDarkColors`, and a source scan checks Theme.kt provides it from its own flag. Not a rendered `AristotleTheme(darkTheme=…)` read.
   - 4: source scan of `FloatingBar.kt` (Tab `selectable` inside the single `selectableGroup`, Button `clickable` after it, `selected = mode.value == selectedMode`, callbacks). Click behaviour and reported `selected` are **not executed**.
   - 5: source scan (no `.size/.height/heightIn` on the icon button; `LargePrimaryButton` passes `enabled`), plus the existing `TouchTargetTest` scans the new files. "Not clickable when disabled" relies on M3 `Button(enabled=false)`, not exercised.
   Adding `robolectric` + `androidx.compose.ui:ui-test-junit4` as `testImplementation` would let these run for real; I did not add them.
2. design.md §5 says `LargePrimaryButton` = `Modifier.height(48.dp)`; the existing `TouchTargetTest` rejects `.height(` on a `Button` modifier. Used `defaultMinSize(minHeight = Sizes.largeButton)` (48 dp visible, grows at large text sizes). Likewise `SquareIconButton` does not pass `Modifier.size(40.dp)`; M3's `FilledIconButton` is 40 dp by default. design.md could be reworded to match.
3. `FloatingBar` takes explicit `modes`/`actions` lists, as the brief suggested, not design.md's `(items, selected, trailing)`; mode and action groups are two weighted `Row`s (SpaceAround each) rather than one `Row(SpaceAround)`.
4. The bar item is a clipped `Box` carrying `selectable`/`clickable` around a `Surface`, not `Surface(selected, onClick)`, so the Tab/Button roles are explicit.

## Open questions
- Add Robolectric/ui-test dependencies in a later ticket so RD4/RD5 can assert semantics for real?
- Skill tip: when a brief says "Robolectric as existing tests run", check `testImplementation` first; the repo has none.
