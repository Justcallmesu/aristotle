# Aristotle — design spec (binding)

Source: spec Q37–Q42, approved from `docs/design/design-notes.md` + `mockups.html` (palette A); v2 Q75 (Soft); **v3 (wave 1: Home +
Chat), spec Q165–Q175**, picks Home B, Chat B, Soft corners, `BlockShape` 28 dp, Home floating bar on, from
`docs/redesign-v3/spec.md` and the board `docs/design/v3-redesign/mockups.html` (notes `docs/design/v3-redesign/design-notes.md`).
Every Compose UI ticket (T07, T09–T19, RD3–RD5) follows this. Rules marked "(v3, Q17x)" replace the v2 rule they sit on; v3 changes
Home and Chat only, every other screen keeps its v2 rules until wave 2. Built only from Material 3 Compose + a custom `MaterialTheme` (colorScheme, typography, shapes).
No blur, no gradients, no web-only effects. Deviations need a spec decision.

## 1. Colour (palette A, Q38)

**No dynamic colour.** No `dynamicLightColorScheme`/`dynamicDarkColorScheme`, no Material You option, no settings switch.
Theme follows the system light/dark by default; Settings › Appearance can force Light or Dark (Q60). Text size Small/Default/
Large scales app text 0.9/1.0/1.15, but no text renders below 11 sp (clamp). (T07 removes the T02 shell's dynamic colour.)

| M3 role | Light | Dark |
|---|---|---|
| primary / onPrimary | `#3B2E23` / `#F8F0E1` | `#E8D6B8` / `#2F241A` |
| primaryContainer / on | `#E7D7BC` / `#2B2119` | `#4B3D30` / `#F3E4CA` |
| secondary | `#6E5843` | `#D6C2A6` |
| onSecondary | `#FFFFFF` | `#2F241A` |
| secondaryContainer / on | `#EADCC6` / `#2B2119` | `#4A3C2E` / `#F0E0C8` |
| tertiary / onTertiary | `#2C6A5C` / `#FFFFFF` | `#8BD0BC` / `#00382D` |
| tertiaryContainer / on | `#BFE3D6` / `#0B2A23` | `#1C4F43` / `#A9EDD8` |
| error / onError | `#B3261E` / `#FFFFFF` | `#FFB4A9` / `#690003` |
| errorContainer / on | `#F7D9D2` / `#5A110A` | `#8C1D13` / `#FFDAD4` |
| background = surface | `#F5EEDF` | `#17130F` |
| onBackground = onSurface | `#2B2119` | `#EDE3D1` |
| onSurfaceVariant | `#5C4B3C` | `#CBBBA4` |
| surfaceContainerLowest | `#FFFBF3` | `#110E0B` |
| surfaceContainerLow | `#F0E7D5` | `#1F1A15` |
| surfaceContainer | `#EBE1CD` | `#231E19` |
| surfaceContainerHigh | `#E5DAC4` | `#2D2721` |
| surfaceContainerHighest = surfaceVariant | `#DFD3BB` | `#38312A` |
| outline / outlineVariant | `#8A7763` / `#D3C4AA` | `#96846F` / `#4B4035` |
| inverseSurface / inverseOnSurface | `#3A3029` / `#F5EEDF` | `#EDE3D1` / `#2B2119` |
| inversePrimary | `#E8D6B8` | `#3B2E23` |
| scrim | `#000000` @ 32 % | `#000000` @ 50 % |

Also set `surfaceDim`/`surfaceBright` = `surface` / `surfaceContainerHighest`, `surfaceTint` = `primary`.

**Role rules**
- `primary` = the main action on a screen (Pair, Allow once, Steer, Answer, Send). Buttons are ink on parchment (light), parchment on ink (dark).
- `tertiary` (verdigris) = **live work only**: running spinner, "Running · step N", streaming cursor, reconnecting progress bar. Nothing else, ever: colour on a list must mean "something is happening". Not for links, selection, toggles, icons at rest.
- `error` (red) = Deny, Stop, failed tool call, "Needs your approval", invalid input. Nothing else is red.
- `secondaryContainer` = the user's own message bubbles and tonal buttons (Queue, Scan QR, Check again).
- Surfaces are tonal (`surfaceContainer*`). No hard-coded colours in composables; always `MaterialTheme.colorScheme.*`.

**Contrast (WCAG, computed; all ≥ 4.5:1 for text)**

| Pair | Light | Dark |
|---|---|---|
| onSurface / surface | 13.6 | 14.5 |
| onSurfaceVariant / surface | 7.2 | 9.8 |
| onPrimary / primary | 11.6 | 10.6 |
| onTertiary / tertiary | 6.3 | 7.4 |
| tertiary / surface | 5.5 | 10.4 |
| error / surface | 5.7 | 10.9 |
| onError / error | 6.5 | 7.7 |
| onSecondaryContainer / secondaryContainer | 11.7 | 8.2 |
| onPrimaryContainer / primaryContainer | 11.1 | 8.3 |
| onTertiaryContainer / tertiaryContainer | 11.1 | 7.0 |
| onErrorContainer / errorContainer | 10.4 | 7.1 |
| onSurfaceVariant / surfaceContainerHighest | 5.6 | 6.8 |
| (v3, Q173) onSurface / raised block (`surfaceContainerLowest` · `surfaceContainerHigh`) | 15.2 | 11.6 |
| (v3) onSurfaceVariant / raised block | 8.1 | 7.9 |
| (v3) tertiary (Running) / raised block | 6.1 | 8.3 |
| (v3) error (Needs your approval, Failed) / raised block | 6.3 | 8.7 |
| (v3) primary (See all, links) / raised block | 12.7 | 10.4 |
| (v3) onSurface / raised-2 (field, queued row: `surfaceContainer` · `surfaceContainerHighest`) | 12.1 | 10.1 |
| (v3) onSurfaceVariant / raised-2 | 6.4 | 6.8 |
| (v3) onPrimary / primary (New chat, Allow once, active bar item) | 11.6 | 10.6 |
| (v3) onSurfaceVariant (bar icons) / bar `surfaceContainerHighest` | 5.6 | 6.8 |

Non-text: outline / surface = 3.7 light, 5.1 dark (≥ 3:1, borders and field outlines only; never for text).
(v3, Q173) Non-text: the active bar square vs the bar is 8.9 light / 9.0 dark. Block edges against the page are a tonal step (1.1 light,
1.3 dark) like every M3 surface; blocks are not controls, their content and touch targets identify them, and the bar is opaque, so
nothing depends on seeing an edge. Meter tracks on a block are 1.3 / 1.2; the value is always text. **Avoided:** `tertiary` on
`primaryContainer` is 4.47 in light, so no block uses `primaryContainer` behind live text.
**Trap:** light `tertiary` and `error` on `surfaceContainerHighest` are 4.3 and 4.4 — below 4.5. On banners and code blocks
(Highest) use `onSurface`/`onSurfaceVariant` for text; put tertiary/error only on `surface`, `surfaceContainerLow` or as a
non-text icon/indicator. Failed output lines in a Highest block: use `errorContainer`-tinted line with `onErrorContainer` text
in light mode instead of `error` text.

## 2. Type (Q40)

- **Literata** (variable, opsz + wght): wordmark and titles — `headlineSmall`, `titleLarge`; (v3, Q173, P1) also `displaySmall` (Home title)
  and the `AristotleTextStyles` `pcName` / `blockTitle`, all weight 400. The global M3 slots keep their v2 weights (P1: they also style
  wave-2 screens); no new font weight is loaded.
- **Atkinson Hyperlegible Next**: all other UI text.
- **Atkinson Hyperlegible Mono**: commands, tool output, pairing code, fingerprint, close-code details.
- Slashed zero is accepted. Times/durations: `fontFeatureSettings = "tnum"`.

Loading (Q66): Atkinson Hyperlegible Next and Mono are **bundled** (OFL, `docs/licences/OFL.txt`) as static `res/font`
TTFs 400/500/600, from the upstream `googlefonts/atkinson-hyperlegible-next(-mono)` repos; the Play-services provider does
not serve them. Literata stays a Compose downloadable font, `GoogleFont.Provider("com.google.android.gms.fonts",
"com.google.android.gms", R.array.com_google_android_gms_fonts_certs)`, weights 400/500/600. Each `FontFamily` ends in a
device fallback: `serif` (Literata), `sans-serif` (Atkinson), `monospace` (Mono). Debug builds log font load failures.

| Slot | Font | Size / line (sp) | Weight | Use |
|---|---|---|---|---|
| displaySmall (v3, Q173) | Literata | 36 / 44, −0.25 tracking | 400 | Home title: the current mode's name ("Chats" / "Stocks") |
| `pcName` (v3, P1; `AristotleTextStyles`) | Literata | 28 / 36 | 400 | Home PC block: the PC's name |
| `blockTitle` (v3, P1; `AristotleTextStyles`) | Literata | 22 / 28 | 400 | Block titles: approval dock "Run this command?" |
| headlineSmall | Literata | 24 / 32 | 500 | Pair title, sheet titles, state-page titles |
| titleLarge | Literata | 22 / 28 | 500 (unchanged, P1); wordmark 600 | Wordmark, profile sheet title, sub-page titles; chat top bar uses 18 / 24 (`chatTitle`, 500, unchanged) |
| titleMedium | Atkinson | 16 / 24 | 600 | Clarify question |
| titleSmall | Atkinson | 14 / 20 | 600 | Card and banner titles |
| bodyLarge | Atkinson | 16 / 24 | 400 | List headlines, text fields, composer |
| bodyMedium | Atkinson | 14 / 20 | 400 | Body, supporting copy |
| bodySmall | Atkinson | 12 / 16 | 400 | Field support text, hints |
| labelLarge | Atkinson | 14 / 20 | 600 | Buttons |
| labelMedium | Atkinson | 12 / 16 | 600 | Section headers, "Thought for 4 s", sheet context line |
| labelSmall | Atkinson | 11 / 16 | 500 | spare |
| `meterValue` (v3, Q173; `AristotleTextStyles`) | Atkinson | 22 / 28, `tnum` | 400 | Home PC block: battery / CPU / RAM values (v2: `titleMedium` 600) |
| chat text (derived) | Atkinson | 15 / 23 | 400 | `bodyLarge.copy(15.sp, 23.sp)` messages |
| code inline | Mono | 13 / 18 | 400 | |
| code tool output | Mono | 11.5 / 17 | 400 | |
| fingerprint | Mono | 17 / 24 | 500 | |
| pairing code | Mono | 22 / 28 | 500 | two groups of 4 |

`displayLarge/Medium`, `headlineLarge` unused (v3: `displaySmall` is the Home title; `headlineMedium` stays as v2, P1). Never use `fontSize` below 11 sp. Honour system font scale; layouts must not clip at 1.3×.

## 3. Shape (Q39, replaced by Q75: Soft; v3 values Q173 / Q174)

(v3, Q174) Corners stay **Soft** (Q172a closed, Q75 stands) and the block radius is **28 dp**. Rounded, **no pills**: each radius is below half its control's height. Nothing uses `CircleShape` or `RoundedCornerShape(50)`
except the avatar-free spinner and the radio/checkbox controls M3 draws itself. Full v2 notes: `docs/design/v2/design-notes.md`
(board `docs/design/v2/mockups.html`).

| Token | Radius | Use |
|---|---|---|
| extraSmall | 4 dp | Inner corners of grouped rows, inline code |
| small | 12 dp | Chips (profile, PC), code/output blocks, command block in the approval dock, segmented outer. (v3, Q173) The model chip is gone from the composer; the waiting chip (clarify / secret re-open handle) uses this 12 dp too (P2) |
| medium | 16 dp | Step list container (in chat a `Block` with `shapes.medium`, v3), queued-prompt row (v3), cards (delegate, notice, v2 pages), selected model row, menus. (v3) The subagent notification card is gone: a quiet line |
| large | 20 dp | User bubble, grouped-row outer corners, FABs on pages outside wave 1. (v3, Q173) No live cards; New chat is `LargeButtonShape` |
| extraLarge | 28 dp | `ModalBottomSheet` top corners, dialogs |
| `ButtonShape` | 12 dp | Every `Button`/`FilledTonalButton`/`OutlinedButton`/`TextButton`: pass `shape = ButtonShape` explicitly |
| `FieldShape` | 16 dp | Search fields (home, model sheet) |
| `SquareIconButtonShape` | 14 dp (v3, Q173; v2 12) | 40 dp square buttons: Back, search, avatar, attach, Send, Stop |
| `BlockShape` (new, v3, Q174) | 28 dp | Every Home / Chat block: PC block, Live now, History, status stack, composer, approval dock |
| `LargeButtonShape` (new, v3) | 14 dp | 48 dp buttons: New chat, Deny, Allow once |
| `BarShape` (new, v3) | 24 dp | Floating bar (64 dp) |
| `BarItemShape` (new, v3) | 16 dp | Active bar item (48 dp square) |

Nested rounded blocks within 8 dp of the container edge: inner radius = outer − inset.

**Grouped rows** (`ui/components/GroupedRows.kt`): a list section is a column of `Surface` rows (`surfaceContainerLow`,
`onSurface`) 2 dp apart. Outer corners `large`, inner corners `extraSmall`: first = top outer, last = bottom outer, middle = all
inner, a single row = all outer (`groupedRowShape(index, count)`). Used for Settings and the Connection
sub-page, choice rows in sheets. (v3, Q173: no longer used for Home's live block; Home uses `Block`s, §5.)

**Slider** (`ui/components/AristotleSlider.kt`): stepped, for ordered levels (reasoning effort: 7 or 8 levels). Active track and
handle `primary`, inactive track `surfaceContainerHighest`, stops `onSurfaceVariant` (inactive) / `onPrimary` (active). The level
name is always written as text above the slider (`titleMedium`) and set as `stateDescription`; end labels are optional. Haptic
tick per level, and the callback fires once per gesture end, only if the level changed (one `config.set` per gesture).

## 4. Spacing, elevation, motion

**Spacing** (4 dp grid): 4, 8, 12, 16, 20, 24, 32 (2 dp only between Markdown list items). Gutters 16 dp (lists, chat),
20–24 dp (forms, sheets). Related items 8, groups 16–20. Row heights: session row 72, list/choice row 56, tool card header
48 including its padding, reasoning row 32 visible.

**Block spacing (v3, Q173; `ui/theme/Spacing.kt`, `Sizes`)**: `blockGap` 6 dp between blocks (off the 4 dp grid, like the 2 dp Markdown
gap); `blockGutter` 8 dp from the screen edge to a block; `blockPadding` 20 dp between a block's edge and its text; `barInset` 12 dp;
`barBottom` 8 dp (+ the navigation-bar inset); `Sizes.barHeight` 64, `Sizes.barItem` 48, `Sizes.squareButton` 40, `Sizes.largeButton` 48.
Home's list content under the floating bar gets `contentPadding(bottom = 64 + 8 + 12)` dp so the last row scrolls clear of it. Chat
transcript gutters stay 16 dp; the dock's blocks use `blockGutter` and `blockGap`.

**Block surfaces (v3, Q173; `AristotleSurfaces`, a `CompositionLocal` set in `AristotleTheme` from `isDark`, roles only, no hex)**:
`block` = light `surfaceContainerLowest`, dark `surfaceContainerHigh`; `onBlock` (things that sit on a block: field, queued row, meter
track) = light `surfaceContainer`, dark `surfaceContainerHighest`. Contrast pairs: §1.

**Controls (Q67)**: touch targets are ≥ 48 dp and come from Material's `minimumInteractiveComponentSize`; never stretch the
visible control with `heightIn(48)`. Visible sizes stay Material's: buttons 40, chips 32. (v3, Q173) Square icon buttons 40 visible (48 touch); the one primary button per
screen is 48 visible; floating-bar items are 48.

**Chat rhythm (Q67)**: the gap above a transcript item depends on the item before it: 4 dp between consecutive work items
(tool / reasoning / notice, `Spacing.chatWorkGap`), 12 dp between a message and work (`chatMessageGap`), 20 dp before a user
bubble (`chatTurnGap`).

**Elevation**: tonal only. Lists/chat = `surface`; (v3, Q173) Home and Chat blocks = `AristotleSurfaces.block`, fields and rows on a block =
`onBlock`, floating bar = `surfaceContainerHighest`; cards and sheets elsewhere = `surfaceContainerLow` (v2: Home cards and the composer
field `surfaceContainerHigh` are superseded by blocks); grouped rows = `surfaceContainerLow`;
banners and code = `surfaceContainerHighest`. Shadows only on `ModalBottomSheet` (default); (v3) the extended FAB is gone with Home's FAB, and the floating bar has
`tonalElevation = 0.dp`, `shadowElevation = 0.dp`.

**Motion**
- Expand/collapse (tool card, reasoning): `expandVertically + fadeIn`, 300 ms; in = emphasized-decelerate
  `CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)`, out = standard-accelerate `CubicBezierEasing(0.3f, 0f, 1f, 1f)` at 200 ms;
  chevron rotates 180° over the same time.
- Sheets: M3 default `ModalBottomSheet` motion. Button press: M3 ripple. No custom animation on list taps or typing.
- Only live states self-animate: running spinner (`CircularProgressIndicator`, 14 dp, 2 dp stroke) and the reconnecting
  `LinearProgressIndicator`. They stop the moment the state ends. The streaming cursor does not blink.
- **Reduced motion**: if `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`, all transitions are instant (duration 0, no
  fade), the spinner renders as a static 270° arc, and the progress bar as a static determinate bar at 40 %. State changes are
  conveyed by text, never by motion alone.

## 5. Components

**Shared v3 components** (`ui/components/`, RD3; v3, Q173)
- `Block(modifier, content)` = `Surface(shape = BlockShape, color = AristotleSurfaces.block)`.
- `SquareIconButton(icon, label, onClick, filled = true, enabled = true, tone)` = `FilledIconButton` with `shape = SquareIconButtonShape`
  (Material's default 40 dp; no `.size`) and colours from `SquareTone` (P16; default `Block` when `filled`, `Ghost` when not):
  `Block` = `AristotleSurfaces.block` / `onSurface` (for the page `surface`); `Ghost` = transparent / `onSurfaceVariant`;
  `Primary` = `primary` / `onPrimary` (Send); `Error` = `errorContainer` / `onErrorContainer` (Stop). Disabled: content
  `onSurface` at 38 %, container `onSurface` at 12 % except `Ghost`, which stays transparent.
- `FloatingBar(modes, selectedMode, onSelectMode, actions)` (RD3: `BarMode` / `BarAction`) = `Surface(shape = BarShape, color =
  surfaceContainerHighest, tonalElevation = 0.dp, shadowElevation = 0.dp)`, 64 dp tall; the caller insets it 12 dp and aligns it
  `BottomCenter` in a `Box` over the list. Two weighted rows (modes, then actions), each `SpaceAround`, of 48 dp `BarItem`s: one
  `BarItemShape` box, clipped and filled `primary` when selected and transparent otherwise, carrying `selectable` / `clickable`; its
  icon is `onPrimary` when selected and `onSurfaceVariant` otherwise, and filled when selected. Semantics (P9): the mode items (Chats,
  Stocks) are `Role.Tab` inside a `selectableGroup` with the `home_mode_*` labels; action items are `Role.Button` outside that group.
  Not M3 `NavigationBar`. No shadow, no divider. Actions by mode (P15): Chats = Scheduled (`cron_open`), More (`sessions_more`);
  Stocks = News, Holdings, More, Add to watchlist (shown only while the server is reachable).
- `LargePrimaryButton(text, onClick, icon = null, enabled)` = `Button(Modifier.defaultMinSize(minHeight = 48.dp).fillMaxWidth(), shape =
  LargeButtonShape)` with an optional leading icon (`defaultMinSize`, not `height`: Q67 forbids fixed heights on buttons, `TouchTargetTest`).

**Home (v3, Q173)** (`SessionsScreen.kt`; replaces the v2 Home C layout: title words, PC chip row, status card + limits row, live cards,
`BottomAppBar` + FAB). Page `surface`. Head: `displaySmall` title = the current mode's name ("Chats" or "Stocks"), a filled search
`SquareIconButton`, the profile avatar (40 dp, `SquareIconButtonShape`, its name under it at 11 sp; opens the profile sheet; disabled at 38 %
while offline). Search mode replaces the head. Under the head, in a scrolling list, `Block`s 6 dp apart, inset 8 dp, text at 20 dp:
1. **PC block** (first, with New chat; v3, Q173; Chats mode only, P3): the PC's name as headline (`pcName` + `ic_arrow_drop_down`), a name button that opens the
   Switch PC sheet (it takes over the PC chip's job and its accessibility node, below); "via Tailscale" / "via Wi-Fi" under it
   (`bodySmall`, `onSurfaceVariant`); the three meters (battery, CPU, RAM) with values in `meterValue` over 4 dp bars (track `onBlock`); the
   Claude limits as one labelled text row (`Session 34% · Week 61% · Opus 12% · Sonnet 8%`, `bodySmall`; a value ≥ 90 % turns `error`, as
   the bar did; v2's tap-to-expand "resets in…" lines stay under it, P11); **New chat** = `LargePrimaryButton`, the screen's one 48 dp `primary` button, disabled at 38 % (not hidden) while
   connecting or offline (P7). Offline (P4): the name stays, an 18 dp `ic_cloud_off` (`onSurfaceVariant`) leads the status line
   "Offline since 09:12"; never red. A ghost chevron (top right) opens the detail
   lines (disk, uptime, Hermes, Tailscale, address) inside the block.
2. **Live now**: `labelMedium` header + "See all" (`primary`; opens the Running page, TY1); one row per live chat: status line, title
   (`bodyLarge`, 1 line, ellipsis), time trailing; row min 56 dp (P5). Status line: spinner + "Running" (`tertiary`) · "443 messages" (`onSurfaceVariant`);
   **"Needs your approval" (`error`, hand icon) replaces Running when the chat waits** (v3, Q175; same priority as v2's session row: approval >
   running). No cards, no horizontal scroll. "Running · step N" is never drawn on Home (the list has no step).
   **(v3, Q176) Only chats that run or wait for an approval are listed here; a live but idle chat files under History by its last activity (pinned rules unchanged), and with none running or waiting the block is not drawn.**
3. **History**: Pinned / Today / Yesterday / Earlier as `labelMedium` labels inside one block; rows = a 52 dp time column + the title, min 56 dp (P5).
**Floating bar (on)**: `FloatingBar` with Chats / Stocks as the modes (active = filled `primary` square) and the actions of the active mode
(P15). Chats: Scheduled opens Cron, More opens the existing menu. Stocks: News, Holdings, More (Alerts, AI track record, Broker fees,
Settings) and Add to watchlist (only while the server is reachable); Stocks has no bottom bar of its own. The bar replaces the Q92 title
words and Q75's bottom app bar (v3, Q173/Q174).
- **Data (v3, Q175)**: "Needs your approval" comes from `session.active_list` (status `waiting`, as the Running page reads it), fetched
  together with the session list. `session.list` carries no approval state. If that read fails (P10): Running only, the list stays,
  retried on the next list refresh, no error UI.
- **Stocks mode (P3)**: the same bar with Stocks active; head = `displaySmall` "Stocks" + the v2 PC chip line (the PC switch in Stocks
  mode until wave 2); Stocks content stays v2, with bottom padding that clears the bar.
- **PC name button** (replaces the PC chip on Home, v3): the PC chip's rules below (name rules, status text, offline icon swap, never red,
  one accessibility node `Role.Button` "Switch PC. Current: …", `onClickLabel`, `clearAndSetSemantics`) apply to this button unchanged.
  The chip itself no longer appears on Home; it stays in the head of the error pages until wave 2.
- Roles: blocks `AristotleSurfaces.block`; meter track `onBlock`; bar `surfaceContainerHighest`; New chat and the active bar item
  `primary` / `onPrimary`; live `tertiary`; waiting `error`; avatar `secondaryContainer`. No dividers.
- Large text (1.15) / font scale 1.3: the limits row wraps by group, never clips.

**Session row** (`ListItem`, 72 dp, 2 lines; v3, Q173: Home's Live now and History use the block rows above; this row stays on pages outside wave 1): headline = title (1 line, ellipsis). Supporting text priority:
"Needs your approval" (`error`, hand icon) > "Running · step N" (`tertiary`, spinner) > "N messages" (`onSurfaceVariant`).
Trailing: last-activity time, "now" while running. Pinned: pin as leading icon. Offline: no spinners; running rows read
"Was running at HH:MM".

**Profile chip** (v3, Q173: on Home the avatar in the head replaces it): `FilterChip` (small shape) in the top bar with the active profile name only — no status dot. Tap opens
`ModalBottomSheet` with a radio list of `served_profiles`; selecting re-lists sessions.

**PC chip** (multi-PC, Q161; `PcChip`). **(v3, Q173) On Home the chip is superseded: the PC block's name button (Home above) takes its job, placement and
accessibility node. The chip stays only in the head of the Home error pages until wave 2.** v2 placement, now error pages only: under the
head, hidden while searching. ~~The Chats / Stocks title words stay the title (Q92)~~ (v3: the bar's tabs and the `displaySmall` mode name
replace them). ~~Head height 100 dp~~ (v3: superseded for Home; error-page head height is unchanged until wave 2; v2 value: 12 top + 36 + 48 + 4 = 100 dp, P17).
- Layout: `FlowRow(verticalAlignment = Center, horizontalArrangement = spacedBy(8.dp))` with the chip, then the status `Text`
  (`bodySmall`, `onSurfaceVariant`, 1 line, ellipsis).
- Chip: `Surface(onClick, shape = shapes.small (12 dp), color = Transparent, border = BorderStroke(1.dp, outline), contentColor = onSurface)`;
  `Row(Modifier.height(32.dp).padding(start = 10.dp, end = 6.dp), spacedBy(6.dp))` = leading icon 18 dp (`ic_computer`; `ic_cloud_off` while
  offline), name `labelLarge` (1 line, `TextOverflow.Ellipsis`, `Modifier.weight(1f, fill = false)`), `ic_arrow_drop_down` 18 dp. No fill, so it never
  competes with the profile mark. Slots: border `outline`, label `onSurface`, icons `onSurfaceVariant`. No red: offline is not an error.
- Touch area: 48 dp from `minimumInteractiveComponentSize`, not from layout height (§4, Q67).
- Status text by state: online `via Tailscale` / `via Wi-Fi` (the address is not shown on Home; it stays in the status card tiles, the sheet and
  Settings); offline `Offline since 09:12` (`sessions_offline_since`, live region polite); connecting `Connecting…` (`pair_connecting`);
  link not online: the bare address.
- Offline: the chip keeps the name and swaps the icon. The list stays. "Retry now" is a trailing `TextButton` (min 48 dp, `primary`) in
  `OfflineNotice` (`onRetry`), not on the chip row. In Stocks mode the chip alone says "Offline since"; the Stocks market line keeps only Retry now and
  "Prices as of" (said and announced once; P23).
- Connecting (after a tap in the sheet): the new PC's name is already in the chip. The list area shows `sessions_connecting`
  ("Connecting to %1$s…") with the 14 dp spinner and a 4 dp indeterminate `tertiary` line. The old PC's rows are not shown. The profile mark is
  dimmed to 38 % and New chat is disabled at 38 % until online (v3, P7: the FAB became the PC block's New chat button).
- Error pages (style B, e.g. 4503): the page layout is unchanged (link strip, title, paragraph, retry line, details, one action). The chip in the
  head is the way to switch; the page gets no extra action.
- Large text (effective scale 1.15): the `FlowRow` wraps the status text under the chip when the row is full. The name ellipsizes only when the
  chip alone exceeds the head's width (the profile mark stays fixed).
- Always shown, with one PC too: the caret and the sheet stay (the sheet holds "Add a PC").
- Home mode (Chats / Stocks) is remembered per PC, default Chats (Q162). Behaviour only, no visual change.
- Accessibility: one node, `Role.Button`, name `pc_switch_description` "Switch PC. Current: little-boy, connected" (state word:
  connected / offline / connecting), `onClickLabel` "Switch PC"; `clearAndSetSemantics`, so the visible name is not read twice. The computer and
  caret icons have `contentDescription = null`. Long names are read in full.
- Name rules: display name = the user's rename, else the server name (`pc.name`, the PC's host name), else the host of the PC's address, with `:port`
  only when the port is not 8760 (`https://192.168.1.5:8760` → `192.168.1.5`, `https://box:9000` → `box:9000`; never the base URL). Strip Cc/Cf characters (bidi U+202A–202E, U+2066–2069) before
  storing or showing. Cap at 32 characters, then "…". Two PCs with the same display name show a suffix `· 4F2A` (first 4 hex of the pin
  fingerprint; 8 if those still collide); TalkBack reads "little-boy, fingerprint 4F2A".

**Switch sheet** (Q149; opened by the PC chip). `ModalBottomSheet`: top shape `extraLarge`, `surfaceContainerLow`, default drag handle.
- Title `headlineSmall` "Switch PC" (heading).
- `selectableGroup`, one row per PC: radio (48 dp), name `titleMedium` (1 line, ellipsis), line `bodyMedium` `onSurfaceVariant` (wraps, at most
  3 lines, ellipsis; spec P23: one line cut the state word at Large text on 393 dp); row
  min 64 dp, `medium` shape; the active row `surfaceContainerHighest`. Rows are `Role.RadioButton`.
- Active row line: `192.168.1.42 · via Wi-Fi · connected` (`pc_row_active`; offline: `Offline since 09:12`). Other rows:
  `address · last used yesterday` (`pc_row_used`). Inactive PCs have no live status: never "last seen" or "offline".
- A tap on another PC switches at once and closes the sheet (no confirm). A tap on the active row just closes.
- `outlineVariant` divider, then **Add a PC** (`pc_switch_add`, 56 dp, add icon `onSurfaceVariant`, `titleMedium`), which opens the pair screen. At 8 PCs the
  row is disabled with the line "Up to 8 PCs" (`pc_max`). The sheet scrolls when the rows do not fit.
- TalkBack: focus opens on the active row ("little-boy, 100.74.61.96, via Tailscale, connected, selected, radio button, 1 of 3"); closing returns focus to
  the chip; after a tap, "Connecting to …" is a polite live region, read once.

**Settings › Connection & PCs**: `LargeTopAppBar` like the other Settings pages, title "Connection & PCs". A "PCs" `SubHeader`
(`settings_pcs_header`), then a `RowGroup` (§3): per PC, name `titleMedium` and line `bodyMedium` `onSurfaceVariant`.
- The active PC has an "Active" tag (`pc_tag_active`: `labelMedium`, `secondaryContainer` / `onSecondaryContainer`, `extraSmall` shape) and its row is expanded.
  A tap on another row expands it (chevron `expand_more` ↔ `arrow_drop_up`, `stateDescription` Expanded / Collapsed, `onClickLabel` "Show actions for <name>").
- Expanded row: `TextButton`s **Rename**, **Pair again**, **Unpair** (Unpair in `error` on `surfaceContainerLow`, 5.3:1 light, so the §1 trap does not apply).
  Each button's `contentDescription` names its PC ("Rename cachyos-asus-1"). No "Switch" action here: Settings is for add, rename, pair again and unpair.
- Then a `FilledTonalButton` "Add a PC", then a `bodySmall` line `pc_settings_scope` ("Fingerprint, saved addresses and history below belong to
  little-boy."), then the existing sections (Saved addresses, Find PC, History, Keep connected) unchanged, acting on the active PC.

**Unpair one PC** (Q152, Q164): `AlertDialog` as the current `UnpairDialog`, title `pc_unpair_title` "Unpair %1$s?" (the PC named in the title and text). Text
`pc_unpair_text`: this phone forgets only that PC (token, certificate fingerprint, addresses, unsent drafts, settings); "other PCs stay paired" only
when another PC stays (`pc_unpair_text_last` for the last PC; P23). Then `pc_unpair_knows`: the PC still knows this phone until revoked there, followed by
the revoke command in a `SelectionContainer` block (mono 13/18, `surfaceContainerHighest`, `aristotle-server devices revoke <id>`); with no device id
known, `pc_unpair_knows_no_command` and no block. The text scrolls (short screens). Then one line naming the next PC (`pc_unpair_next`, "Aristotle then switches to %1$s.", next = `lastUsed`
order, computed before the dialog shows; a progress line holds its place and Confirm stays disabled until it is known); unpairing a PC that is not the
active one: `pc_unpair_stays`; with the last PC, `pc_unpair_last` "Aristotle then opens the pair screen." plus `pc_unpair_log_cleared` (P14). Confirm = `OutlinedButton` in
`error` (4.7:1 light on `surfaceContainerHigh`); Cancel is a text button. Buttons are not auto-focused.

**Replace dialog** (Q160, Q163): `AlertDialog`, title `pc_replace_title` "Replace %1$s?", text `pc_replace_text`, then a two-row mono block
`On this phone 4F2A 91C0` / `This PC 77D1 03BE` (first 8 hex of each pin). Three actions: **Replace** (`Button`, filled; keeps the PC's settings, so it is not
destructive), **Add as a separate PC** (`FilledTonalButton`; the two PCs then show the fingerprint suffix), **Cancel** (text). Shown after the pair request
succeeds, because the name arrives in the pair reply.

*Several-namesakes variant* (P22: two or more stored PCs carry the offered server name, compared without regard to case like the PC list): there is no one
row to replace, so the title is `pc_replace_title_several` "Several PCs are called %1$s" (not "Replace %1$s?"), the text `pc_replace_several` (replace one from
Settings › Connection & PCs), and the mono block holds only the `This PC 77D1 03BE` row (an `On this phone` pin would single out one of several rows). Actions:
**Add as a separate PC** and **Cancel**; no Replace button. A re-pair of PC A (Settings, Home, Keystore page) that PC B answers is refused before this dialog
(P21): the pair form returns to the entry step with `pair_message_wrong_pc` "This is B, not A", nothing is stored, and the spent code is cleared.

**Rename PC**: `AlertDialog` with an `OutlinedTextField` (label "Name", `maxLength` 32, counter "6/32", TalkBack "6 of 32"). Supporting text
`pc_rename_hint`: "The PC calls itself cachyos-asus-1. Empty uses that name." (the server name stays visible as the hint). Save is disabled while
the text is unchanged. Stored as the user's rename; the server never overwrites it. Long names: cut at 32, then ellipsis by width.

**Ongoing notification** (Q164): names the PC. "Connected to little-boy via Tailscale" (ID "Tersambung ke little-boy lewat Tailscale");
"Reconnecting to little-boy…" (ID "Menyambung ulang ke little-boy…"); "Hermes isn't running on little-boy" (ID "Hermes tidak
berjalan di little-boy") (spec P11).

**Pairing code + fingerprint**: code field mono, two groups of 4, case-insensitive; `401` sets field error "Invalid or
expired pairing code" + help line (fingerprint stays confirmed); `403` shows an address-field error. Fingerprint compare
(wave 2, W2f2: its own block under the form block): 16 groups in a 4 × 4 grid, mono 17/24, `onSurface`; actions stacked full
width, "They match, pair" (filled) above "They don't match" (text). The card shows on every address, Tailscale included (Q49:
HTTPS everywhere). Scan QR = tonal primary path, in its own block (the fingerprint comes from the QR, so the compare step is
skipped and the fingerprint is shown small for reference, on `onBlock` inside the form block); manual entry in the form block
under the centred caption "or type it in" (no divider).

**Chat (v3, Q173)** (`ChatScreen.kt`, `ChatItems.kt`, `Composer.kt`, `StatusStack.kt`; replaces the v2 chat layout). Page `surface`.
- **Top bar**: back as a filled `SquareIconButton`; line 1 = the title (`chatTitle`, Literata 500 18 / 24, unchanged); line 2 = profile mark +
  "pm · claude-opus-5-5 · Medium ▾" (`bodySmall`), a text-button row that opens today's model sheet. TalkBack reads it as "Profile pm,
  model claude-opus-5-5, Medium reasoning. Change model" (`chat_model_line_description`, P14); with no profile or no effort it falls back to
  the shorter `composer_model_chip` text. **The model chip
  leaves the composer** (v3). **The status in the old top-bar subtitle moves to the status stack's first line** (v3): the subtitle carries
  the model only.
- **Transcript**: rhythm unchanged (§4); assistant text without a container; your message is the `secondaryContainer` bubble (`large`); the
  opened step list is a `Block` with `shapes.medium`; code `surfaceContainerHighest` + Copy. The subagent notification is a quiet line
  (icon + one `bodySmall` `onSurfaceVariant` line), ~~the `surfaceContainerLow` notification card~~ (v3).
- **Dock** (everything that waits for the thumb): blocks 6 dp apart, inset 8 dp, bottom of the screen, in this order top to bottom: the
  approval block (only while an approval waits), the status stack (only while there is live work or the link is not online), the composer.
  - **Approval dock** — see below (replaces the v2 approval sheet for approvals).
  - **Status stack** (v3): one `Block`; first line = the live state ("Running · step 8" in `tertiary` + 14 dp spinner + "See all" in `primary`);
    while the link is not plain online (Offline / Reconnecting…) it names the link first, as v2's subtitle did (P13),
    then "2 Subagents" and "1 Background" with today's rows (subagent goal + current step, background command + uptime + Stop). v2's own
    `medium` surface is gone.
  - **Composer** — rules below.
- `ComposerWaitingChip` stays only for clarify / secret prompts (the sheet's re-open handle); there is none for approvals.
- A long command scrolls inside its block: at most 5 lines, then horizontal + vertical scroll, as the sheet did.

**Chat transcript**: user messages in `secondaryContainer` bubbles (`large`), right-aligned, max 82 % width; assistant text
no bubble, full width. Inline code `surfaceContainerHigh` + mono. Streaming: `tertiary` block cursor at the text end.
Auto-scroll to bottom unless the user scrolled up. Reasoning row: `labelMedium` text button "Thought for N s" + chevron
(collapsed by default; "Thinking…" while streaming); expanded text italic `onSurfaceVariant`, no side rule.

**Tables** (Q-TB1 A, TB1/TB1b): every Markdown table in assistant text is a grid; no table becomes a mono block (only a parse
tree without header cells falls back to its source in the code block style).
- Grid: `surfaceContainerLow` on `small` (12 dp), chat text 15/23 `onSurface`, cells 12 dp across and 8 dp down. A row is as
  tall as its tallest cell; long cells wrap, never cut or ellipsize. Short rows get empty cells; cells past the header's
  count are dropped.
- Header: a `surfaceContainerHighest` band, text W600 `onSurface`. Header cells with text are TalkBack headings; each cell is
  one TalkBack node with its row and column, read row by row.
- Row lines: a 1 dp `outlineVariant` hairline above each body row after the first. They are the one exception to "no dividers
  on Chat" (§7): a grid's rows are not groups that space can separate; without lines a wrapped cell reads as a new row.
  Nothing else in Chat draws dividers, and there are no column lines.
- Columns: each column is as wide as its widest cell on one line, within 64–240 dp. A table that fits fills the width,
  giving the room first to columns that wrap. A table that does not fit scrolls sideways: the first column stays fixed at
  the start edge (right in RTL), capped at 40 % of the width, with a 1 dp `outlineVariant` edge while the table scrolls;
  every other column is capped at the width left beside it, so each one can be read whole at some scroll. A table that fits
  has no sideways scroll. A tap on the fixed column stays there: it never opens a link scrolled under it.
- A single column never scrolls; it wraps at the width.

**Tool card** (`Surface`, `medium`, `surfaceContainerLow`): header ≥ 48 dp = tool icon, tool name (mono 600), one-line args
summary (mono, ellipsis), trailing duration (tnum) or "Failed" (`error`, on `surfaceContainerLow` only), chevron. Tap
toggles. Body: output in `surfaceContainerHighest`, mono 11.5/17, no wrap, horizontal scroll, first ~12 lines + "Show all N
lines" text button. Collapsed by default except the last failed card.

**Composer** (v3, Q173: one `Block` at the bottom of the dock; supersedes `surfaceContainer` with `extraLarge` top corners and the model chip)
- The block holds the field (`onBlock`, `bodyLarge`), an attach ghost `SquareIconButton`, and the action area. The model is not here (top bar).
- Idle: field + attach + Send (`SquareIconButton`, `SquareTone.Primary`, 40 dp).
- Busy: field; row below with **Stop** left (`SquareTone.Error` square, stop icon; v2: outlined, `error` content), **Queue** (tonal) and **Steer**
  (filled) right; one hint line explaining Steer vs Queue. Queued prompts from `session.info.pending` ("Queued · 1 — text", ✕ cancels)
  are a `shapes.medium` `onBlock` row inside the block. Never touches `busy_input_mode`.
- Disconnected: field disabled, "You can send once reconnected", Send disabled.

**Approval dock** (v3, Q173 / Q174; replaces the v2 approval *sheet*; Q41's order and non-dismissibility stay). A `Block` docked above the
status stack / composer, not dismissible (no swipe, no close button), gone when the prompt settles. **Covered = disarmed** (RD5b,
P12 amended): while any window covers the chat (model sheet, model-confirm dialog, message long-press sheet, select-text screen,
Stop-process dialog, a clarify / sudo / secret / on-PC sheet, the attach menu) the approval is hidden (disarmed, its buttons refuse
taps, an open "Always allow" confirm step is cleared); when the last one closes it is raised again and the 600 ms arm restarts from
zero (`ChatDock.covered` + `ChatDock.step`, only the existing `hide()` / `openSheet()`). **Moved = re-armed** (RD5c, P17): when the
approval changes host (chat ↔ subagent page) or moves on screen while it waits (a status-stack section folds or unfolds, the stack or
one of its lines comes or goes, the keyboard opens or closes), it re-arms from zero the same way (`ChatDock.rearm` in `ChatDock.step`).
**Still = tappable** (RD5d, P19; RD7b, P20): on top of both, the answer buttons (Deny, Allow once, For this session, Always allow and
its Confirm / Cancel) show off and drop taps until their rows' bounds in the window have not changed for 600 ms, whatever moved them:
the block, or a shift inside it such as the header re-wrapping (`ApprovalStill`). Cost: after a keyboard or fold animation the buttons
wait ~600 ms after it settles; transcript scroll does not move the dock, but scrolling inside a height-capped approval re-arms it too.
The composer counts as covered only while a modal *sheet* shows, not while the dock shows: Stop, Queue and `/` commands work during an
approval wait; Send and Steer stay off.
When the dock is too tall (large text, keyboard up) the status stack keeps its first row (cap 40 % or headers only) and the approval
scrolls. Content top to bottom:
1. "Needs your approval" (`error`, hand icon) with "Waits 4:32 more" (`tnum`, from `timeout_s`) at the end of the line;
2. `blockTitle` "Run this command?" (heading; Literata 400, P1);
3. the command in a mono block (`surfaceContainerHighest`, `shapes.small`; at most 5 lines, then scrolls);
4. "Reason Hermes gave" + the description;
5. **Deny** (`OutlinedButton`, `error` content, `outline` border) and **Allow once** (`primary`) side by side, 48 dp (`LargeButtonShape`), equal
   width, in the thumb zone;
6. below, smaller text buttons **For this session** and **Always allow** (Always keeps its second confirming step in place) plus one line
   explaining Always. Show only choices present in `choices`.
Withdrawn (`approval.settled` not by us): title "Answered elsewhere", command dimmed, only Close, auto-closes ~3 s; `already_resolved` →
snackbar "Answered on another device first". Allow once is the screen's one `primary` button while the dock shows (the composer's Send is
disabled behind it as today; Steer is off while a prompt waits).

**Sheet prompts** (clarify, sudo, secret, on-PC; unchanged by v3, Q174): `ModalBottomSheet`, not swipe-dismissible while pending (Q41 frame): context line
(session · profile, `labelMedium`); `headlineSmall` title; body; tabular countdown from `timeout_s`. Their withdrawn behaviour is the one above.

**Clarify sheet**: the sheet frame above; question `titleMedium`; radio list of `choices` (56 dp rows) + "Other answer" (text field);
filled Answer. Multi-select uses checkboxes. Same withdrawn behaviour.

**Banners** (`Surface`, `medium`, `surfaceContainerHighest`, under the top bar; not snackbars; text `onSurface`):
- Offline: cloud-off icon, "PC offline since HH:MM", cause line, "Retry now". No spinners anywhere while offline.
- Reconnecting: `LinearProgressIndicator` (`tertiary`), "Reconnecting… try N, next in S s", cause line. Transcript stays readable.
- Compatibility (Q63): error-coloured `ic_error` icon (non-text, so the 4.4 trap does not apply), one `onSurface` line, no action; shown while the active PC's server and this app's protocols do not meet.
- PC removed this phone (Q157, Q164): same `Surface` (`medium`, `surfaceContainerHighest`) under the head, above the status card; error-coloured `ic_error` 20 dp
  (non-text), title `titleSmall` `onSurface` `pc_banner_title` "%1$s removed this phone", body `bodyMedium` `onSurfaceVariant` `pc_banner_body` "You're now on %1$s.",
  `TextButton` "Pair again" (opens Add a PC, P19: the removed PC's data is already gone, so nothing is carried over; `onClickLabel` "Pair again with <name>") and a 48 dp close `IconButton` "Dismiss". Live region polite,
  read once. Stays until dismissed or Pair again is tapped. Names the PC that removed the phone, not the active one. One at a time: a second removal replaces the first.
  Variant for a pairing that could not be read (P18, `RemovalReason.Unreadable`: the Keystore entry can never be opened again): the same banner with the title
  `pc_banner_title_unreadable` "%1$s's pairing couldn't be read" instead of "removed this phone"; body, Pair again and Dismiss unchanged. The PC is forgotten in both cases.
- What's new card (Q64, `Surface`, `medium`, `surfaceContainerLow`, sessions list top, after an update): title `titleSmall`, text buttons Dismiss / What's new; opening the page from the card or from About dismisses it.

**Error pages** (session-list pages replace the list, top bar stays; chat pages replace the transcript, chat top bar stays): a **link strip**
first (`LinkPath`: three `medium` tiles on `surfaceContainerLow` joined by 2 dp `outline` connectors, dashed where the link stops; the failing
tile `errorContainer`, the busy tile `surfaceContainerHighest`, a tile never reached an outlined transparent one; each failing or busy tile has a
16 dp icon and a status word; one accessibility node; above an effective text scale of 1.15 (phone font scale × the app's text size) three stacked rows; the status word sits at the bottom of the tile), then the `headlineSmall` title (heading, the
only live region), one `bodyLarge` paragraph = cause + the one fix, the retry line (`ic_schedule` icon, text) with a 4 dp `tertiary` determinate bar without an end dot (pages that retry by
themselves only; once per second, no looping; reduced motion drops the bar), the mono details caption, and the one action as a full-width `Button`
pinned to the bottom (4505: `FilledTonalButton`). One layout (`ErrorPage`) serves every page. On every list page the Home head with the PC chip stays, so the user can switch PC from an error page. List pages (strip Phone / Server / Hermes; the
address in the body): 4503 `hermes_not_running` "Hermes isn't running", Retry now, a static "tries again every 10 s" line (the link exposes no
next-attempt time); 4505 `hermes_protocol_unsupported` "Hermes was updated", Check again; changed certificate, Pair again; list failed, Retry.
Chat pages (strip Phone / Hermes / Chat; the body says "your PC", never its name): busy elsewhere, Retry now with "Trying again in N s" every
15 s while visible; chat not found, Back to chats; profile not served, Retry; unknown failure, Retry. The thing is called "chat" on every error page.

**Battery guide**: numbered steps; detectable step shows "Done"; unreadable HyperOS steps get "Open settings" + "I've done
this" checkbox.

**Behaviours kept in v3** (every restyle keeps these; reviewer brief, highest stakes)
- Approval: Q41 order, no swipe-dismiss while pending, withdrawn → "Answered elsewhere", `already_resolved` snackbar, Always's second step.
- Stop never confirms (Q69); Steer off while a prompt waits; Queue / Steer only with text. Background Stop opens the confirm dialog with its arm delay (Q77).
- PC switch: one TalkBack node "Switch PC. Current: little-boy, connected", sheet focus rules, offline icon swap, never red.
- Avatar disabled at 38 % while offline. Pull-to-refresh, paging at the list end, long-press actions on rows, search mode replacing the head,
  error pages keeping the head. Offline: no spinners; running rows read "Was running at HH:MM".
- Reduced motion: spinners static. Text size 1.15 / font scale 1.3: the limit values wrap by group, never clip.

**Strings**: UI copy in `strings.xml` + `values-in/strings.xml` (Q28). Agent/user content is never translated.

## 6. Icon (Q42)

Direction: **concept B, hand on chin, line art** (`docs/design/icon-concepts.html`), ink `#2B2119` on parchment `#F3EAD8`.
TD1 rated B weak at 48 dp (fist reads as a blob, thin line fades on dark launchers). **T20 must simplify it** (heavier
stroke, fewer interior lines, larger fist, silhouette first) until it reads at 48 dp on the Poco home screen; supply
adaptive foreground (safe zone 66 dp of 108) + monochrome layer. The user approves on device.

Icons: Material Symbols Outlined, weight 400, 24 dp, everywhere in the UI (launcher/notification icons excepted). (TU2) The PC chip adds one icon, `res/drawable/ic_computer.xml` (`desktop_windows`, weight 400, 24 dp, Apache 2.0, tinted by the composable); fallback: the existing `ic_devices`.

App lock screen (TS2) is the second exception to the no-centred-stack rule: icon, app name, one Unlock button, centred.

## 7. Do not

- No gradients, glassmorphism/blur, glow, or decorative shadows.
- No blue/purple "tech" hue; no accent other than verdigris, and verdigris only for live work.
- No icon above state-page headlines; no centered hero stacks; no feature-tile grids or dashboard stat numbers.
  Exception (Q46): the quote loading screen is a centred stack with the static app icon above the quote, the quote set in
  Literata (a reading text, not UI), and a calm line-by-line fade-in with a `tertiary` progress line.
  Exception (AE3): the link strip above an error page's headline is product information (which link failed), not decoration; no other icon above a headline.
- No accent rails/left borders on text blocks.
- No M3 pill buttons (Soft radii, §3); no `CircleShape` containers.
- No decorative dots, badges, or status colours that mark nothing.
- No default Roboto/Material type; no text below 11 sp; no hard-coded hex in composables.
- No dynamic colour. No animation that is not a live state or an expand/collapse.
- No red except Deny/Stop/errors; no colour as the only signal.
- (v3, Q173) No dividers (`HorizontalDivider`) on Home or Chat: groups separate by space and block edges. Exception: the row
  lines inside a chat table (§5 Tables).
- (v3) One 48 dp `primary` button per screen (New chat on Home; Allow once while the approval dock shows).
- (v3) The floating bar has no shadow and no tonal elevation. No multi-colour pastel blocks: blocks use `AristotleSurfaces` only.
- (v3) Motion untouched (Q170: wave 3).


Q67 exception (v2, TR3): the "N steps" line (36 dp) and opened step rows (44 dp) keep their visual heights; their 48 dp touch area comes from Compose's automatic minimum-touch-target expansion, not layout height, so the 4/12 dp chat rhythm holds.

Q91 exception (v2, TS2): stock values only (price change, P/L, sparklines) use the separate stock palette `StockColors` (gain / loss / flat, stocks-notes §2 contrast table, ≥ 5.4:1 both themes), never M3 slots; every change also shows an arrow and a +/− sign, and red still means error everywhere else.
