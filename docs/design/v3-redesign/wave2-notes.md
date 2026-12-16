# Wave 2 design board: notes (W2D)

Board: `docs/design/v3-redesign/wave2-mockups.html` (136 phone frames = 68 screens, each light + dark).
Build: `python3 wave2-build.py` (reads `src/board.css` + `wave2-style.css` + `wave2-{lib,settings,sheets,stocks,pair}.py`). Fonts load from Google Fonts like the approved board, so view it online. `?only=<option id>` shows one option; `?theme=light|dark`.

Look change only. Palette A, fonts, tokens, 28 dp blocks, 6/8 dp gaps, no dividers, floating bar, one filled 48 dp button per page, Soft corners. Stock values use `StockColors` plus arrow and sign. Strings come from `strings.xml` (EN). Names, addresses, prices and times are sample values, not live data.

**Frame size.** The brief says 360 × 800 dp and the frames use it. The approved Home/Chat board says 393 × 873 dp. Compare layouts, not pixel positions, against that board.

## Changes vs v2, per screen

- **Settings list**: hero title (Literata 36), the 4 existing groups as 4 blocks, rows 64 dp with icon, title, summary, chevron. No lines between rows, no section captions.
- **Settings sub pages** (Connection & PCs, Notifications, Appearance, Language, Security, Stocks, About, Battery guide, Connection history, Licences, What's new): Literata page title with back square button, one block per old `RowGroup`, switches and radios inside the block. Connection & PCs: address rows grouped Wi-Fi then Tailscale, source tag and "worked …" text. Fingerprint in mono. Licences: one block with the list rows. What's new: markdown inside one block.
- **Sheets** (Theme, Switch PC, Model, session View / Hermes profile / row actions, Stock code search, Watchlist actions, Holding form, Sudo/secret prompt, Track-record scoring): raised block, 28 dp radius, no divider lines, rows 48-56 dp. Dialogs (Unpair a PC, Delete address, Allow notifications, Delete job): the same block, text buttons, one filled/err action.
- **Stocks Home**: hero title, market line as caption, watchlist rows inside one block (ticker, name, sparkline, price, arrow + signed change), Screener row, holdings block, news strip. Today's per-stock cards are gone.
- **Stock detail**: price header and chart in one block with range chips 1D/5D/1M/6M/1Y and a candles/line toggle, then blocks for your holding, AI analysis, key numbers and news. Verdict is a word plus a StockColors container.
- **Alerts, AI track record, Screener, 08:30 brief**: rows in one block each; right/wrong are words plus StockColors containers.
- **Pair**: Literata title, Scan QR code is the single filled 48 dp button, Continue tonal. Fields inside one block. Fingerprint: 16 mono groups in a grid, "They match, pair" is the filled button. Errors and the "PC removed this phone" banner are in-block messages.
- **State pages** (Offline, Hermes not running 4503, Hermes updated 4505, Certificate changed, Chat list failed, Can't open the pairing): left-aligned Literata headline, reason, one filled action. The Phone / Hermes / Chat strip stays above the headline (AE3). No icon above the headline.
- **Cron**: list rows in one block with a status icon plus words; job page facts as label/value pairs; form with chips for the schedule type; "New job" in a floating bar.

## Open A/B questions (recommended first)

1. **Settings: A grouped list + sub pages (recommended) vs B one long page.**
   - A is today's structure. The rows are unchanged, so it costs only restyling.
   - B removes a tap per setting but makes one long scroll with the Connection rows (fingerprints, many addresses) dominating. It needs section headings, which the app does not have, and it merges the 7 `SettingsPage` routes and their back stack. It is a navigation change, not just a look change.
2. **Stocks Home: A watchlist first (recommended) vs B holdings first.**
   - A keeps the `StocksHomeBody` order. B moves the holdings block up; it is useful for holders but pushes the watchlist down, and with no holdings the empty row sits on top.
   - Either is a reorder in `StocksHomeBody`, no data change.
3. **Stock detail chart: A chart inside a block (recommended) vs B chart on the page surface.**
   - B gives the chart about 16 dp more width and makes the price the page title. The first element is not a block, so it breaks the block rhythm, and candles lose the raised-block contrast.
   - The chart canvas (`PriceChart`) changes size and background either way.
4. **Sheets: A floating, 8 dp inset, 28 dp all corners (recommended) vs B full-width bottom sheet with a grab handle.**
   - A matches the floating bar and the approval block. B is the stock Material bottom-sheet pattern, so the code change is smaller.
   - B is only drawn for Theme and Model. Pick A or B for all sheets; dialogs are the same in both.

## Inventory: screen → source file (`android/app/src/main/java/io/github/justcallmesu/aristotle/…`)

| Board screen | Source |
|---|---|
| Settings list | `ui/settings/SettingsList.kt`, `SettingsPage.kt` |
| Settings long page (B) | new; would replace `SettingsList` + sub-page routes |
| Connection & PCs | `SettingsConnection.kt`, `SettingsPcs.kt`, `SettingsModel.kt` |
| Notifications, Appearance, Language, Security, About | `SettingsScreen.kt`, `UpdateRow.kt` |
| Stocks settings | `ui/stocks/StocksSettings.kt` |
| Battery guide | `BatteryGuideScreen.kt` |
| Connection history | `ConnectionHistoryScreen.kt` |
| Licences | `LicencesScreen.kt` (assets `licences.json`) |
| What's new | `WhatsNewScreen.kt` (asset `changelog.md`) |
| Theme sheet | `SettingsScreen.kt` / `SettingsSheets.kt` |
| Switch PC | `ui/pcs/SwitchSheet.kt` |
| Model sheet | `ui/chat/ModelSheet.kt` |
| Sudo/secret prompt | `ui/chat/PromptSheet.kt` |
| Session View / Profile / Row actions / Rename | `ui/sessions/SessionSheets.kt` |
| Stock code search, Watchlist actions, Holding form, Scoring sheet | `ui/stocks/StocksSheets.kt`, `TrackRecordScreen.kt` |
| Unpair, Delete address | `SettingsPcs.kt`, `SettingsSheets.kt` |
| Allow notifications | `NotificationPermissionPrompt.kt` |
| Stocks Home | `ui/stocks/StocksHome.kt` |
| Stock detail, analysis | `StockDetailScreen.kt`, `PriceChart.kt`, `AnalysisSection.kt`, `VerdictCard.kt`, `StockParts.kt` |
| Alerts | `AlertsScreen.kt` |
| AI track record | `TrackRecordScreen.kt`, `TrackParts.kt` |
| Screener | `ScreenerScreen.kt`, `ScreenerParts.kt` |
| 08:30 brief | `BriefScreen.kt` |
| Pair, Fingerprint | `ui/pair/PairScreen.kt`, `FingerprintCard.kt` |
| State pages | `ui/StatePages.kt` |
| Cron list, job, form, delete | `ui/cron/CronScreen.kt`, `CronFormPage.kt` |

## Not mapped or not drawn

- Not drawn: Stocks Holdings page, News page, Fees page, Screener settings page and its "Screener list" edit sheet (`StocksPages.kt`, `ScreenerSettingsScreen.kt`), the QR camera view (`QrScanner.kt`), and the Update row's progress states (`UpdateRow.kt`; only the About row shape is shown). They should follow the same block-and-rows pattern.
- Not read in full: `AnalysisSection.kt`, `TrackRecordScreen.kt`, `ScreenerScreen.kt`, `BriefScreen.kt`, `PromptSheet.kt`, `ModelSheet.kt` and the Cron bodies were mapped from composable names and `strings.xml`. Their less common states (per-section errors, long lists) may differ from the mockups.
- Not mapped: the PC name (the protocol has none; the board shows hostnames as sample data), the Hermes protocol version in the 4505 page text (no constant found in the Kotlin sources).
- Indonesian copy was not drawn (EN only).
- The Phone / Hermes / Chat strip values on state pages are sample states.
- Motion (wave 3) is not designed.

## Verification

Rendered in the browser (session `w2d`, 1840 px viewport, fonts loaded). I looked at screenshots of every option group in light and dark: Settings list, Stocks Home A/B, Stock detail A, Pair, state pages, Cron and sheet A, plus the other option groups through a scripted check. A DOM script over all 136 frames found no horizontal overflow except the intended peeking news-strip cards, no text under 11 px, and all three fonts loaded. I did not individually inspect every frame of the Settings sub pages, Alerts / Record / Screener / Brief and sheets B/D by eye after the last rebuild. Contrast was not measured with a tool.

Screenshots: `docs/redesign-v3/runs/W2D/w2d-settings-list.png`, `w2d-stock-detail.png`, `w2d-stocks-home.png`.
