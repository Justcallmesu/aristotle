# Redesign v3 — spec

Third visual pass. v1 = TD1 (Q37–Q42), v2 = TD2/TR1–TR7 (Q74–Q79). Binding design today: `docs/design.md`.

## Requirement (user, 2026-12-08)
"Redesign Aristotle again, it's kinda rough for me. I want minimalistic, modern and cool. This colour palette and font
is good, but redesign the UI."

## Process (same as Q37 / Q74)
1. Scope answers (this file, Q165+).
2. Design board: clickable HTML mockups of 2–3 directions on the real screens (`docs/design/v3-redesign/`), light + dark.
3. User picks per screen; PM folds the pick into `docs/design.md` (binding).
4. Build tickets (`tickets.md`), theme/components first, then screen by screen.

## Decisions
| Id | Decision | Source / consequence |
|---|---|---|
| Q165 | Redesign v3 of the UI. Keep palette A (`docs/design.md` §1) and the fonts (Literata / Atkinson Hyperlegible Next / Mono, §2). Goal: minimalistic, modern, "cool". Shapes, layout, density, components and hierarchy are open. | User 2026-12-08. |
| Q166 | Android app only. Desktop app later, separately. | User 2026-12-08. |
| Q167 | What is rough: (a) too busy, too many boxes, cards and lines; (b) looks dated / too "Material default"; (c) spacing and hierarchy feel off. Not colour, not fonts. | User 2026-12-08. Same layer as Q74 (shapes/layout), but v2 did not fix it. |
| Q168 | Wave 1 keeps the `design.md` §7 rules (no glow/gradients/blur, verdigris = live work only, red = errors only, no decorative motion). "Cool" comes from layout, type scale and spacing. | User 2026-12-08. |
| Q169 | Rollout: wave 1 = Home + Chat (plus the shared theme/components they need); wave 2 = the rest (Settings, sheets, Stocks, pair, error pages, Cron). | User 2026-12-08. |
| Q170 | Animation comes later as its own wave (wave 3) after the visual redesign; it will supersede the §7 motion rule then, with its own design pass. Not in wave 1. | User 2026-12-08 ("add animation later"). |
| Q171 | Reference: Dribbble "Healthcare Telemedicine Mobile App Design" (Ronas IT, shot 27268354). Principles only, never a copy. PM reading of what it shows: near-black base, few large filled blocks instead of many outlined cards, no divider lines, tight 4–6 dp gaps between blocks, one big light-weight headline per block, high-contrast filled primary buttons, a floating bottom bar with the active item as a filled square. **The shot has no chat screen** (5 images: onboarding, appointments, dashboard, branding); the user named "the chat screen", so the PM reads it as "apply this look to our chat screen". | User 2026-12-08. PM reading — confirm. |
| Q172 | Conflicts between the reference and binding rules, to be shown on the board as Tweaks, not decided in advance: (a) pill buttons and pill nav (Q39/Q75 forbid pills); (b) multi-colour pastel blocks (palette A has one accent, reserved for live work; board uses only palette A tonal containers); (c) larger radii (24–28 dp on blocks vs Soft 16–20). | PM, 2026-12-08. User picks on the board. |
| Q173 | Home = option **B**, Chat = option **B** (board `docs/design/v3-redesign/mockups.html`, notes `design-notes.md`). Supersedes Q75's Home C and the v2 chat layout once folded into `docs/design.md`. | User 2026-12-08 ("go with B"). PM reads it as both Home and Chat. |
| Q174 | Board choices 3–9 (RD1 report), all as recommended: (3) corners **Soft**, no pills (Q39/Q75 stand; Q172a closed); (4) block radius **28 dp** (Q172c); (5) Home **floating bottom bar on**, Chats / Stocks as its tabs (supersedes Q92's title words and Q75's bottom app bar); (6) approval request in chat = **block docked above the composer**, keeping Q41's button order and not dismissible; clarify / sudo / secret prompts stay sheets (supersedes the approval *sheet* form of Q41, not its order); (7) model name **under the chat title** (composer chip goes); (9) Home B order **PC block first** (with New chat), then Live now, then History. | User 2026-12-08 ("accept all recommended"). |
| Q175 | (8) Home's live chats show **"Needs your approval"**: Home fetches the approval state it lacks today (the session list carries none, `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/SessionsScreen.kt:638`; the Running page gets it from `session.active_list`). A data change inside the Home ticket. | User 2026-12-08. |
| Q176 | Home's **Live now** shows only chats that are running or need the user (approval waiting). Live-but-idle chats (open in Hermes, no turn running) go to History with the others (RD6 R3, option a). | User 2026-12-14 ("R3. A"). |

## PM decisions (P-rows: technical / design consistency, from the RD2 gaps)
| Id | Decision | Why |
|---|---|---|
| P1 | Global M3 slots keep their v2 values (`titleLarge` 500, `headlineMedium` as v2). v3's weight-400 Literata headlines are new `AristotleTextStyles`: `pcName` (Literata 400 28 / 36) and `blockTitle` (Literata 400 22 / 28). `displaySmall` (unused before) becomes the Home title slot, Literata 400 36 / 44, −0.25 tracking. | `titleLarge` is used by Settings sheets, Stocks pages, sub-page top bars and Markdown h1/h2 (`ui/components/SubPageTopBar.kt:35`, `ui/chat/ChatMarkdown.kt:297`); a global change would restyle wave-2 screens half-way. |
| P2 | The waiting chip uses `shapes.small` (12 dp), not 10. | One radius per role; a 10 dp one-off is a token nobody else uses. |
| P3 | Stocks mode with the bar on: the same `FloatingBar` (Stocks active); Stocks content stays v2 with bottom padding that clears the bar; the head = `displaySmall` "Stocks" + the PC chip line as in v2 (the only PC switch in Stocks mode until wave 2 restyles Stocks). The PC block shows only in Chats mode. | Keeps PC switching reachable from Stocks without designing Stocks now. |
| P4 | Offline in the PC block: the name stays; an 18 dp `ic_cloud_off` (`onSurfaceVariant`) leads the status line, which reads "Offline since 09:12". Never red. | Carries v2's chip icon swap to the button that replaced the chip. |
| P5 | Live now rows and History rows: min height 56 dp (v2 list row). | Not given by the notes; v2 value. |
| P6 | Pages outside Home (Running page, search results) keep the v2 72 dp session row until wave 2. | Wave 1 scope (Q169). |
| P7 | New chat while connecting / offline: shown **disabled** (38 %), not hidden, so the PC block does not change height. | v2 hid the FAB; a block that jumps on every reconnect reads as a glitch. |
| P8 | Sheet prompts (clarify, sudo, secret) keep their countdown line. | Verified: the clarify path already renders it (`ui/chat/PromptSheet.kt:283`). |
| P9 | Bar semantics: Chats and Stocks are `Role.Tab` inside a `selectableGroup`; Scheduled and More are `Role.Button` outside that group. | Actions announced as "tab 3 of 4" would be wrong for TalkBack. |
| P10 | If the `session.active_list` read fails, Home shows Running only (no approval line), keeps the list, and retries on the next list refresh; no error UI for it. | The approval line is an extra; the list must never fail because of it. |
| P11 | Home's limits text row keeps v2's tap-to-expand "resets in…" lines (RD4 deviation accepted). | Dropping it would remove v2 behaviour; design.md only re-shaped the row. |
| P12 | Chat: when an approval becomes the current prompt while prompts are lowered, the screen raises it itself (existing `openSheet()`, no state transition changed). An approval is never left waiting with dead buttons (RD5 Q1). **Amended by RD5b (RD45 BLOCKER-1):** the raise happens only while no window covers the chat; a covered approval is hidden (disarmed) and re-raised with a fresh 600 ms arm when the last covering window closes (window list in design.md §5 Approval dock). | The dock has no re-open chip; a hidden approval stalls the agent; an approval armed under a sheet could be tapped by accident. |
| P13 | Chat status stack: its first line also names the link while it is not plain online (Offline / Reconnecting…), as v2's subtitle did, so the stack can show without live work (RD5 Q3). | The subtitle that carried it is gone; the link state must stay visible in a chat. |
| P14 | The top bar's model line reads profile + model + effort to TalkBack (new string, RD3b). | RD5 kept only the model label; the profile name became unspoken. |
| P15 | Stocks mode: the floating bar's actions become Stocks' own (News, Holdings, More = Alerts / AI track record / Broker fees / Settings, Add to watchlist); Stocks' v2 `BottomAppBar` goes. Chats mode keeps Scheduled + More. Same destinations, one bar (RD4 Q1). | Two stacked bars in Stocks mode; the content stays v2 until wave 2. |
| P17 | (U1, user "up to you" 2026-12-10 → PM took option a) RD45b MAJOR-A: when the docked approval changes host (chat ↔ subagent page) or moves on screen while waiting and open, it re-arms from zero (existing `hide()` + `openSheet()`); fix round RD5c + a short focused review of that change only, then install. | An arm that survives a move lets a double tap answer an approval. |
| P18 | (U2, user "sure" 2026-12-10) Add Robolectric + Compose UI test as test-only dependencies (ticket RD7, after RD5c); first tests: approval dock arming under cover / move, FloatingBar semantics. Install allowed per PROJECT.md (user approved). | Source-text tests cannot see windows covering or moving the approval. |
| P19 | The "approval moves under the finger" class came back a third time (RD5c found the composer path: removing a queued row, closing the slash menu). PM decision: stop listing causes. The approval block itself refuses taps until its on-screen position has been still for 600 ms (measured bounds in the window, any cause), on top of the existing arm. Cost: after a keyboard or fold animation the buttons wait ~600 ms after it settles; transcript scroll does not move the dock. RD5c's signature stays as the state-level re-arm. | Same class three rounds in a row means the rule is wrong, not the patch; a position guard covers causes nobody listed. |
| P16 | `SquareIconButton` gets a colour choice so the composer's Send (`primary`) / Stop (`errorContainer`) can use it, and a disabled ghost stays transparent (RD3 review MAJOR-1, MINOR-2). RD5 drew Send/Stop with `FilledIconButton` directly; RD3b moves them onto the component. | One square-button component, no look drift between Home and Chat. |
