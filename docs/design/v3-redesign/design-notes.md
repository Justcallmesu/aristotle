# Aristotle v3 — design notes (RD1: Home + Chat)

Status: **options, open** for RD2. Board: `docs/design/v3-redesign/mockups.html` (build: `python3 docs/design/v3-redesign/build.py`
from `src/`). Shots: `shots/` (every option, light + dark, 393 × 873 dp at scale 2; Q172 variants in `shots/variants/`).
Spec: `docs/redesign-v3/spec.md` Q165–Q172. Binding today: `docs/design.md` (v2). Nothing here is binding until the PM folds
the picks into `docs/design.md`.

What does not change: palette A (every value in design.md §1), the role rules (verdigris = live work only, red = Deny / Stop /
errors / "Needs your approval" only, `secondaryContainer` = your bubbles and tonal buttons), the three fonts and their loading
(design.md §2), Q67 sizes (40 dp visible buttons, 48 dp touch from `minimumInteractiveComponentSize`), the chat rhythm
(4 / 12 / 20 dp), the "N steps" folding (Q68 v2), every behaviour of the screens (§7). Motion is untouched (Q170: wave 3).

## 1. Surfaces and the one decision on each

| Screen | Surface | Decision |
|---|---|---|
| Home | Operate (with a Monitor strip: the PC) | Which chat needs me now; start a new one |
| Chat | Operate | Read the answer; allow / deny; steer, queue or stop |

## 2. The shared v3 language (each option uses it in a different dose)

The user's complaint (Q167) is about composition, so v3 changes containers, spacing, type scale and corners, never colour.
The reference's principles, translated to palette A and Compose:

| Reference principle | v3 rule | Compose |
|---|---|---|
| Near-black base, light mode on parchment | Page = `surface` (`#17130F` dark, `#F5EEDF` light) | unchanged `Surface(color = surface)` |
| Few large filled blocks instead of outlined cards | One block colour, **raised**: light `surfaceContainerLowest`, dark `surfaceContainerHigh`; things that sit on a block (field, queued row, meter track) use **raised-2**: light `surfaceContainer`, dark `surfaceContainerHighest` | `AristotleSurfaces.block` / `.onBlock`, a `CompositionLocal` set in `AristotleTheme` from `isDark` (roles only, no hex) |
| No divider lines | No `HorizontalDivider` on Home or Chat; groups separate by space and by block edges | delete dividers |
| 4–6 dp between blocks | `Spacing.blockGap = 6.dp` (new, off the 4 dp grid like the 2 dp Markdown gap) ; blocks inset `Spacing.blockGutter = 8.dp` from the screen edge; text inside a block at `Spacing.blockPadding = 20.dp` | `Arrangement.spacedBy(6.dp)`, `padding(horizontal = 8.dp)` |
| One big light/regular headline per block | Literata **400** for headlines (v2 used 500 / 600) | new Typography slots, §2.2 |
| Quiet small secondary text | 12–13 sp `onSurfaceVariant`, one line | existing `bodySmall` / `labelMedium` |
| High-contrast filled primary button | One 48 dp `primary` button per screen (New chat on Home; Allow once in the approval) | `Button(Modifier.height(48.dp).fillMaxWidth(), shape = LargeButtonShape)` |
| Floating bottom bar, active item a filled square | Opaque `surfaceContainerHighest` bar, 64 dp, inset 12 dp, **no shadow** (Q168); active item = 48 dp `primary` square with the filled icon | custom `FloatingBar` (§2.4); not M3 `NavigationBar` (its indicator pill and labels fight this) |
| Pastel multi-colour blocks | **Not used** (Q172 b): palette A has one accent, reserved for live work | — |

### 2.1 Shapes (Q172 a, b) — Tweaks "Corners" and "Block radius"

| Token (Compose) | Soft (rec.) | Pill | v2 today | Used for |
|---|---|---|---|---|
| `BlockShape` (new) | **28** (rec.) or 20 | 28 or 20 | — (cards were `large` 20) | Every block, the floating composer / dock |
| `shapes.large` | 20 | 24 | 20 | User bubble (A, B) |
| `shapes.medium` | 16 | 16 | 16 | Opened step list, queued row, inner field of C's dock (= block − 4 inset, concentric) |
| `shapes.small` | 12 | 12 | 12 | Code / output / command blocks |
| `ButtonShape` (40 dp) | 12 | 20 (pill) | 12 | Queue, Steer, text buttons |
| `LargeButtonShape` (48 dp, new) | 14 | 24 (pill) | — | New chat, Deny, Allow once |
| `SquareIconButtonShape` (40 dp) | 14 | 20 (circle) | 12 | Back, search, Send, Stop |
| `BarShape` (64 dp, new) | 24 | 32 (pill) | — | Floating bar |
| `BarItemShape` (48 dp, new) | 16 | 24 (circle) | — | Active bar item, A's New chat square |
| chips (`shapes.small`) | 10 | 16 (pill) | 12 | Waiting chip, model chip (A only) |

Soft keeps Q39 / Q75 ("no pills": every radius below half its control's height). Pill is the reference's look and needs a spec
decision replacing Q75. Block radius 28 reads like the reference on full-width blocks; 20 matches v2's cards.

### 2.2 Type (fonts unchanged; weights and scale change)

| Slot | v2 | v3 | Used by |
|---|---|---|---|
| `displaySmall` (new use) | unused | Literata 400 36 / 44, −0.25 tracking | Home title "Chats" (B, C with the bar on; Chats / Stocks words at the same size with the bar off) |
| `headlineMedium` | Settings large title 500 28 / 36 | Literata **400** 28 / 36 | B: the PC name as the PC block's headline |
| `headlineSmall` | 500 24 / 32 | keep 500 (sheets) | — |
| `titleLarge` | Literata 500 22 / 28 | Literata **400** 22 / 28 for block titles; wordmark stays 600 | Approval title in the dock (B, C), C's day headings, the unselected title word |
| `AristotleTextStyles.heroTitle` (new) | — | Literata 400 26 / 34, max 2 lines | C: the running chat's title in the hero block |
| `AristotleTextStyles.liveCardTitle` | 500 18 / 24 | Literata 400 20 / 26 | A: live card titles |
| `AristotleTextStyles.meterValue` (new) | `titleMedium` 600 16 | Atkinson 400 22 / 28, `tnum` | B: battery / CPU / RAM values |
| `AristotleTextStyles.promptHeadline` (new) | — | Literata 400 20 / 28, max 6 lines + "Show more" | C: your messages |
| `chatTitle` | Literata 500 18 / 24 | unchanged | Chat top bar |
| everything else | design.md §2 | unchanged | |

No text below 11 sp (the profile label under the avatar stays the 11 sp minimum). Literata 300 would match the reference's
"light" headline even more closely but needs a fourth downloadable weight; 400 is chosen so no font loading changes.

### 2.3 Spacing tokens (new, `ui/theme/Spacing.kt`)

`blockGap 6`, `blockGutter 8`, `blockPadding 20` (A keeps 16), `barInset 12`, `barBottom 8` (+ navigation-bar inset),
`Sizes.barHeight 64`, `Sizes.barItem 48`, `Sizes.squareButton 40`, `Sizes.largeButton 48`. List content under the floating bar
gets `contentPadding(bottom = 64 + 8 + 12)` so the last row can scroll clear of it.

### 2.4 Shared composables (RD3 foundation)

- `Block(modifier, content)` = `Surface(shape = BlockShape, color = AristotleSurfaces.block)`.
- `SquareIconButton(icon, label, onClick, filled = true)` = `FilledIconButton(Modifier.size(40.dp), shape = SquareIconButtonShape,
  colors = filledIconButtonColors(containerColor = AristotleSurfaces.block, contentColor = onSurface))`; `filled = false` → transparent,
  `onSurfaceVariant` icon.
- `FloatingBar(items, selected, trailing)` = `Surface(shape = BarShape, color = surfaceContainerHighest, tonalElevation = 0.dp,
  shadowElevation = 0.dp)` aligned `BottomCenter` in a `Box` over the list; `Row(SpaceAround)` of `BarItem` =
  `Surface(selected, onClick, shape = BarItemShape, color = if (selected) primary else Transparent, contentColor = if (selected)
  onPrimary else onSurfaceVariant, modifier = size(48.dp))` + filled icon when selected; the row is a `selectableGroup`, items
  `Role.Tab` with the existing `home_mode_*` / `cron_open` / `sessions_more` labels.
- `LargePrimaryButton(text, icon, onClick)` = `Button(height 48, fillMaxWidth, LargeButtonShape)`.

## 3. Home — three compositions

Real content in all of them (`SessionsScreen.kt`, `SessionRows.kt`, `PcStatusCard.kt`, `PlanLimitsRow.kt`, `ui/pcs/PcChip.kt`):
Chats / Stocks title words (Q92), PC chip + status line (Q161), profile avatar with its name (Q76 / TD2b), live sessions,
history by day (Pinned / Today / Yesterday / Earlier), New chat, PC status (Q78 / Q79: battery, CPU, RAM; opened: disk, uptime,
Hermes, Tailscale, address), Claude limits (Q83).

### A — Conservative: Tidy v2

What changes vs v2: same order. PC status card and the limits row become **one** block (`surfaceContainerLow`, `BlockShape`, inset
12, padding 16 / 14, the limits as a second row of 4 compact bars). The PC chip loses its 1 dp outline (name `labelLarge` + caret,
then "· via Tailscale"). Title words Literata 400 32 / 40. Live cards 6 dp apart, `BlockShape`, titles Literata 400 20 / 26. The
`BottomAppBar` becomes a `FloatingBar` (`surfaceContainer`) with search, Scheduled, ⋮ and New chat as a 48 dp `primary` square
(`BarItemShape`). Bar off: search and ⋮ move to the head as ghost `SquareIconButton`s, New chat becomes a 56 dp `primary` square
FAB (no shadow).
- Roles: `surface`, `surfaceContainerLow` (PC block, cards), `surfaceContainer` (bar), `primary` / `onPrimary` (New chat),
  `tertiary` (Running), `error` (Needs your approval), `secondaryContainer` (avatar).
- Typography: `displaySmall`-like 32 / 40 title (a `copy` of `displaySmall`), `liveCardTitle`, rest as v2.
- Build deletes: `PlanLimitsRow`'s own `Surface` (its bars move into `PcStatusCard`), the chip's `BorderStroke`, `BottomAppBar` +
  `FloatingActionButton` (`NewChatButton` becomes a `BarItem`), the `primaryContainer` FAB colour.
- Cost: small (TR-sized). Risk: "still looks like v2" — it answers (a) busy only a little and (b) dated only through the bar.

### B — Strong fit: a few large blocks (recommended)

What changes vs v2: Home is three blocks 6 dp apart, inset 8 dp:
1. **PC block**: the PC's name is the headline (`headlineMedium` Literata 400 28 + caret; a tap opens today's Switch PC sheet, so
   the chip's job and its accessibility node move here), "via Tailscale" under it, the three meters with values at 22 sp regular
   (`meterValue`) over 4 dp bars, the Claude limits as one labelled text row (Session 34% · Week 61% · Opus 12% · Sonnet 8%; a value
   ≥ 90% turns `error`, as the bar does today), and **New chat** as the screen's one 48 dp `primary` button. A ghost chevron
   (top right) opens the detail lines (disk, uptime, Hermes, Tailscale, address) inside the block.
2. **Live now**: `labelMedium` header + "See all" (the Running page, TY1); one row per live chat: status line (spinner + Running
   in `tertiary` · "443 messages"), title `bodyLarge` one line, time trailing. No cards, no horizontal scroll.
3. **History**: Pinned / Today / Yesterday / Earlier as `labelMedium` labels inside one block; rows = 52 dp time column + title.

Head: `displaySmall` "Chats", a filled search `SquareIconButton`, the avatar (40 dp, `SquareIconButtonShape`, name under it).
**Bar on (rec.)**: `FloatingBar` with Chats (active square) / Stocks / Scheduled / More; the bar replaces the Q92 title words, so
the head shows only the current mode's name. Bar off: the head shows the Chats / Stocks words (Q92 as today) and a More square.
- Roles: page `surface`; blocks `AristotleSurfaces.block`; meter track `AristotleSurfaces.onBlock`; bar `surfaceContainerHighest`;
  New chat + active bar item `primary` / `onPrimary`; live `tertiary`; waiting `error`.
- Typography: `displaySmall`, `headlineMedium` (400), `meterValue`, `labelMedium` headers, `bodyLarge` rows, `bodySmall` status.
- Build deletes: `HomePcChip` on Home (the name button in the PC block replaces it; `PcChip.kt` stays for the error pages' head
  until wave 2), `PlanLimitsRow` + `CompactBar` (text row), `LiveCards` / `LiveCard` / `CARD_*` tokens, `HomeModeSwitch` in the head
  when the bar is on, `HomeBottomBar` (`BottomAppBar`, FAB), `SectionHeader` outside blocks, `WORDMARK_*` scales.
- Risk: the PC block leads and is ~290 dp tall; Live now starts at ≈ 420 dp, still above the fold. It leads because New chat lives
  there (the main action) and every chat depends on the PC; if he would rather see live work first, the two blocks swap without
  other changes.

### C — Divergent: editorial, one hero block

What changes vs v2: no list containers. Under the title: the PC as three text lines ("little-boy ▾ · via Tailscale"; "Battery 58% ·
CPU 27% · RAM 7.0 / 11.5 GB" + chevron; "Session 34% Week 61% Opus 12% Sonnet 8%" + chevron, the limits as today's compact row
names them, "Claude limits" in its content description). Each chevron opens the details as more text lines. **One** hero block for live work: "Live now · 2"
+ See all, the running chat's status, its title at 26 sp Literata 400 (`heroTitle`, 2 lines), "443 messages · now", and the second
live chat as a quieter row inside the same block. History reads like a journal: Literata 400 22 day headings with the date
beside them, each row = time (12 sp) above the title (16 sp), 56 dp, no rows drawn, no lines. Bar on: the `FloatingBar` (tabs)
with New chat as a separate 64 dp `primary` square beside it; bar off: a full-width 48 dp New chat at the bottom.
- Roles: `surface`; one `AristotleSurfaces.block` (hero); bar `surfaceContainerHighest`; `primary` New chat; `tertiary`, `error`.
- Typography: `displaySmall`, `heroTitle`, `titleLarge` 400 day headings, `bodyLarge`, `bodySmall`.
- Build deletes: `PcStatusCard` (meters, bars, tiles: replaced by text lines), `PlanLimitsRow` (a text line; bars go, a value
  ≥ 90% turns `error`), `LiveCards`, `LedgerRow` (two-line rows instead), `HomeBottomBar`.
- Risk: the PC meters and limits become text only — this is v2's TD3 option C, which he did not pick. The two status lines are
  40 / 36 dp visible; their 48 dp touch areas come from the automatic expansion (Q67 exception, like the steps line).

## 4. Chat — three compositions

Real states drawn per option (`ChatScreen.kt`, `ChatItems.kt`, `Composer.kt`, `StatusStack.kt`, `PromptSheet.kt`): **waiting for
approval** (the turn's live steps line, the approval, composer busy with Stop), **busy while typing** (status stack: 2 Subagents
with their current step, 1 Background with Stop; a queued prompt; Stop · Queue · Steer + the hint), **done** (the "N steps" line
opened with a failed step and its output, Markdown with a code block and its Copy button, composer idle).

### A — Conservative: Tidy v2

Same structure and controls as today. Radii follow the tweaks (bubble `shapes.large`, status stack and composer `BlockShape`,
waiting chip and model chip `shapes.small`, Stop / Send `SquareIconButtonShape`). The subagent notification loses its
`surfaceContainerLow` box (icon + one quiet line).
- Build deletes: the notification card `Surface` in `ChatItems.kt`. Nothing else moves.

### B — Strong fit: blocks at the bottom (recommended)

- **Top bar**: back as a filled `SquareIconButton`; title `chatTitle`; line 2 = profile mark + "pm · claude-opus-5-5 · Medium ▾",
  a `TextButton`-like row that opens today's model sheet (`composer_model_chip` label). The model chip leaves the composer.
- **Transcript**: unchanged rhythm; assistant text has no container; your message is the `secondaryContainer` bubble; the opened
  step list is a `Block` with `shapes.medium`; code `surfaceContainerHighest` + Copy. The notification is a quiet line.
- **Dock** (everything that waits for the thumb), 6 dp apart, inset 8:
  - *Approval*: a `Block` above the composer in Q41's order: "Needs your approval" (`error`, hand) + "Waits 4:32 more" (`tnum`);
    `titleLarge` 400 "Run this command?"; the command in a mono `surfaceContainerHighest` block; "Reason Hermes gave: …";
    **Deny** (`OutlinedButton`, `error` content, `outline` border) and **Allow once** (`primary`) side by side, 48 dp, equal width;
    For this session / Always allow as text buttons (Always keeps its second step in place). Not dismissible, like the sheet;
    it disappears when the prompt settles. Clarify, sudo, secret and on-PC prompts keep the `ModalBottomSheet` (their text field
    and choice lists need the room).
  - *Running*: the status stack is a `Block` whose first line is the live state ("Running · step 8" in `tertiary` + spinner +
    See all), then "2 Subagents" and "1 Background" with today's rows. The top-bar subtitle no longer carries the status.
  - *Composer*: one `Block` with the field, attach (ghost square), Send (`primary` square) / Stop (`errorContainer` square) /
    Stop · Queue (tonal) · Steer (filled) + hint; the queued prompt is a `shapes.medium` `onBlock` row inside it.
- Build deletes: `ComposerWaitingChip` (approval) — kept for clarify/secret as the sheet's re-open handle; `ModelChip` in the
  composer (moves to `ChatTopBar`); the subtitle's lead (moves to the stack's first line); the notification `Surface`;
  `StatusStack`'s own `medium` surface becomes `Block`.
- Risk: Q41 named a sheet for approvals; the dock keeps its order, its non-dismissibility and its thumb position, but it is a
  spec change. A long command scrolls inside its block (max 5 lines, then horizontal + vertical scroll as the sheet does).

### C — Divergent: a document with one dock

- **Transcript**: your messages are **headlines**: Literata 400 20 / 28 (`promptHeadline`), left-aligned, under a small "You"
  label (new string), 28 dp above; Hermes answers below in Atkinson 15 / 23. No bubbles at all.
- **Top bar**: as B.
- **Dock**: one `Block` at the bottom holds everything: a header line (live: "Running · step 8" + "2 Subagents · 1 Background ▴"
  that opens the rows in place; waiting: "Needs your approval" + countdown), the approval (as B, no own block), the queued row,
  and the field as an inner `shapes.medium`-concentric surface (`onBlock`, radius = block − 4). Idle, the dock is just the
  composer.
- Build deletes: `UserBubble` (→ `UserTurnHeadline`), the separate status-stack surface, the waiting chip, the model chip, the
  notification surface.
- Risk: a long prompt as a 20 sp serif headline takes room (cap at 6 lines + "Show more"); a pasted log in a headline face reads
  oddly (render pasted code / > 6 lines in the body face instead).

## 5. Contrast (palette A pairs that v3 adds; WCAG, computed by `src/contrast.py`)

| Pair | Light | Dark |
|---|---|---|
| onSurface / raised block (`surfaceContainerLowest` · `surfaceContainerHigh`) | 15.2 | 11.6 |
| onSurfaceVariant / raised block | 8.1 | 7.9 |
| tertiary (Running) / raised block | 6.1 | 8.3 |
| error (Needs your approval, Failed) / raised block | 6.3 | 8.7 |
| primary (See all, links) / raised block | 12.7 | 10.4 |
| onSurface / raised-2 (field, queued row: `surfaceContainer` · `surfaceContainerHighest`) | 12.1 | 10.1 |
| onSurfaceVariant / raised-2 | 6.4 | 6.8 |
| onPrimary / primary (New chat, Allow once, active bar item) | 11.6 | 10.6 |
| onSurfaceVariant (bar icons) / bar `surfaceContainerHighest` | 5.6 | 6.8 |
| tertiary / surfaceContainerLow (A cards) | 5.1 | 9.7 |
| error / surfaceContainerLow (A cards) | 5.3 | 10.2 |

All text ≥ 4.5:1. Non-text: the active bar square vs the bar is 8.9 / 9.0. Block edges against the page are a tonal step
(1.1 light, 1.3 dark) like every M3 surface; blocks are not controls, their content and touch targets identify them, and the
bar is opaque, so nothing depends on seeing an edge. Meter tracks on a block are 1.3 / 1.2 (as v2's 1.2); the value is always
text. **Avoided:** `tertiary` on `primaryContainer` is 4.47 in light, so no block uses `primaryContainer` behind live text.

## 6. Data check (claude-design pitfall 8)

| Drawn | Source | Status |
|---|---|---|
| Live rows: Running, message count, "now" | `session.list` (`SessionSummary.running`, `messageCount`) | in the app |
| "Needs your approval" on a Home live row (Tweak "Approval on Home", default shown) | `session.active_list` status `waiting` (`RunningWork.kt`, read today by the Running page only) | **needs data wiring** in RD4 (read once with the list, as the Running page does); switch the tweak off for what the list gives |
| "Running · step N" | `ChatState.step` | chat only (never drawn on Home: the list has no step) |
| Live card's last step (v2 board) | — | not drawn (no field) |
| Battery / CPU / RAM, details | `PcStatus` (`/v1/pc-status`) | in the app; values from the v2 card board |
| Claude limits | `HomeLimits` / `PlanUsage` | in the app; **percentages are samples** |
| Subagent goal + current step, background command + uptime + Stop | `Subagent.lastLine`, `BackgroundProcess` | in the app |
| Model · effort | `ChatState.model`, `reasoningEffort` | in the app |

## 7. Behaviours every restyle must keep (reviewer brief, highest stakes)

Approval: Q41 order, no swipe-dismiss while pending, withdrawn → "Answered elsewhere", `already_resolved` snackbar, Always's second
step. Stop never confirms (Q69); Steer off while a prompt waits; Queue / Steer only with text. Background Stop opens the confirm
dialog with its arm delay (Q77). PC switch: one TalkBack node "Switch PC. Current: little-boy, connected", sheet focus rules,
offline icon swap, never red. Avatar disabled at 38 % while offline. Pull-to-refresh, paging at the list end, long-press actions
on rows, search mode replacing the head, error pages keeping the head. Reduced motion: spinners static. Text size 1.15 / font
scale 1.3: B's limit values and C's PC line wrap by group, never clip.

## 8. Slop self-audit (claude-design ten tells)

| # | Tell | Today | Home A | Home B | Home C | Chat A | Chat B | Chat C |
|---|---|---|---|---|---|---|---|---|
| 1 | Tech gradient | no | no | no | no | no | no | no |
| 2 | Generic tech hue | no | no | no | no | no | no | no |
| 3 | Feature-tile grid | no | no | no (meters are three readings of unequal weight, no icons) | no | no | no | no |
| 4 | Accent rail | no | no | no | no | no | no | no |
| 5 | Unearned blur | no | no | no | no | no | no | no |
| 6 | Monument stat | no | no | no (meter values 22 sp regular, not display) | no (hero is a chat title, content) | no | no | no |
| 7 | Icon topper | no | no | no | no | no | no | no |
| 8 | Center stack | no | no | no (only the New chat label is centred) | no | no | no | no |
| 9 | Default type | no | no | no | no | no | no | no |
| 10 | Wrong surface | no | no | near-miss: the PC block leads an Operate screen (§3 B risk) | no | no | no | no |
| | **Score** | 0 | **0/10** | **0/10** | **0/10** | **0/10** | **0/10** | **0/10** |

Bugs fixed during review (not slop): the steps line wrapped "Running · 4 / steps" and "· 1 / failed" (labels now never wrap,
only the tool name ellipsizes); code text ran under the Copy button (44 dp right padding); A's meters did not fill the block;
B's limits wrapped onto a ragged second line (now a labelled row of four); "done" phones opened at the end so the opened steps
were off screen (they now scroll into view; the clickable path still opens at the end, as the app does).

## 9. Open choices for the user (RD2) — recommendation first

1. **Home: B** (blocks) · A (tidy v2) · C (editorial).
2. **Chat: B** (blocks at the bottom) · A (tidy v2) · C (document + dock).
3. **Corners (Q172 a): Soft** (no pills, Q75 kept) · Pill (the reference's look; replaces Q75).
4. **Block radius (Q172 b): 28** · 20.
5. **Home bottom bar (Q172 c): On**: floating bar with Chats / Stocks / Scheduled / More as tabs, active = filled square; it takes
   over the Q92 title words (the head shows the current mode's name) · Off: title words stay, search / More in the head.
6. **Approval in chat (B / C): docked block above the composer** (Q41 order and non-dismissibility kept; clarify / sudo /
   secret stay sheets) · today's red chip + sheet.
7. **Model: in the chat top bar under the title** (B / C) · the composer chip (today / A).
8. **"Needs your approval" on Home: wire it** from `session.active_list` (small data ticket in RD4) · keep Home to what
   `session.list` gives (Running only).
9. If Home B: **PC block first** (New chat at the top of the thumb's reach) · Live now first.

## 10. Suggested build tickets (after RD2)

- **RD3 Foundation**: `Shape.kt` (BlockShape, LargeButtonShape, BarShape, BarItemShape, Soft/Pill values), `Spacing.kt` tokens,
  `Type.kt` slots (§2.2), `AristotleSurfaces` local, `Block` / `SquareIconButton` / `FloatingBar` / `LargePrimaryButton` in
  `ui/components/`, design.md §3/§4 update. Unit-test nothing visual; a Compose test for `FloatingBar` selection semantics.
- **RD4 Home**: `SessionsScreen.kt` (head, blocks, bar), `PcStatusCard.kt` (B: head + meters + New chat in the block),
  `PlanLimitsRow.kt` (text row), `SessionRows.kt` untouched (data); if pick 8 = wire: `SessionsViewModel` reads
  `session.active_list` with the list.
- **RD5 Chat**: `ChatScreen.kt` (top bar with model), `Composer.kt` (block, no model chip), `StatusStack.kt` (live line),
  new `ApprovalDock` reusing `PromptSheet`'s approval content, `ChatItems.kt` (notice line; C: `UserTurnHeadline`).
- **RD6**: on-device shots vs this board (Poco, light + dark, font scale 1.3).

## 11. New strings (EN / ID)

Only Chat C adds copy: "You" / "Anda" (label above your prompt). Everything else on the board reuses `strings.xml` keys
(`home_mode_*`, `sessions_*`, `pc_*_label`, `plan_*`, `chat_*`, `composer_*`, `prompt_*`, `status_*`, `running_see_all`).
