# AE1 build report: error pages options board

## Files created (all under `docs/design/chat-errors/`, plus this report)
- `options.html` (self-contained, 265 KB; fonts and icons inlined, no network)
- `options-src/` : `src.html`, `base.css`, `build.py`, `fonts.css` + `icons.json` (copied from `docs/design/v2/screener-src/`)
- `notes.md` : Compose mapping, replacement text for design.md §5, strings (EN/ID), contrast table, slop audit
- `shots/` : `opt-{a,b,c}-{light,dark}.png` (EN), `opt-{a,b,c}-{light,dark}-id.png` (ID), `board-top.png`
- No app code, design.md, spec, boards, skills or memory touched. No git commands run.

## Options (all 7 states, light + dark, EN/ID switch)
- **A. Margin note** (conservative): today's page re-typeset; action pinned full-width in the thumb zone, details behind a "Details" row. Cheapest; still plain text.
- **B. Link path** (recommended): a 3-tile strip (Phone / Server / Hermes; in chat Phone / Hermes / Chat) shows where the link stops, then title, paragraph, retry cue, mono details caption; action pinned. Most beautiful and explanatory; needs one new composable plus a written §7 exception (strip above the headline), and a stacked fallback at font scale > 1.15.
- **C. Bottom panel**: title alone above a tonal non-modal panel holding cause, fact rows (PC / Next try / Details) and the action. Best treatment of "details, secondary"; the upper third is empty and the title height varies per state.
- Retry cue (4503 every 10 s, busy chat every 15 s): one tabular line "Trying again in 12 s" + a 4 dp determinate `tertiary` bar, updated once per second; text-only under reduced motion; not a live region (would be spoken each second).

**Recommendation: B.** Fallback A if the new component is unwanted.

## Screenshots
`docs/design/chat-errors/shots/opt-a-light.png`, `opt-a-dark.png`, `opt-b-light.png`, `opt-b-dark.png`, `opt-c-light.png`, `opt-c-dark.png` (each shows the 4 list pages + 3 chat pages; `-id` variants for Indonesian).

## Verification
- `browser_exec` (headless browser): opened `file://…/options.html`, 42 phones render, fonts loaded (Literata, Atkinson), Details toggle works, language/theme switches work.
- Per shot (12 combos), script checked: no horizontal overflow in titles, paragraphs, tiles, details or buttons; nothing within 8 px of the screen edge; no scroll overflow; button wrapper is 48 dp. Looked at the shots; fixed: action not pinned, board row wrapping, tile clipping in ID (shortened 2 status words).
- Not verified: on-device at 393 dp, font scale 1.3, TalkBack.

## Contrast
No new colours or tokens, so nothing to approve. Pairs used are in `notes.md` (all text ≥ 5.6 light / 6.8 dark; lowest is onSurfaceVariant on surfaceContainerHighest 5.6; non-text connector `outline` 3.7 / 5.1).

## Real page meanings (checked against ConnectionPage.kt / SessionsScreen.kt)
Matches the brief. Certificate page = the PC answered with a different certificate from the pairing one (copy now says: pair again if you deleted the key, otherwise another device may be answering). List-failed takes `listProblem`; today's list-failed button is "Retry now", I used "Retry" (brief).

## Open questions for the user
1. Pick A, B or C (B needs the §7 exception for the strip above the headline).
2. `ConnectionPage` currently fills `%1$s` with the display address, not the PC name; the copy here uses the PC name (`cachyos-asus-1`) on all pages, chat pages included. Does the app have the PC's name at hand on those screens? (AE2/AE3 to confirm.)
3. Certificate details line and `session.list failed: 5000` on the board are illustrative; real strings come from `LinkState`/`listProblem`.
4. Copy changed from today's strings (marked in `notes.md`): "laptop" became "PC", list/unknown titles say "chat" instead of "sessions/conversation". Confirm the wording.

## Proposed skill notes (not applied)
- claude-design: for error-page boards, show the live retry cue as one tabular line plus a determinate bar, and state that it must not be a live region (spoken every second).
- When a board row holds N phones at 413 px, make the container wide enough (N*413 + gaps) or rows wrap and screenshots mis-crop.
