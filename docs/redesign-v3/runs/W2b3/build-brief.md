# W2b3 — W2b review fixes (MAJOR-1 Q91, MAJOR-2 guards, NIT-3)

Repo /home/justcallmesu/project/personal/Aristotle. Base = HEAD `cbd92b8` + the uncommitted W2b diff (keep it; the PM commits W2b+W2b3
together; `docs/redesign-v3/tickets.md` is the PM's, do not touch). Read `docs/redesign-v3/runs/W2b/review-report.md` (all),
`W2b/build-brief.md`, `W2b/build-report.md`, `docs/v2-stocks/spec.md` row Q91 (stock colours ≥ 5.4:1 both themes) and the Q51 secret-prompt
rows. The reviewer's contrast script: `~/.hermes/profiles/pm/cache/scratch/w2brev/contrast.py`. Load `antislop-code`, `antislop-ui`.
PM files under `runs/W2b/` (pm-gate-mut.sh, pm.out, gate/, review-*) stay untouched.

## PM evidence
PM mutation M25 (`securePolicy = SecureFlagPolicy.Inherit` in `FloatingSheet.kt`) **SURVIVED** all `*Sheet*`, `*Prompt*`, `*Secure*` tests:
nothing guards the secret prompt's no-screenshot flag.

## Items
1. **MAJOR-1 Q91:** the holding preview's gain/loss/flat text (`ui/stocks/StocksSheets.kt:389-403`) must be ≥ 5.4:1 in both themes.
   PM decision: restore HEAD's inset colour for the preview (`surfaceContainerLowest`, 6.44:1 light) inside the floating block and restore the
   KDoc reason; do not weaken Q91. Add a pure unit test that computes WCAG contrast of every StockColors text colour (gain, loss, flat) on
   every surface stock text sits on today (`surfaceContainerLowest`, and `block`/`onBlock` if any stock text sits there — grep), in light and
   dark, asserting ≥ 5.4. This test is the guard W2d will reuse. RED: the W2b colour fails it.
2. **MAJOR-2 guards for the secret prompt:**
   - Robolectric test that the `PromptSheet` window has `FLAG_SECURE` when `secret = true` (and not when false). Must fail with M25.
   - UI test: with `dismissOnOutsideTap = false`, a margin tap and a scrim tap do not call `onDismissRequest`; with `gesturesEnabled = false`,
     a swipe down does not dismiss.
   - Source pin: `PromptSheet.kt` passes `gesturesEnabled = false`, `dismissOnOutsideTap = false`, `secure = secret`.
   - RED for each in a scratch copy of `android/` (never via git).
3. **NIT-3:** row ripples in `StocksSheets.kt:115,236` clipped to the row shape like the session sheet (`clip(MaterialTheme.shapes.medium)`).
4. **Report correction (MINOR-1/2):** in your new report, correct the two wrong W2b claims (old component already had `windowInsetsPadding`;
   the keyboard is lifted by Material's `imePadding()` at the dialog root) and note that the prompt sheet lost drag-handle tap-to-lower (Back
   remains; accepted, security over convenience).
- Not here (PM → `docs/suggestions.md`): review NIT-1, NIT-2, NIT-4.

## Rules
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; wait with the process tool.
- No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies. Shell: simple commands or script files with plain
  bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config.
- Stop and report if Robolectric cannot observe the dialog window's flags (say what it can observe instead), or any stock surface besides the
  preview is below 5.4.

## Report → `docs/redesign-v3/runs/W2b3/build-report.md`
Per item: change with `file:line`, contrast numbers, tests + RED evidence, gate result, deviations.
