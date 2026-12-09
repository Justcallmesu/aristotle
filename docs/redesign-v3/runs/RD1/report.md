# RD1 report — redesign v3 options board (Home + Chat)

## Files created (all new; nothing else touched, no commits)
- `docs/design/v3-redesign/mockups.html` — the board (76 KB, self-contained except the Google Fonts + Material Symbols links).
- `docs/design/v3-redesign/design-notes.md` — per option: changes vs v2, Compose mapping (roles, Typography slots, Shapes,
  spacing tokens, composables), what the build deletes, slop scores, data check, behaviours to keep, open choices, tickets.
- `docs/design/v3-redesign/shots/` — 32 PNGs: `home-{t,a,b,c}-{light,dark}.png`, `chat-{t,a,b,c}-{approval,steer,done}-{light,dark}.png`
  (393 × 873 dp at scale 2, every tweak at its recommended default). `shots/variants/`: Pill + radius 20 (Home B, Chat B
  approval), bottom bar off (Home A / B / C), Home B without the approval state.
- `docs/design/v3-redesign/build.py` + `src/` (`index.html`, `board.css`, `data.js`, `screens.js`, `board.js`, `contrast.py`,
  `shoot.py`). Rebuild: `python3 docs/design/v3-redesign/build.py`.

## Options (3 lines each)
**Home A — Tidy v2 (conservative).** Same order as today; PC card + limits merge into one block, the PC chip loses its outline.
Live cards 6 dp apart with Literata 400 titles; the bottom app bar becomes a floating opaque bar with New chat as its filled square.
Smallest change, smallest answer to "too busy".

**Home B — A few large blocks (strong fit, recommended).** Three blocks 6 dp apart: PC (its name is the headline, meters, limits,
New chat as the one high-contrast button), Live now (rows, no card carousel), History (day labels inside one block).
Big Literata 400 "Chats" title; floating bar with Chats / Stocks / Scheduled / More, active item a filled square.

**Home C — Editorial, one hero (divergent).** No list containers: the PC and limits are three text lines, one hero block holds the
live work with the running chat's title at 26 sp, history reads like a journal under Literata day headings.
New chat is a filled square beside the bar. Risk: meters become text only (his v2 TD3 rejected that direction).

**Chat A — Tidy v2 (conservative).** Same structure and controls; radii follow the tweaks; the subagent notice loses its box.
Waiting chip + sheet and the model chip stay where he knows them.
Lowest cost.

**Chat B — Blocks at the bottom (strong fit, recommended).** Square back, title + profile + model in the top bar (the chip leaves the
composer). The approval docks above the composer as a block in Q41's order with Deny / Allow once at 48 dp in thumb reach;
the live line and the status stack share one block; the composer is one block.

**Chat C — Document + one dock (divergent).** Your prompts are Literata headlines (no bubbles), Hermes answers below in Atkinson.
Every control (live line, subagents / background, the approval, the field) sits in one dock block.
Risk: long or pasted prompts as serif headlines (cap 6 lines, code in the body face).

## Slop scores (claude-design ten tells)
Today 0 · Home A 0/10 · Home B 0/10 (near-miss on #10: the PC block leads an Operate screen; choice 9) · Home C 0/10 ·
Chat A 0/10 · Chat B 0/10 · Chat C 0/10. Layout bugs found in review and fixed: wrapped steps-line labels, code under the Copy
button, A's meters not filling, B's ragged limits row, "done" phones hiding the opened steps.

## Open choices (recommendation first)
1. Home: **B** · A · C.
2. Chat: **B** · A · C.
3. Corners (Q172 a): **Soft** (keeps Q75 "no pills") · Pill.
4. Block radius (Q172 b): **28** · 20.
5. Home bottom bar (Q172 c): **On** — floating bar with Chats / Stocks as tabs, which takes over the Q92 title words · Off — words
   stay, search / More in the head.
6. Approval in chat: **docked block above the composer** (Q41 order and non-dismissible kept; clarify / sudo / secret stay
   sheets) · today's chip + sheet.
7. Model: **top bar under the title** · composer chip.
8. "Needs your approval" on Home: **wire it** from `session.active_list` (the Running page already reads it) · leave Home to
   `session.list` (Running only).
9. Home B order: **PC block first** (New chat at the top) · Live now first.

## Verified
- Board opened in the browser tool (served on 127.0.0.1:8731, server stopped after): 33 phones render, fonts load (Literata 400–600,
  Atkinson Next / Mono 400–600, Material Symbols), **no console errors** on load or after cycling every tweak.
- Clickable path: Home B → tap a live row → Chat B (done) → tap "5 steps" opens / closes → Back → Home; the same on board phones
  (Home C → chat C → back). Language ID, hide/show tweaks bar checked.
- All 32 default shots + 9 variants taken and looked at; contrast of every new text pairing ≥ 4.5:1 (`src/contrast.py`, notes §5).

## Not verified
- On a phone (no `adb` run): real-size feel, Poco rendering of Literata 400 at 36 sp, the floating bar over the gesture area.
- Compose feasibility is argued from standard parts (Surface, FilledIconButton, Button, custom bar), not prototyped in code.
- Font scale 1.3 / text size 1.15 and TalkBack: not exercised on the board (wrap rules are written in notes §7).
- Pill + ID together on every screen (spot-checked on four).
- The approval-on-Home state and the four limit percentages are drawn, not live data (marked on the board and in notes §6).

## Constraint conflicts
None makes a reference principle impossible. The reference's vivid pastel blocks cannot exist under palette A (already Q172 b;
the board uses one tonal "raised" block colour). The floating bar has no shadow (Q168), so it separates by its opaque tonal fill
(1.3–1.4:1 against the page) — enough on the shots, to be confirmed on the device in RD6.
