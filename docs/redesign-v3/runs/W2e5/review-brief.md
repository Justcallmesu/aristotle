# W2e5 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2e5 diff on HEAD `49583c6` (`git diff`, `git status`; ignore
`tickets.md`). Read `runs/W2e5/build-brief.md`, `runs/W2e5/build-report.md`, spec **W2-Q2a** (look only, both ways), design.md "no
pills". Not drawn on the board; the pattern is W2d–W2e4 as committed (`StocksPages.kt`, `ScreenerScreen.kt` `StaleNotice`,
`StocksSettings.kt` `FeesBlock`, `AlertsScreen.kt` `QuietBlock`, `settings/SettingsScreen.kt` `RowGroup`/`SettingRowLayout`).
The PM runs Gradle now (markers `/*M118*/`..`/*M123*/` may appear briefly in `ScreenerSettingsScreen.kt`; ignore them).
**Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/ScreenerSettingsScreen.kt`:
   every branch (draft null / problem / not loaded; universe null; expired; file error; `baseEvery` null), Switch (checked, enabled,
   description, `setSetupOn`), fields only when on, every stepper (label, keyboard, prefix/suffix only when wide, −/+ enabled by
   `canStep`, descriptions, error + supporting text, `editField`/`stepField`), Gap chips (`setGap` keeps the other side), liquidity note
   + plural, Edit list, Defaults/Save enabled rules and labels, offline Retry, `settingsVisible`, Back discards draft, sheet untouched.
   The new `SettingsEdits` seam: does it wire each callback to the same ViewModel call as HEAD (argument order, `setGap` named args)?
2. **Shared component change:** `AlertsScreen.kt` `QuietBlock` gained `title: String? = null`. Is that within "reuse, no second
   component"? Existing callers unchanged? Consistent with `RowGroup` title rendering elsewhere?
3. **TalkBack** changes listed: setup title+description one stop with Switch separate; offline live region now on the words only
   (HEAD announced the whole banner incl. Retry) — acceptable per W2e2 precedent, or a behaviour change that must be listed/asked?
4. Spacing: one block gap, nothing double-slotted, 28 dp text, no pills (offline block, quiet blocks, liquidity/scan blocks); the
   expired banner inside the universe block; stepper rows inside block rows (a field with an outlined border inside a 28 dp block —
   does it look nested-card? report, do not redesign).
5. Tests (`ScreenerSettingsBlocksUiTest.kt`, 22): guard what they claim; source pins scoped to one statement; the surviving
   offline-vertical-padding mutation — does any test need it? New `internal` visibilities needed.
6. No unrelated changes, dead code (old `Card`, `CardNote`, `SectionHeader`, `GroupedRows`, `QuietLine`, `BANNER_ICON`, `CARD_BOTTOM`
   imports/usages), duplicated helpers. Report deviations complete.

## Report → `docs/redesign-v3/runs/W2e5/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
