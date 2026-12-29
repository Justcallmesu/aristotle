# W2a2 — W2a review fixes (MINOR-1..3, NIT-1, 4, 5, 6)

Repo /home/justcallmesu/project/personal/Aristotle. Base = HEAD + the uncommitted W2a diff (keep it; the PM commits W2a+W2a2 together).
Read `docs/redesign-v3/runs/W2a/review-report.md` (all), `W2a/build-brief.md`, `W2a/build-report.md`, `docs/redesign-v3/spec.md`
(W2-Q4, P22), sheet frames option A in `docs/design/v3-redesign/wave2-mockups.html` / `wave2-sheets.py`. Load `antislop-code`,
`antislop-ui`. Nobody else edits the tree or runs Gradle; PM files under `docs/redesign-v3/runs/W2a/` (pm-gate-mut.sh, pm.out, gate/,
review-*) stay untouched.

## Items
1. **MINOR-3 (behaviour):** a tap on the transparent 8 dp side margins or the strip below the block must close the sheet like a scrim
   tap (today it is swallowed). Fix inside `FloatingSheet.kt` only (e.g. a dismiss click on the transparent area outside the block,
   no ripple, not focusable, block taps not affected). UI test: tap in the side margin and below the block → `onDismissRequest` once;
   tap inside the block on empty space → not dismissed. RED in a scratch copy.
2. **MINOR-1 (accessibility):** `dragHandle = null` dropped TalkBack's dismiss action. Add a `dismiss` custom semantics action (label
   from existing strings if one exists; otherwise add one EN + ID string following `strings.xml` conventions) on the block that calls
   `onDismissRequest`. UI test asserts the action exists and dismisses.
3. **MINOR-2:** one selected-row treatment across all sheets = the board's (secondaryContainer + onSecondaryContainer, from the theme).
   Switch PC (`SwitchSheet.kt:151`), Theme (`SettingsSheets.kt:65`), Model (`ModelSheet.kt:323`), Hermes profile rows
   (`SessionSheets.kt`). Prefer one small shared row helper in `ui/components/` if it removes duplication.
4. **NIT-4:** finish the session sheets' look per board A (FilterChips, profile rows, row-action rows), content and callbacks unchanged.
5. **NIT-6:** `FloatingSheet` reuses `Block` (or Block gains what it needs) instead of repeating its surface. **NIT-1:** fix the stale
   KDoc at `SwitchSheet.kt:141`. **NIT-5:** `SwitchSheetTest` pins the selected treatment on the active row (not anywhere in the file);
   `FloatingSheetUiTest.kt:96` asserts the bottom inset exactly (8 dp above the bottom inset, tolerance ≤1 px).
6. Not here: NIT-2 (`PromptSheet.kt`, W2b), NIT-3 (pre-existing full-height Model sheet).

## Rules
- Look-only except item 1 and 2 (dismiss paths). RED evidence for 1, 2, 3, 5 in a scratch copy of `android/`, never via git.
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; wait with the process tool.
- No commits/pushes, no git checkout/restore/stash/reset, no adb. Shell: simple commands or script files with plain bash; no `bash -c`,
  heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config.
- Stop and report if the margin-dismiss would interfere with drag-to-dismiss or nested scroll.

## Report → `docs/redesign-v3/runs/W2a2/build-report.md`
Per item: change with `file:line`, tests + RED evidence, gate result, deviations.
