Picked: option A + defaults (spec Q161-Q164); binding text is in docs/design.md §5

# Multi-PC on the phone: options notes (MP6-D)

Board: `docs/design/multi-pc/options.html` (source `options-src/`, rebuild with `python3 docs/design/multi-pc/options-src/build.py`).
Screenshots: `docs/design/multi-pc/shots/opt-{a,b,c}-{light,dark}.png` (English), `…-id.png` (Indonesian), `shared-{light,dark}[-id].png`, `board-top.png`.
Spec: `docs/multi-pc/spec.md` Q149–Q160; red-team M8, m3, m11 (`docs/multi-pc/runs/MP-RT/red-team-report.md`). Nothing in the app changed.

Surface: **Operate**. The user is on a PC that is down or the wrong one and wants another in one tap.

## The problem (M8) and what each option must survive

Today (`SessionsScreen.kt`): `HomeHead(showPcLine = !stocksShown && !(online && pcStatus != null))`; the line is replaced by "Offline since … Retry now"
while offline; the head has no PC control on the error pages. `HomeBottomBar` is shown on every page except search ("Settings stays reachable on
every page"); Stocks has its own `StocksBottomBar`.

Each option is drawn in nine states, light + dark, EN + ID: 1 Chats online · 2 Stocks · 3a offline (list stays) · 3b error page style B (4503) ·
4a switch sheet · 4b one tap later ("Connecting to cachyos-asus-1…") · 7 banner after an automatic switch · 10a/10b Large text (1.15) with a 12-character
profile name as the worst case. The sheet, Settings, confirm dialogs and rename do not depend on the option; they are drawn once as **Shared screens**
(5 Settings, 6 Unpair confirm, 8 Replace, 9a Rename, 9b duplicate and long names).

## Recommendation: A, PC chip row

- It keeps Q92 (the Chats / Stocks title words stay the title) and the Home C head; it replaces exactly the one element M8 names.
- One composable swap in one file for the control, against two files for C and a restyled head plus an overturned decision for B.
- Weakness to accept: the head is about 16 dp taller in every state. If that is too much in Stocks, C is the fallback (zero head change, but the Scheduled
  icon leaves the bar and two bars carry the button).
- B is the most elegant identity but needs the user's yes on demoting the Chats / Stocks words and on dropping the "Aristotle" wordmark from Home.

## Shared rules (all options)

- Palette A, the three type families and the Soft shapes only. **No new colour, no new token.** One new icon: `res/drawable/ic_computer.xml`
  (Material Symbols Outlined `desktop_windows`, weight 400, 24 dp, Apache 2.0, tinted by the composable). Fallback: the existing `ic_devices`.
- The control: accessible name "Switch PC. Current: little-boy, connected" (`stringResource(R.string.pc_switch_description, name, state)`), role Button,
  `onClickLabel = "Switch PC"`. Visible 32 dp (A), 40 dp (C) or a 28 dp text line (B); the 48 dp touch area comes from `minimumInteractiveComponentSize`
  (design.md §4, Q67), never from layout height. The board's "48 dp touch areas" tweak shows it.
- Offline: the icon becomes `ic_cloud_off` (the one the PC line uses today), the name stays. No red; offline is not an error (design.md §1).
- Connecting (4b): the new PC's name is already in the control; the list area shows `sessions_connecting` ("Connecting to %1$s…", exists today) with the
  14 dp spinner and a 4 dp indeterminate `tertiary` line (live work, design.md §1). The old PC's rows are **not** shown (they belong to another PC);
  the profile mark is dimmed to 38 % and the New chat FAB is hidden until online, as today.
- "Retry now" while offline: in A and B the inline button on the PC line goes away (the line is now the chip); it moves into `OfflineNotice` as a trailing
  `TextButton` (min 48 dp). In C the PC line stays as today and keeps its button.
- The error page keeps the design.md §5 style-B layout unchanged (link strip, title, paragraph, retry line, details, one action). Switching is **not**
  an extra action on the page; the persistent control is the way (M8: "error pages have no way to switch" is solved by the head or bar being there).
- Name rules (m3), all options: display name = the user's rename if set, else the server name (`pcname.server.<id>`), else the address. Strip Cc/Cf
  (bidi overrides U+202A–202E, U+2066–2069) before storing or showing. Cap at 32 characters, then "…". Two stored PCs with the same display name show a
  suffix `· 4F2A` (first 4 hex of the pin fingerprint; extend to 8 if those still collide). Labels read the full name and the suffix.
  Ellipsis by width is `TextOverflow.Ellipsis`, `maxLines = 1`, name first, status text last.
- Data check (each field on the board has a source): name (`pcname.*`, MP1/MP6), address (`PcCredentials.lastGood` / `addresses`), network and
  "connected" (`LinkState`, **active PC only**), "last used" (`lastUsed` per entry, Q159, MP2). Inactive PCs have no live status: the sheet says
  "last used yesterday", never "last seen" or "offline". The unpair text names the next PC (`lastUsed` order), which MP4 must compute before showing the dialog.

## The sheet (state 4a, shared; Q149)

`ModalBottomSheet` (shape `extraLarge` top, `surfaceContainerLow`, default drag handle). Title `headlineSmall` "Switch PC" (heading). `selectableGroup` with one row per
PC: radio (48 dp), name `titleMedium` (1 line, ellipsis), line `bodyMedium` `onSurfaceVariant` (1 line, ellipsis); row min 64 dp, `medium` shape; the active
row `surfaceContainerHighest`. A tap on another PC switches at once and closes the sheet (no confirm); a tap on the active row just closes. Divider
(`outlineVariant`), then "Add a PC" (56 dp, add icon `onSurfaceVariant`, `titleMedium`) which opens the pair screen. Max 8 PCs (m12): at the cap the row is
disabled with the line "Up to 8 PCs". The sheet scrolls when 8 rows do not fit.

Rows: active = `192.168.1.42 · via Wi-Fi · connected` (offline: `Offline since 09:12`); others = `address · last used yesterday`.

## Option A. PC chip row (recommended)

**Compose.** In `HomeHead`, under `HomeModeSwitch`: `Row/FlowRow(verticalAlignment = Center, horizontalArrangement = spacedBy(8.dp))` with
`PcChip` + `Text(status, bodySmall, onSurfaceVariant, maxLines = 1, ellipsis)`.
`PcChip`: `Surface(onClick, shape = MaterialTheme.shapes.small, color = Color.Transparent, border = BorderStroke(1.dp, outline), contentColor = onSurface)`,
`Row(Modifier.height(32.dp).padding(start = 10.dp, end = 6.dp), spacedBy(6.dp))`: icon 18 dp (`ic_computer` / `ic_cloud_off`), `Text(name, labelLarge, maxLines = 1,
Ellipsis, Modifier.weight(1f, fill = false))`, `ic_arrow_drop_down` 18 dp. (It is the old profile chip's shape, `FilterChip`/small, 12 dp.)
Remove `showPcLine` and `PcLine`'s offline branch; `OfflineNotice` gets `onRetry`. Head: 12 top + 36 + 32 + 4 = 84 dp (today 68).
**Status text:** online `via Tailscale` / `via Wi-Fi` (`sessions_via_*` without the address, which stays in the status card tiles and the sheet); offline
`Offline since 09:12` (`sessions_offline_since`, live region polite, as today); connecting `Connecting…` (`pair_connecting`); link not online `192.168.1.42`
(`pcLineText`'s bare address). **Large text:** `FlowRow` wraps the status text under the chip when the row is full; the name ellipsizes only when the chip alone
exceeds the head's width. **Search mode** replaces the head (as today), so the chip is hidden while searching.
**Slots:** `outline` border, `onSurface` label, `onSurfaceVariant` icons. No fill, so it never competes with the profile mark (`secondaryContainer` square).

## Option B. PC name as the title

**Compose.** `HomeHead` left column: `Row(Modifier.clickable(onClickLabel…, role = Button))` = optional `ic_cloud_off` 20 dp + `Text(name, wordmark style 22/28
Literata 600, maxLines = 1, Ellipsis, weight(1f, fill = false))` + `ic_arrow_drop_down` 24 dp; under it `HomeModeSwitch` restyled: selected Literata 600 20/28
`onSurface`, other Literata 400 20/28 `onSurfaceVariant` (replaces the 28/36 + 22/28 pair). Head 12 + 28 + 28 + 4 = 72 dp (today 68). The wordmark "Aristotle"
leaves Home (it remains in the launcher, About and the lock screen). `PcLine`, `showPcLine` and its offline branch go; `OfflineNotice` gets `onRetry`.
The address is no longer on Home; it is in the status card tiles, the sheet and Settings. The title ellipsizes before the profile mark gives way
(`weight(1f)` column, mark fixed): 10a shows `cachyos-asu…` with a 12-character profile name at 1.15.
**Needs the user's decision:** Q92 chose "Chats  Stocks" as the title words; B demotes them.

## Option C. PC button in the bottom bar

**Compose.** New `PcSwitchButton` in `ui/sessions/`: `Surface(onClick, shape = MaterialTheme.shapes.small, color = Transparent, border = BorderStroke(1.dp, outline))`,
`Row(Modifier.height(40.dp).padding(start = 12.dp, end = 10.dp), spacedBy(6.dp))`: icon 18 dp, `Text(name, labelLarge, maxLines = 1, Ellipsis)`, `ic_arrow_drop_up` 18 dp
(the sheet rises). Inside `BottomAppBar(actions = …)`: Home = Search, `PcSwitchButton`, ⋮ (the Scheduled icon leaves; the ⋮ menu keeps "Scheduled jobs");
Stocks = News, Holdings, `PcSwitchButton`, ⋮. Give it `Modifier.weight(1f, fill = false)` so it shrinks before the FAB does. Budget (393 dp, FAB shown):
16 + 3 × 48 (Stocks) + FAB 72 leaves about 150 dp for the button: 14 characters fit at 1.0, about 9 at 1.15 (10b). With no FAB (offline, error page) it has
about 220 dp. Head, `PcLine`, `showPcLine`, `OfflineNotice` unchanged.
**Why not tonal:** `secondaryContainer` on the bar's `surfaceContainer` is 1.0:1 (light) and 1.6:1 (dark), so the button would have no visible edge; the outline is
3.3:1 / 4.6:1 (≥ 3:1 non-text). A filled `primary` button would be the loudest thing in the bar and read as the main action (design.md §1: primary = main action).
**Risk worth saying twice:** in Chats online the head still shows no PC at all (today's rule hides the line behind the status card), so the PC name appears only in
the bar. If the user expects "tap the name at the top", C does not match Q149's wording.

## Screens that do not depend on the option

- **Settings › Connection & PCs** (5). `LargeTopAppBar` as the other Settings pages, title "Connection & PCs". "PCs" `SubHeader` then a `RowGroup` (grouped rows,
  design.md §3): per PC name `titleMedium`, line `bodyMedium` `onSurfaceVariant`; the active PC has an "Active" tag (`labelMedium`, `secondaryContainer` /
  `onSecondaryContainer`, `extraSmall` shape; it marks a real state, not decoration) and its row is expanded; a tap on another row expands it (chevron
  `expand_more` ↔ `arrow_drop_up`, `stateDescription` Expanded / Collapsed). Expanded row: `TextButton`s Rename, Pair again, Unpair (Unpair in `error`, on
  `surfaceContainerLow` so the design.md §1 trap does not apply: 5.3:1 light). Then `FilledTonalButton` "Add a PC". Then a `bodySmall` line "Fingerprint, saved
  addresses and history below belong to little-boy.", and today's sections (Saved addresses, Find PC, History, Keep connected) unchanged and acting on the active
  PC. There is no "Switch" action here (Q149: Settings is for add, rename, unpair).
- **Unpair one** (6, Q152). `AlertDialog` as `UnpairDialog` today, with the PC named in title and text, the revoke command block (`SelectionContainer`, mono 13/18,
  `surfaceContainerHighest`, `aristotle-server devices revoke <id>`) and one added line naming where Aristotle goes next. Confirm = `OutlinedButton` in `error`
  (4.7:1 light on the dialog's `surfaceContainerHigh`, as today). With the last PC the text says "Aristotle then opens the pair screen." instead.
- **Banner** (7, Q157). The `ConnectionNotice`/Compatibility style: `Surface(medium, surfaceContainerHighest)` under the head, above the status card; error-coloured
  `ic_error` 20 dp as a non-text mark (so the 4.4 trap does not apply), title `titleSmall` `onSurface`, body `bodyMedium` `onSurfaceVariant`, `TextButton` "Pair again"
  (re-pairs **that** PC, keeps its settings, Q160) and a 48 dp close `IconButton`. `liveRegion = Polite`. It stays until dismissed or until Pair again is tapped; it
  names the PC that removed the phone, not the active one. One banner at a time; what a second removal does is open (see questions).
- **Replace** (8, Q160). `AlertDialog`: title "Replace little-boy?", the explanation, a two-row mono block "On this phone 4F2A 91C0 / This PC 77D1 03BE" (first 8 hex of each
  pin, so the user can see they differ), Cancel (text) and Replace (`Button`, filled: it is the main action and it keeps settings, so it is not destructive).
  Shown after the pair request succeeds, because the name arrives in the pair-201 reply (red-team m1).
- **Rename** (9a). `AlertDialog` with an `OutlinedTextField` (label "Name", `maxLength` 32, counter "6/32"), supporting text "The PC calls itself cachyos-asus-1. Empty uses
  that name." so the server name stays visible; Save is disabled when the text is unchanged. The rename is stored in `pcname.user.<id>`, never overwritten by `/v1/me`.
- **Duplicates and long names** (9b). The sheet row shows `little-boy · 4F2A` and `little-boy · 91C0`; a 36-character name is cut at 32 and ellipsized by width.

## Copy (EN + ID); new keys proposed

ID reuses the app's wording ("PC", "Sandingkan lagi" on Home, "Pasangkan lagi" in Settings as today, "Lepaskan", "Anda"). Strings marked * exist today.

| Key (proposed) | EN | ID |
|---|---|---|
| `pc_switch_title` | Switch PC | Ganti PC |
| `pc_switch_add` | Add a PC | Tambah PC |
| `pc_switch_description` | Switch PC. Current: %1$s, %2$s | Ganti PC. Saat ini: %1$s, %2$s |
| `pc_state_connected` / `_offline` / `_connecting` | connected / offline / connecting | tersambung / offline / menghubungkan |
| `pc_row_active` | %1$s · via Tailscale · connected | %1$s · lewat Tailscale · tersambung |
| `pc_row_used` | %1$s · last used %2$s | %1$s · terakhir dipakai %2$s |
| `sessions_connecting`* | Connecting to %1$s… | Menghubungkan ke %1$s… |
| `sessions_offline_since`* | Offline since %1$s | Offline sejak %1$s |
| `pc_banner_title` | %1$s removed this phone | %1$s menghapus ponsel ini |
| `pc_banner_body` | You're now on %1$s. | Sekarang Anda memakai %1$s. |
| `conn_pair_again`* | Pair again | Sandingkan lagi |
| `pc_banner_dismiss` | Dismiss | Tutup |
| `settings_pcs_header` | PCs | PC |
| `pc_tag_active` | Active | Aktif |
| `pc_rename` | Rename | Ubah nama |
| `settings_repair`* (title) | Pair again | Pasangkan lagi |
| `pc_unpair` | Unpair | Lepaskan |
| `pc_settings_scope` | Fingerprint, saved addresses and history below belong to %1$s. | Sidik jari, alamat tersimpan, dan riwayat di bawah milik %1$s. |
| `pc_unpair_title` | Unpair %1$s? | Lepaskan %1$s? |
| `pc_unpair_text` | This phone forgets only %1$s: its access token, certificate fingerprint and addresses, your unsent drafts and its settings (profile, pins). Your other PCs stay paired. %1$s still knows this phone: to remove it there too, run this on %1$s: | Ponsel ini hanya melupakan %1$s: token akses, sidik jari sertifikat dan alamatnya, draf yang belum terkirim, dan pengaturannya (profil, sematan). PC lainnya tetap tersandingkan. %1$s masih mengenal ponsel ini: untuk menghapusnya di sana juga, jalankan ini di %1$s: |
| `pc_unpair_next` | Aristotle then switches to %1$s. | Aristotle lalu beralih ke %1$s. |
| `pc_unpair_last` | Aristotle then opens the pair screen. | Aristotle lalu membuka layar penyandingan. |
| `pc_replace_title` | Replace %1$s? | Gantikan %1$s? |
| `pc_replace_text` | A PC named %1$s is already on this phone, but this one has a different certificate. If you reinstalled aristotle-server or deleted its key on %1$s, replace it: the phone keeps its profile, pins and drafts. If it is a different PC with the same name, cancel and rename that PC first. | PC bernama %1$s sudah ada di ponsel ini, tetapi yang ini punya sertifikat berbeda. Jika Anda memasang ulang aristotle-server atau menghapus kuncinya di %1$s, gantikan: ponsel menyimpan profil, sematan, dan draf-nya. Jika ini PC lain dengan nama sama, batalkan dan ganti nama PC itu dulu. |
| `pc_replace_old` / `_new` / `_confirm` | On this phone / This PC / Replace | Di ponsel ini / PC ini / Gantikan |
| `pc_rename_title` / `_label` | Rename PC / Name | Ubah nama PC / Nama |
| `pc_rename_hint` | The PC calls itself %1$s. Empty uses that name. | PC ini menamai dirinya %1$s. Kosongkan untuk memakai nama itu. |
| `pc_max` | Up to 8 PCs | Maksimal 8 PC |

Existing inconsistency to fix while here: ID uses "Sandingkan lagi" (`conn_pair_again`) and "Pasangkan lagi" (`settings_repair`) for the same action.

## Accessibility and TalkBack

- **Control** (all options): one node, "Switch PC. Current: cachyos-asus-1, offline, button"; the visible name is not read separately (`clearAndSetSemantics`). The caret and
  computer icons are decorative (`contentDescription = null`). Long names read in full; the ellipsis is visual only.
- **Sheet**: opens with focus on the active row; rows are `Role.RadioButton` inside `selectableGroup`, spoken "little-boy, 100.74.61.96, via Tailscale, connected, selected,
  radio button, 1 of 3"; "Add a PC" is a button. Closing returns focus to the control. After a tap, `Connecting to cachyos-asus-1…` is a polite live region (once, not
  per second); the control's own description updates to "connecting".
- **Duplicate names**: spoken as "little-boy, fingerprint 4F2A" (the suffix is read, not hidden).
- **Banner**: live region polite, read once; the close button is "Dismiss"; "Pair again" names its PC through `onClickLabel = "Pair again with little-boy"`.
- **Settings row**: `Role.Button`, `stateDescription` "Expanded/Collapsed", `onClickLabel` "Show actions for cachyos-asus-1"; the buttons inside say "Rename cachyos-asus-1" etc.
  (`contentDescription` per button, so three identical "Unpair" buttons are not ambiguous).
- **Dialogs**: title is the heading; the revoke command is selectable text; the rename field has a label, a counter ("6 of 32") and the hint as supporting text; the
  confirm buttons are not auto-focused.
- Colour is never the only signal: offline = cloud-off icon + words; active PC = radio / tag + words; Unpair = words + delete icon.
- Reduced motion: only the connecting spinner and bar animate; both follow design.md §4 (static arc / static 40 % bar).
- Not verified: TalkBack on a device, font scale 1.3, on-device 393 dp. The board checks 1.15 (the app's Large, 1.15 × the phone's 1.0).

## Contrast (computed, WCAG 2.x, design.md §1 hex values; text ≥ 4.5, non-text ≥ 3)

No new colour, so nothing to approve. Pairs used by the new parts (`options-src/contrast.py` prints this table):

| Pair (use) | Light | Dark |
|---|---|---|
| onSurface / surface (PC name, head, sheet title) | 13.6 | 14.5 |
| onSurfaceVariant / surface (status text) | 7.2 | 9.8 |
| onSurfaceVariant / surfaceContainerLow (sheet and settings lines) | 6.8 | 9.2 |
| onSurface / surfaceContainerHighest (selected sheet row, command block) | 10.6 | 10.1 |
| onSurfaceVariant / surfaceContainerHighest (notice sub-line) | 5.6 | 6.8 |
| primary / surfaceContainerHighest (banner "Pair again", notice "Retry now") | 8.9 | 9.0 |
| primary / surfaceContainerLow (Rename, Pair again in a settings row) | 10.7 | 12.1 |
| error / surfaceContainerLow (Unpair in a settings row) | 5.3 | 10.2 |
| error / surfaceContainerHigh (Unpair in the confirm dialog) | 4.7 | 8.7 |
| onSurfaceVariant / surfaceContainerHigh (dialog body) | 6.0 | 7.9 |
| primary / surfaceContainerHigh (dialog Cancel) | 9.5 | 10.4 |
| onSecondaryContainer / secondaryContainer (Active tag) | 11.7 | 8.2 |
| onSurfaceVariant / surfaceContainer (bottom-bar icons) | 6.4 | 8.8 |
| onSurface / surfaceContainer (option C button label) | 12.1 | 13.0 |
| outline / surface (chip border, non-text) | 3.7 | 5.1 |
| outline / surfaceContainer (option C button border, non-text) | 3.3 | 4.6 |
| tertiary / surface (connecting spinner and bar, non-text) | 5.5 | 10.4 |
| secondaryContainer / surfaceContainer (option C as a tonal button; **rejected**) | 1.0 | 1.6 |

Lowest text pair: error on `surfaceContainerHigh` (4.7, light), the same as the existing Unpair dialog. Nothing below 4.5.

## Proposed edits to design.md (for the build ticket, after the user picks)

- §5 "Profile chip" stays. Add **PC control** (the option picked) and **Switch sheet** (above). Add **Banners**: "PC removed this phone" (Q157) next to Offline / Compatibility.
- §5 "Error pages": add one sentence: the Home head or bar, with the PC control, stays on every list page.
- §7: B only: the "Aristotle" wordmark leaves Home; no other exception.

## Open questions (not decided here)

1. **Which option** (A recommended, B needs the Q92 yes, C is the fallback).
2. **m11, Home mode** (Chats / Stocks): keep global as today, or remember per PC? Switching to a PC with no stocks keeps you in an empty Stocks view. Per PC is cheap (one key per
   pcId, default Chats). Not designed here either way.
3. **"Connected" notification** (`BackgroundRules.kt`): show the PC name (recommended yes). Today "Connected to 100.74.61.96 via Tailscale"; proposed "Connected to little-boy via
   Tailscale" (ID: "Tersambung ke little-boy lewat Tailscale"). The Reconnecting / Hermes-down lines get the name too.
4. **Replace dialog**: only Cancel and Replace (Q160), or also "Add as a separate PC" (then duplicates get the suffix, 9b)?
5. **Settings rows**: actions behind a tap on the row (drawn), always visible on each row, or a ⋮ per row?
6. **One PC only**: keep the caret and sheet (it holds "Add a PC"), or hide the caret until a second PC exists?
7. **Unpair in the dialog**: say which PC Aristotle goes to next (drawn), or only "another PC"?
8. **Two removals in a row** (two PCs revoke the phone): replace the banner, or stack two?

## Slop audit (claude-design / antislop-ui)

Score **0–1 / 10**. Fired: none of tells 1–9 (palette A, no gradient, no icon toppers, no accent rails, Literata + Atkinson, no centred stack, no feature tiles; the one icon above
a headline is the existing link strip). Tell 10 (wrong surface): Operate is the right surface; the three options share their bodies on purpose, so only the control differs.
Every number, name and address on the board is labelled illustrative; every control on the board maps to a composable.

## What was and was not verified

Verified: board opens from `file://`, 64 phones render (3 options × 9 states + 5 shared, × light/dark), Literata / Atkinson load, no phone element leaves its 393 dp screen
(`options-src/shoot.py`), screenshots viewed for light, dark, EN and ID. Not verified: on-device size, TalkBack, font scale 1.3, a clickable prototype (the board is static; Tweaks switch language,
theme, option and the touch-target overlay).
