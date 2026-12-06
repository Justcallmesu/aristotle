# MP6-D build report: multi-PC on the phone, options board

## Files (all new; nothing else touched, no git commands, no Gradle)
- `docs/design/multi-pc/options.html` (self-contained, ~294 KB; fonts and icons inlined, no network)
- `docs/design/multi-pc/options-src/`: `src.html`, `base.css`, `build.py`, `fonts.css` + `icons.json` (copied from `chat-errors/options-src`), `icons-abs.json` + `extract_icons.py` (9 icons read from `android/.../res/drawable`), `shoot.py` (how the shots were made), `contrast.py`
- `docs/design/multi-pc/notes.md`: Compose mapping per option, copy EN+ID, a11y/TalkBack, contrast table, slop audit, open questions
- `docs/design/multi-pc/shots/`: `opt-{a,b,c}-{light,dark}.png`, `…-id.png`, `shared-{light,dark}[-id].png`, `board-top.png`

## Options (each drawn in 9 states, light + dark, EN + ID; 5 shared screens drawn once)
- **A. PC chip row (recommended):** PC line under "Chats Stocks" becomes a permanent outlined chip (icon, name, caret) that is drawn in every Home state. Cost: `PcLine` → `PcChip`, "Retry now" moves to `OfflineNotice`; head +16 dp.
- **B. PC name as the title:** PC name takes the title slot with a caret; Chats / Stocks drop to a 20 sp line below; wordmark leaves Home. Needs the user's yes to overturning Q92.
- **C. PC button in the bottom bar:** outlined button between Search and ⋮ (Home) and between Holdings and ⋮ (Stocks); the only chrome on every page. Cost: two bottom bars, Scheduled icon leaves the Home bar; name is not at the top.

**Recommendation: A.** Smallest change, keeps Q92 and the Home head, replaces exactly the element M8 names. C is the fallback if +16 dp is too much.

## Verification
- `browser_exec` headless browser: opened `file://…/options.html`, 64 phones render, Literata / Atkinson loaded; all 16 shot combinations (A/B/C/shared × light/dark × EN/ID) captured; per shot, a script found no element outside its 393 dp screen.
- Looked at the shots (A light/dark-ID, B light/dark, C light, shared light); fixed: option C button was tonal (1.0:1 on the bar) → outlined; settings status line was clipped → wraps; Large text now uses a 12-character profile name as the worst case.
- Not verified: on-device 393 dp, font scale 1.3, TalkBack, a clickable prototype (board is static; Tweaks = language, theme, option, 48 dp overlay).

## Findings worth the PM's attention
- The bottom bar is the only chrome on every Home page (error pages included); but Stocks has its own `StocksBottomBar`, so C touches two files.
- Option A/B remove the inline "Retry now" from the PC line; today it is the only retry button while offline in Chats mode. It must move into `OfflineNotice`.
- Inactive PCs have no live status (only the active link is up): the sheet says "last used …" (needs MP2 `lastUsed`), never "offline". The unpair text names the next PC, so MP4 must pick it before the dialog shows.
- The ID app strings use two words for one action ("Sandingkan lagi" / "Pasangkan lagi"); the board keeps each where it is today.
- New icon needed: `ic_computer` (desktop_windows); fallback `ic_devices`. No new colour or token.

## Open questions for the user (also in `notes.md`)
1. Option A, B or C. 2. m11: Home mode global or per PC. 3. "Connected" notification shows the PC name (recommended yes). 4. Replace dialog: also "Add as a separate PC"? 5. Settings rows: actions behind a tap, always visible, or ⋮. 6. One PC only: keep or hide the caret. 7. Unpair text names the next PC. 8. Two removals in a row: replace or stack the banner.
