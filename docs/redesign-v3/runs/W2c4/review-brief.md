# W2c4 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2c4 diff on HEAD `5ec0694` (`git diff`, `git status`; ignore
`docs/redesign-v3/tickets.md`). Read `runs/W2c4/build-brief.md`, `runs/W2c4/build-report.md`, `runs/W2c2/review-report.md` MINOR-1..4,
spec W2-Q1a, board `docs/design/v3-redesign/wave2-settings.py` (`stocks_settings` :114, `battery` :138-147, `history` :157). The PM runs
Gradle now (markers `/*M48*/`..`/*M51*/` may appear briefly in `FieldFrame.kt`, `BatteryGuideScreen.kt`, `ConnectionHistoryScreen.kt`;
ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first.** The builder also moved `ui/stocks/StocksSheets.kt` onto the new shared `FieldFrame` (outside the four fixes'
   pages). Compare against `git show HEAD:<file>`: every field in StocksSheets and the fee fields keep their value, keyboard type and
   IME action, focus behaviour, validation and error text (now below the frame — still announced by TalkBack as the field's error?),
   enabled/read-only state, saving. Any visible change to the stock sheets beyond identical framing?
2. MINOR-1..4 closed per the board and W2-Q1a; battery guide badges/checkboxes/intents unchanged; history row stays one TalkBack node,
   list stays lazy, icon at 28 dp.
3. Tests guard what they claim (fee-field pixel check under the label, battery inset fill, 68 dp history text start, PcSettingsUiTest
   guard); is the error ring (`FieldFrame` error branch) covered by any test?
4. `FieldFrame` API and placement (one shared copy, no duplicate, naming); no unrelated changes.

## Report → `docs/redesign-v3/runs/W2c4/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
