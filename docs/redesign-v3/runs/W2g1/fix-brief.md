# W2g1 fix round (review `runs/W2g1/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2g1/build-brief.md`. Start only when the PM says the PM gate has finished. Read the
review report first. Append a "Fix round" section to `runs/W2g1/build-report.md`.

Main code (only these):
1. **MINOR-1:** replace the private `BlockRow` (`CronScreen.kt:171-186`) with the existing `SettingRowLayout`
   (`ui/settings/SettingsScreen.kt:461`; see how `ui/stocks/*` import and call it). List row: pass `heightIn(min = Sizes.sessionRowHeight)`
   so the row keeps its 72 dp minimum; job page active row: `twoLine = true`. Same semantics as now (list row = one `Role.Button`, Switch
   its own node with `contentDescription = cron_active`; job page row = one `Role.Switch` toggleable). Do **not** change
   `SettingRowLayout`; if it cannot express a row without a change, stop and report.
2. **MINOR-3 (PM decision):** the job page active row keeps the 64 dp two-line height (`Sizes.twoLineRowHeight`, as every two-line wave-2
   settings row); record it in the report as a deliberate change from HEAD's 56 dp; pin it in a test.
3. **MINOR-2 (pill, `docs/design.md:126`):** the `Banner` block gets a minimum height of 56 dp (copy how `QuietBlock`, `ui/stocks/AlertsScreen.kt:72`,
   does it), so a one-line banner is not a pill. Test: one-line banner (short text, e.g. "No gateway runs") at 840 dp width is ≥ 56 dp tall.
4. **NIT-3:** hoist the nav-bar inset into a `navBottom` val as `ui/sessions/SessionsScreen.kt:248` does.

Tests:
5. **MINOR-4:** guard the insets. If the test runner can supply a non-zero bottom inset (e.g. a `WindowInsets` provider or
   `Modifier.consumeWindowInsets`/`WindowInsetsCompat` in Robolectric), test that the bar, the last list row and the snackbar sit above
   the inset; if it cannot without main-code changes, say so in the report (the PM moves it to the device check).
6. **MINOR-5:** assert the list Switch's `contentDescription` is `cron_active`; make the one-line name test use a name long enough to
   wrap at the test width and assert one line + ellipsis (`TextLayoutResult` or a height check).
7. **NIT-2:** drop the unrelated Prompt-label assertion from the failed-fact test (or move it to its own test).
8. **NIT-1:** correct the report's "not covered by tests" list.
9. **PM mutation M138 SURVIVED:** `CronScreen.kt:278` `enabled = state.online && !state.unscoped && ...` → `enabled = !state.unscoped && ...`
   left every test green: nothing proves Delete is disabled while offline. Add a test (job page, offline, otherwise armed and not busy →
   Delete disabled) that goes RED on exactly that mutation. If the offline state cannot hold the delete arm (so the check is redundant in
   practice), still pin it, and say so in the report.

Each new or changed test RED on a single one-line mutation (exactly one line; check the `sed` pattern matches one line) in the scratch copy
refreshed from the working tree; also rerun your earlier row-related mutations against the `SettingRowLayout` version (list row click,
switch toggle, row min height, job page toggle). Results recorded as they finish; several short runs. Full gate once at the end. Stop and
report if any other main-code change is needed.
