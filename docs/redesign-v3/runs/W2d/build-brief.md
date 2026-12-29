# W2d — Stocks Home onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `1e4032c`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(W2-Q2 A order kept, **W2-Q2a look only**, P1 type slots, P22 row heights), `docs/design/v3-redesign/wave2-notes.md:6,15`, and the board
source `docs/design/v3-redesign/wave2-stocks.py` (`wl_block`, `market_line`, `hold_block`, `screener_row`, `news_strip`, `home_a`,
`home_empty`, `home_error`; CSS `wave2-style.css`). Code: `ui/stocks/StocksHome.kt` (`StocksHomeBody` :107, `StocksHomeList`,
`MarketStatusLine`, `WatchRow`, `EmptyWatchlist`, `NoHoldingsRow`, `HoldingsCard`, `NewsHeader`, `NewsStrip`, `NewsCard`).
**Pattern = Settings as built in W2c–W2c4**: `Block`, `BlockSlice`, `RowGroup`/`SettingRowLayout` (`ui/settings/SettingsScreen.kt`), the
Settings list hero (`SettingsList.kt`), `Sizes`, `Spacing`, and tests `SettingsBlocksUiTest` / `SettingsPagesBlocksUiTest`. Reuse; no
second block/row component. Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope (Stocks Home only; stock detail is W2d2)
Hero title, market line as a caption, watchlist rows inside one block (ticker, name, price, arrow + signed change with `StockColors`;
today's per-stock cards go), Screener row, holdings block, news strip — per the board, today's order (W2-Q2 A). Empty watchlist, no
holdings, offline/muted and error states keep their content and actions, restyled per `home_empty` / `home_error`.

## Invariants
Every row/button keeps its text, click target, enabled/offline state, values, labels (setup labels, muted labels), callbacks and
navigation; quote/as-of/market text unchanged; change colour still `StockColors` plus arrow and sign (never colour alone); lazy lists stay
lazy; TalkBack: one node per row as in W2c3, headings stay headings, content descriptions unchanged; no ViewModel/data change.

## Known board-vs-code gap (W2-Q2a) — CORRECTED by the PM after the first stop
The earlier line here ("no sparkline data") was wrong: `WatchRow` draws `Sparkline(quote.spark, …)` (`StocksHome.kt:282`) and the board
draws one too (`wave2-lib.py:99,117`). **Keep the sparkline.** Keep every element the code has that the board does not draw: Brief card,
Alerts row, Screener section with its candidates, "See all (N)"/"Open" and state messages, "All news" button, news ticker chips, the
clickable Holdings block (add a chevron like a Settings row). Restyle them with `Block`/`RowGroup`/`SettingRowLayout`; nothing is removed.
Board tickers, prices and names are samples.

## Tests and verify
- Update tests that pin the old look, with the reason. Add UI tests that fail on single one-line mutations in a scratch copy of `android/`
  (never via git): watchlist block → `Column`, a watch-row height/inset, holdings block → `Column`, change colour/arrow lost. For lazy
  lists a source pin like `SettingsPagesBlocksUiTest` is acceptable; say which.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with the
  process tool; unrelated timing tests (LinkManagerTest, PcSwitcherTest) failing: report the text, don't silently rerun.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe (scratch
copy). Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills,
memory, agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`.
**Stop and report** if the board shows another row, control or data the code lacks (beyond the sparkline), or the reverse, or a change
needs a ViewModel or navigation change.

## Report → `docs/redesign-v3/runs/W2d/build-report.md`
Per section: change with `file:line`, board vs code differences, tests + single-mutation RED, gate result, deviations.
