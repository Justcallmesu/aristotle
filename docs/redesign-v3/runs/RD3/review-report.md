# RD3 review — commit 4dc778d (read-only, deep)

Reviewer read `git show 4dc778d` (not the working tree), the build brief and report, design.md §2–§5 (v3 parts) and spec P1/P9.
No Gradle run. Every claim below comes from reading the code. Paths are relative to
`android/app/src/main/java/io/github/justcallmesu/aristotle/` unless they start with `docs/` or `android/`.

## Verdict: APPROVE-WITH-FINDINGS

No blocker. Every token matches design.md and P1 holds. The FloatingBar semantics are right for TalkBack. One MAJOR is a visual bug in
the shared `SquareIconButton` ghost path, which RD5 will reach (attach while offline). Fix it before the RD5 gate. The tests mostly
check source text: the two PM mutants die, but at least eight behaviour-breaking mutants survive (list below).

## Checks

1. **Values vs design.md (all match).**
   - Shapes: Square 14, Block 28, LargeButton 14, Bar 24, BarItem 16. Every radius is below half its control's height, so there are
     no pills.
   - Spacing: 6 / 8 / 20 / 12 / 8. Sizes: 64 / 48 / 40 / 48. `barClearance` is 84.
   - Type: `displaySmall` Literata 400 36/44 −0.25, scaled through `aristotleTypography`. `pcName` 28/36 400, `blockTitle` 22/28 400,
     `meterValue` Atkinson 22/28 400 tnum, all in `all`.
   - Surfaces: light Lowest/Container, dark High/Highest.
   - P1: `AristotleShapes`, the colour scheme and every typography slot except the sanctioned `displaySmall` are unchanged. Composer's
     Send/Stop pick up 14 dp; that is wave 1, as intended.
2. **FloatingBar TalkBack (correct).**
   - There is one click target per item: the `selectable`/`clickable` sits on the Box. The inner M3 `Surface` is not clickable. Its
     `pointerInput(Unit){}` only stops touches reaching siblings, not the ancestor Box, so there is no nested clickable and no double
     target.
   - The Surface's traversal-group semantics still merge into the Box's merged node, so each item is one node with label, role and
     selected state.
   - The `selectableGroup` Row's direct semantics children are the two tab nodes, so the collection info is "1 of 2" for modes only.
     Actions sit outside it as `Role.Button`.
   - The ripple is clipped to `BarItemShape`. Touch area is 48 dp. `modes.isNotEmpty()` guards `weight(0f)`.
   - Two weighted `SpaceAround` rows put item centres exactly where one 4-item `SpaceAround` row would.
3. **SquareIconButton / LargePrimaryButton.**
   - Both get their 48 dp touch area from M3's internal `minimumInteractiveComponentSize`; nothing caps it. `contentDescription = label`
     is set; the LargePrimaryButton icon is `null` and the Text gives the name.
   - `Button(enabled = false)` is not clickable and is announced as disabled.
   - Problem: the ghost variant's disabled look. See MAJOR-1.
4. **`AristotleSurfaces` outside `AristotleTheme`.**
   - The default is always the light pair. Today nothing reaches it: `MainActivity.kt:61` is the only `AristotleTheme` call, there
     are no `@Preview`s, and dialogs and sheets inherit composition locals through `rememberCompositionContext`.
   - It would silently give a near-white block under a dark `MaterialTheme` in a future preview or test. See MINOR-4.
5. **Tests.** See MINOR-1 for the survivors.
6. **Code shape.** Functions are small and the comments are not narration. There is some duplication and redundant nesting in
   FloatingBar (MINOR-5), plus a few inaccurate KDocs (NITs).

## Findings

### MAJOR-1 — Ghost `SquareIconButton` gets a grey filled square when disabled
`ui/components/SquareIconButton.kt:31`:
`filledIconButtonColors(containerColor = Color.Transparent, …)` keeps M3's default `disabledContainerColor` (onSurface at about 12 %).
So `filled = false, enabled = false` draws a tinted square instead of a dimmed ghost icon. RD5's attach button is a ghost and is
disabled while offline or at the attachment limit (`Composer.kt` `AttachButton(enabled = online && …)`), so this ships visibly.
**Fix:** for the ghost branch pass `disabledContainerColor = Color.Transparent` (and keep the default 38 % content), or use
`IconButton` + `iconButtonColors(contentColor = onSurfaceVariant)` with `shape = SquareIconButtonShape`. Add a guard: a source
assertion now, or a pure `squareIconButtonColors(filled, block, scheme)` function the test can call.

### MINOR-1 — Component tests are source-text scans; these mutants survive (by reading)
`android/app/src/test/.../ui/components/V3ComponentsTest.kt:19-65` and `.../ui/theme/V3ThemeTokensTest.kt:28-31, 95-101`:

| # | Mutant | Why it survives | Effect |
|---|---|---|---|
| S1 | `FloatingBar.kt:107` `contentDescription = label` → `null` | no assertion on the BarItem label | tabs and buttons have no name in TalkBack (P9 labels) |
| S2 | move `.selectableGroup()` from `FloatingBar.kt:59` to the outer Row at `:56` | count is still 1; order `group < Tab < actions < Button` still holds | actions end up inside the group, against P9 |
| S3 | `FloatingBar.kt:98` `Modifier.size(Sizes.barItem)` → `size(40.dp)` | `"Sizes.barItem"` is still in the source at `:102`; `TouchTargetTest` does not scan `Box`/`selectable` | touch area 40 dp |
| S4 | drop `.clip(BarItemShape)` at `FloatingBar.kt:98` | not asserted | the ripple becomes a square |
| S5 | `FloatingBar.kt:68` `selected = selected` → `false` | only the `color = if (selected) …` text is checked | the active mode loses its primary square |
| S6 | `SquareIconButton.kt:28` `if (filled)` → `if (!filled)`, or any container colour change, or `enabled = enabled` → `true` | the test checks only `FilledIconButton(`, the label and the absence of size caps | wrong look; disabled button still clickable |
| S7 | `LargePrimaryButton.kt:30` `onClick = onClick` → `{}` | not asserted | New chat does nothing |
| S8 | `Theme.kt:49`: move the provider into `if (BuildConfig.DEBUG) provided += LocalAristotleSurfaces provides blockSurfaces(darkTheme, colorScheme)` | substring match | release dark mode falls back to light blocks |
| S9 | `Type.kt` `BaseTypography`: add `headlineMedium = style(LiterataFamily, 28f, 36f, W400)` | `existingSlotsAreUnchanged` checks only `titleLarge` size/line | P1 names `headlineMedium` explicitly |

**Fix (without new dependencies):**
- Assert `contentDescription = label` in BarItem.
- Assert that `selectableGroup()` sits on the line holding `weight(modes.size`.
- Assert `Modifier.size(Sizes.barItem).clip(BarItemShape)`.
- Pull the colour choices into pure functions (`barItemColors(selected, scheme)`, `squareIconButtonColors(...)`) and test them with
  values.
- Replace S8's substring check by asserting that the provider sits in the unconditional `mutableListOf(` block.
- Make `existingSlotsAreUnchanged` snapshot every slot of `aristotleTypography(1f)` except `displaySmall` against the v2 values
  (`headlineMedium` against `Typography().headlineMedium`).

The Robolectric / ui-test decision is already with the user (tickets.md). With it, S1–S7 become real semantics and click tests.

### MINOR-2 — `SquareIconButton` cannot draw Chat's Send (`primary`) or Stop (`errorContainer`)
design.md:376-377 calls Send a "`primary` 40 dp `SquareIconButton`" and Stop an `errorContainer` square. The API at
`SquareIconButton.kt:19-26` (and design.md:203-205) offers only block-filled or ghost. A block-filled button inside the composer
block would also be invisible (block on block). RD5 will either fork private buttons (today's `Composer.kt` SendButton and StopButton)
or widen the API under time pressure.
**Fix:** decide before RD5 merges. Either add `containerColor: Color = AristotleSurfaces.block` (content colour from
`contentColorFor`), or reword design.md §5 to say Send and Stop stay `FilledIconButton(shape = SquareIconButtonShape)` with their own
colours.

### MINOR-3 — `barClearance` excludes the navigation-bar inset; the KDoc does not say so
`ui/theme/Spacing.kt:70-71`. The bar sits at `barBottom` plus the navigation-bar inset (design.md §4, `FloatingBar.kt:39`), but
`barClearance` is 64 + 8 + 12 without it. A list that does not already pad by `WindowInsets.navigationBars` will leave its last row up
to about 36 dp under the bar on 3-button navigation. The KDoc also calls the 12 "barInset", but `barInset` is the side inset; here it
is the gap above the bar.
**Fix:** KDoc: "…; add the navigation-bar inset (`WindowInsets.navigationBars`) on top." Consider a named `Spacing.barGap = m`
instead of reusing `barInset`.

### MINOR-4 — Silent light fallback of `LocalAristotleSurfaces`
`ui/theme/Surfaces.kt:19`. Outside `AristotleTheme`, a dark `MaterialTheme` gets the light block (`#FFFBF3`), and `contentColorFor`
then finds no role and leaves the text colour to the ambient `LocalContentColor`. Nothing reaches this today (check 4).
**Fix (simplest):** drop the local and derive in the getter,
`get() = blockSurfaces(LocalDarkTheme.current, MaterialTheme.colorScheme)`. It can never disagree with the scheme in force, it removes
`Theme.kt:49` and its source-scan test, and S8 goes away. If the CompositionLocal stays (the brief asked for one), document the light
default in the KDoc as `LocalAristotleStyles` does.

### MINOR-5 — FloatingBar: duplicated rows and redundant BarItem nesting
- `FloatingBar.kt:57-73` and `:74-89` are the same weighted `SpaceAround` Row twice. Extract
  `RowScope.BarGroup(count, modifier, content)`.
- `FloatingBar.kt:97-108` stacks Box (size, clip) → Surface (the same size and shape again) → Box → Icon. One
  `Box(Modifier.size(Sizes.barItem).clip(BarItemShape).background(if (selected) primary else Transparent).then(interaction), Center)`
  holding `Icon(painter, label, tint = if (selected) onPrimary else onSurfaceVariant)` does the same with two fewer layouts and no
  second shape or size.
- Side effect today: the ripple takes `LocalContentColor` from the bar (`onSurface`), so on the active `primary` square it is ink on
  ink and barely visible. With the flat version, provide `LocalContentColor` before the indication, or accept it (NIT).

### MINOR-6 — `LargePrimaryButton` requires an icon
`ui/components/LargePrimaryButton.kt:24`. design.md names Allow once as the other 48 dp primary button, and the approval dock gives
it no icon. RD5 would have to pass a dummy painter or bypass the component.
**Fix:** `icon: Painter? = null`, and draw the Icon and spacer only when it is set. Confirm with the board.

### NIT
- `LargePrimaryButton.kt:35-36`: the icon is the default 24 dp and the spacer is a literal `8.dp`. Use `ButtonDefaults.IconSize` /
  `ButtonDefaults.IconSpacing` (or `Spacing.s`), as the rest of the code uses tokens.
- `SquareIconButton.kt:15`: "[filled] sits on `AristotleSurfaces.block`" reads as placement. It *is* block-coloured and belongs on
  the page `surface`, not on a block. Reword.
- `Surfaces.kt:14`: "dark lifts both one container step" is inaccurate: light Lowest → dark High is three steps. Say why instead:
  dark `surfaceContainerLowest` is darker than `surface`, so the dark block uses High.
- `Surfaces.kt:12` / `Theme.kt:49`: each `AristotleTheme` recomposition provides a new `BlockSurfaces`. It has no `equals`, so the
  static local invalidates the whole tree. This is harmless today (the theme only recomposes when dark or text size change), but
  `remember(darkTheme)`, or two constant instances like `StockColorsLight` / `StockColorsDark`, matches the file's own pattern.
- `Spacing.kt:67`: `Sizes.squareButton` has no user except the test, and `SquareIconButton` deliberately does not use it. Either
  reference it in a KDoc ("Material's default; do not apply") or drop it.
- `V3ThemeTokensTest.kt:100`: `assertEquals(TextSize.Default.scale, 1f, 0f)` has its arguments reversed and does not belong under
  "existing slots".
- `V3ThemeTokensTest.kt:71-80`: a `Triple` of `List<Float>` holding the weight as a float and casting it back with `toInt()` is
  awkward. Use a small data class `(name, style, size, line, weight)`.
- `V3ComponentsTest.kt`: most `assertTrue` calls have no message, so a failure names only a line number.
- `docs/design.md:203-205`: the backtick span closes after `SquareIconButtonShape` and the text continues with `colors = …))`, which
  renders as a broken code span.
- The commit carries `docs/redesign-v3/runs/commit-rd2.sh`, an RD2 helper script. This is harmless; it is housekeeping.

## Mutants for the PM to run (suggested)
S1 (label → null), S2 (`selectableGroup` on the outer Row), S3 (Box size 40) and S8 (debug-only provider). Each should survive
today's suite, which would confirm MINOR-1.
