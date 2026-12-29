# W2d review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2d diff on HEAD `1e4032c` (`git diff`, `git status`; ignore
`docs/redesign-v3/tickets.md`; `spec.md` has the PM's corrected row W2-Q2a). Read `runs/W2d/build-brief.md` (note the CORRECTED gap
section), `runs/W2d/build-report.md`, spec W2-Q2 / **W2-Q2a** (look only both ways: keep every element the code has), the board
`docs/design/v3-redesign/wave2-stocks.py` (`wl_block`, `market_line`, `hold_block`, `screener_row`, `news_strip`, `home_a`, `home_empty`,
`home_error`) + `wave2-lib.py`. The PM runs Gradle now (markers `/*M54*/`..`/*M58*/` may appear briefly in `StocksHome.kt`,
`ScreenerParts.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:<path>` for `ui/stocks/StocksHome.kt`, `ScreenerParts.kt`, `BriefScreen.kt`,
   `AlertsScreen.kt`: every state branch of the home list (watch null/empty/list; holdings null/empty/list; reachable vs not; muted/stale;
   brief card kinds; alerts feed empty/non-empty; screener kinds; news empty/list) shows the same text, buttons, enabled states, click and
   long-press actions, navigation; TalkBack descriptions, long-press action label, headings; lazy keys unchanged or harmless.
   `ScreenerParts.kt` parts are shared with the Screener page (`ScreenerScreen.kt`): new `gutter`/`inset`/`modifier` defaults keep that
   page pixel-identical?
2. Look vs board within W2-Q2a; 28 dp rows/insets consistent with Settings (W2c–W2c4); `StockColors` plus arrow and sign everywhere.
3. Tests (`StocksHomeBlocksUiTest.kt`, 9) guard what they claim; source pins acceptable where state is ViewModel-driven?
4. `private` → `internal` and new parameters acceptable; no unrelated changes, no dead code.
5. The builder's open question: board's filled Add / tonal Retry buttons and error copy vs code (kept as code) — any real mismatch?

## Report → `docs/redesign-v3/runs/W2d/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
