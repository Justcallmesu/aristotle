# Error pages: options notes (AE1)

Board: `docs/design/chat-errors/options.html` (source `options-src/`, rebuild with `python3 docs/design/chat-errors/options-src/build.py`).
Screenshots: `docs/design/chat-errors/shots/opt-{a,b,c}-{light,dark}.png` (English) and `…-id.png` (Indonesian).
Spec: `docs/chat-errors/spec.md` Q140–Q144. Nothing in the app changed.

Surface: **Operate**. One thing is blocked, there is one action; cause first, action in the thumb zone, technical detail last.
The only live element is the retry cue (4503: every 10 s; busy chat: every 15 s).

## Shared rules (all options)

- Palette A, the three type families and the Soft shapes only. **No new colour, no new token.** Contrast numbers below come from the
  design.md §1 hex values, computed with the WCAG formula.
- Headline `headlineSmall` (Literata 24/32), left-aligned, `semantics { heading() }`. Body `bodyLarge` or `bodyMedium`,
  `onSurfaceVariant`. Details are mono 11.5/17 (`AristotleTextStyles.details`), `onSurfaceVariant`.
- One action per page, `Button(shape = ButtonShape, modifier = Modifier.fillMaxWidth())` (4505 stays `FilledTonalButton`, as now),
  pinned to the bottom of the content region: `Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp))`
  under a `weight(1f)` scrolling area. Visible height 40 dp, touch area 48 dp from `minimumInteractiveComponentSize` (design.md §4, Q67);
  measured on the board: the `.hit` wrapper is 48 dp in every shot.
- **Retry cue** (4503 and busy chat only): `Text("Trying again in 12 s")` with `fontFeatureSettings = "tnum"` and a
  `LinearProgressIndicator(progress = { elapsed / interval }, color = tertiary, trackColor = surfaceContainerHighest, Modifier.fillMaxWidth().height(4.dp))`
  (tertiary = live work, design.md §1). Update once per second, no easing loop. Accessibility: the countdown text must **not** be a live
  region (it would be spoken every second); put `liveRegion = Polite` on the title only and give the cue a static
  `contentDescription` ("Trying again soon"). Reduced motion (`ANIMATOR_DURATION_SCALE == 0`): drop the bar, keep the text.
  While an attempt is running the cue reads "Trying now…" with the indeterminate bar; it never loops after the page leaves the screen
  (Q143: only while visible and online).
- Pages without a cue (4505, certificate, list failed, not found, unknown) show nothing animated. 4505 has no auto retry today, so none is promised.
- Colour is never the only signal: failing tiles in B carry an icon and a status word; every state has a text title.
- Text size 1.3×: all body text wraps; A and C reflow with no change. B's tile strip needs a rule, see B.

## Contrast (computed, WCAG 2.x; text ≥ 4.5, non-text ≥ 3)

| Pair (use) | Light | Dark |
|---|---|---|
| onSurface / surface (headline) | 13.6 | 14.5 |
| onSurfaceVariant / surface (body, cue, details in A/B) | 7.2 | 9.8 |
| onSurfaceVariant / surfaceContainerLow (body and facts in C) | 6.8 | 9.2 |
| onSurface / surfaceContainerLow (fact values in C) | 12.8 | 13.6 |
| onSurfaceVariant / surfaceContainerHighest (A details block) | 5.6 | 6.8 |
| onErrorContainer / errorContainer (B failing tile) | 10.4 | 7.1 |
| onSurface / surfaceContainerHighest (B busy tile) | 10.6 | 10.1 |
| onPrimary / primary (filled button) | 11.6 | 10.6 |
| onSecondaryContainer / secondaryContainer (tonal button, 4505) | 11.7 | 8.2 |
| primary / surface ("Details" text button in A) | 11.4 | 13.0 |
| outline / surface (B connector line, non-text) | 3.7 | 5.1 |
| tertiary / surface (progress indicator, non-text) | 5.5 | 10.4 |

No new colours, so there are no new contrast numbers to approve. The design.md §1 trap (light `error` text on Highest = 4.4) is avoided:
no error-coloured text anywhere; B uses `onErrorContainer` on `errorContainer`.

---

## Option A. Margin note  (conservative)

**Rationale:** today's page, typeset properly: headline and cause on top, the action pinned full-width in the thumb zone, details behind a row.
**Trade-off:** cheapest and calmest; still only text on parchment, so it answers "plain" with hierarchy alone.

**Compose:** `Column(Modifier.fillMaxSize())` > `Column(Modifier.weight(1f).verticalScroll().padding(24.dp, 40.dp, 24.dp, 16.dp), spacedBy 12.dp)`:
`Text(headlineSmall)`, `Text(bodyLarge, onSurfaceVariant)`, cue (16 dp above), a `TextButton`-style row "Details ⌄" (min height 48 dp, `labelLarge`,
`primary`, chevron `expand_more` 20 dp rotating 180° over 200 ms, the existing expand motion) and `AnimatedVisibility(expandVertically + fadeIn)` for a
`Surface(shape = small, color = surfaceContainerHighest)` holding the mono details (12 dp inner padding). Details collapsed by default; the unknown-failure page
(state 7) starts expanded because the details are the only extra information. Reuse `DetailsBlock` from ConnectionPage.kt.

**Replaces design.md §5 "Connection pages". Proposed text:**
> **Error pages** (session-list pages replace the list and keep the top bar; chat pages replace the transcript and keep the chat top bar): left-aligned `headlineSmall`
> title (no icon), one `bodyLarge` `onSurfaceVariant` paragraph = cause + the one fix, an optional tabular retry line with a 4 dp `tertiary` progress bar (pages that retry by
> themselves only), a "Details" disclosure row (48 dp) that expands a mono block (close code + reason) on `surfaceContainerHighest`, and the one action as a full-width
> `Button` pinned at the bottom (4505: `FilledTonalButton`). Pages: 4503 Retry now; 4505 Check again; certificate Pair again; list failed Retry; busy chat Retry now (auto every 15 s while visible);
> chat not found Back to chats; unknown failure Retry.

---

## Option B. Link path  (recommended; divergent)

**Rationale:** a three-tile strip (Phone, Server, Hermes; in a chat: Phone, Hermes, Chat) shows where the link stops before the user reads a word; headline, paragraph, cue and details follow; the action stays pinned.
Colour only marks the failing tile (`errorContainer`) and the busy tile (`surfaceContainerHighest`, not an error), and each carries an icon plus a status word.
**Trade-off:** most explanatory and most distinctive, but it is one new small composable and 3 short status words per state per language. It breaks design.md §7 "no icon above state-page headlines" in spirit (a strip above the headline), so it needs that exception written.

**Compose:** new `LinkPath(nodes: List<PathNode>, cuts: List<Boolean>)` in `ui/components/`: a `Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min))` of three tiles
(`Weight(1f)`, `Surface(shape = medium, color = surfaceContainerLow)`; padding 12 dp start / 8 dp end / 12 dp vertical; min height 88 dp) with a 16 dp connector between them
(`Divider`-like 2 dp line, `outline`; dashed via `PathEffect.dashPathEffect(floatArrayOf(6f, 4f))` when the segment is the broken one). Tile = `labelMedium` name (`onSurfaceVariant`) over a
`labelMedium`-weight 12/16 status (600) with a 16 dp icon (`close` for a failure, `schedule` for busy; none when fine). Failing tile `errorContainer`/`onErrorContainer`; busy tile `surfaceContainerHighest`/`onSurface`;
"not reached" tile transparent with a 1 dp `outline` border. The strip is one accessibility node: `clearAndSetSemantics { contentDescription = "Phone: Connected. Server: Answered. Hermes: Not running." }`.
Below it: `headlineSmall`, `bodyMedium` at 15/22 (a one-off size, or use `bodyLarge` 16/24 if the exception is not wanted), cue, details as a mono caption (16 dp above, no box, wraps).
Font scale above 1.15: collapse the strip into three stacked rows (name left, status right), same tiles, to avoid wrapped tile text. State-to-tile map is in the board source (`STATES` in `options-src/src.html`).

**Replaces design.md §5 "Connection pages". Proposed text:**
> **Error pages** (session-list pages replace the list, top bar stays; chat pages replace the transcript, chat top bar stays): a **link strip** first (`LinkPath`: three `medium` tiles on `surfaceContainerLow`
> joined by 2 dp `outline` connectors, dashed where the link stops; the failing tile `errorContainer`, the busy tile `surfaceContainerHighest`; each non-fine tile has a 16 dp icon and a status word),
> then the `headlineSmall` title, one `bodyMedium` paragraph = cause + the one fix, the retry line with a 4 dp `tertiary` bar (pages that retry by themselves only), the mono details caption, and the one action as a full-width `Button` pinned to the bottom.
> **§7 exception:** the link strip above the headline is product information (which link failed), not decoration; no other icon above a headline.

---

## Option C. Bottom panel  (strong fit for "details, secondary")

**Rationale:** the title sits alone in a quiet upper area; a tonal panel from the bottom holds cause, three labelled facts (PC, next try, details) and the action, all within thumb reach.
**Trade-off:** details become an ordinary labelled row and the action is lowest; the panel resembles a bottom sheet but is not dismissible, and the empty upper third can read as unfinished. Short bodies make the panel short, so the title height varies between states.

**Compose:** `Column(Modifier.fillMaxSize())`: `Box(Modifier.weight(1f).padding(horizontal = 24.dp, bottom = 28.dp), contentAlignment = BottomStart)` with the `headlineSmall` title, then
`Surface(shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) /* extraLarge top */, color = surfaceContainerLow)` with `Column(padding 24.dp, 24.dp, 24.dp, 12.dp)`: body (`bodyLarge`, `onSurfaceVariant`),
facts (`Row` per fact: 84 dp `labelMedium` label, value `bodyMedium` or mono 11.5; 1 dp `outlineVariant` divider above each, 10 dp vertical padding), cue bar, button (12 dp above). Facts: PC (always, `cachyos-asus-1`),
Next try (4503 and busy only, tnum), Details (always, mono, wraps). Add `navigationBarsPadding()` and `imePadding()` is not needed. No shadow, no scrim, no drag handle.

**Replaces design.md §5 "Connection pages". Proposed text:**
> **Error pages** (session-list pages replace the list, top bar stays; chat pages replace the transcript, chat top bar stays): `headlineSmall` title, left-aligned, at the bottom of the free area; below it a non-modal **panel**
> (`surfaceContainerLow`, `extraLarge` top corners, no shadow) holding one `bodyLarge` `onSurfaceVariant` paragraph = cause + the one fix, labelled fact rows (PC, Next try where the page retries itself, Details in mono) separated by `outlineVariant`
> hairlines, a 4 dp `tertiary` bar under "Next try", and the one action as a full-width `Button` at the panel's bottom.

---

## Strings (key, EN, ID)

`%1$s` = PC name (`cachyos-asus-1`). **Check:** today `ConnectionPage` passes `address` (a display address) as `%1$s`, not the PC's name; the build needs the paired PC's name for every page, including the chat pages (open question 2).
Existing keys are kept where the text is the same page; changed text is marked (changed).

| Key | EN | ID |
|---|---|---|
| `conn_4503_title` | Hermes isn't running | Hermes tidak berjalan |
| `conn_4503_body` (changed) | aristotle-server on %1$s answered, but Hermes isn't running there. Start Hermes on that PC. Aristotle reconnects by itself. | aristotle-server di %1$s menjawab, tetapi Hermes tidak berjalan di sana. Jalankan Hermes di PC itu. Aristotle akan tersambung lagi sendiri. |
| `conn_4505_title` | Hermes was updated | Hermes diperbarui |
| `conn_4505_body` (changed) | Hermes on %1$s now uses a newer protocol than this aristotle-server knows, so the server stopped relaying. Update aristotle-server on that PC, then check again. | Hermes di %1$s sekarang memakai protokol yang lebih baru daripada yang dikenal aristotle-server ini, jadi server berhenti meneruskan. Perbarui aristotle-server di PC itu, lalu periksa lagi. |
| `conn_cert_title` (changed) | The PC's certificate changed | Sertifikat PC berubah |
| `conn_cert_body` (changed) | %1$s answered with a different certificate from the one you confirmed when pairing. If you deleted aristotle-server's key, pair again. If you didn't, another device may be answering at this address. | %1$s menjawab dengan sertifikat yang berbeda dari yang Anda cocokkan saat penyandingan. Jika Anda menghapus kunci aristotle-server, sandingkan lagi. Jika tidak, mungkin perangkat lain yang menjawab di alamat ini. |
| `conn_list_title` (changed) | Can't load your chats | Daftar chat tidak bisa dimuat |
| `conn_list_body` (changed) | Hermes on %1$s answered, but the chat list didn't load. Retry. If it keeps failing, check Hermes on that PC. | Hermes di %1$s menjawab, tetapi daftar chat gagal dimuat. Coba lagi. Jika terus gagal, periksa Hermes di PC itu. |
| `chat_busy_title` (new) | This chat is busy | Chat ini sedang sibuk |
| `chat_busy_body` (new) | This chat is busy in the Hermes Desktop on %1$s. Once it's free there, Aristotle opens it by itself. | Chat ini sedang sibuk di Hermes Desktop pada %1$s. Begitu bebas di sana, Aristotle membukanya sendiri. |
| `chat_notfound_title` (new) | Chat not found | Chat tidak ditemukan |
| `chat_notfound_body` (new) | Hermes on %1$s has no chat with this id. It may have been deleted on the PC. | Hermes di %1$s tidak punya chat dengan id ini. Mungkin sudah dihapus di PC. |
| `chat_load_failed_title` (changed) | Can't open this chat | Chat tidak bisa dibuka |
| `chat_load_failed_body` (changed) | Hermes answered, but the chat didn't load. Retry. If it keeps failing, check the chat in Hermes on %1$s. | Hermes menjawab, tetapi chat gagal dimuat. Coba lagi. Jika terus gagal, periksa chat ini di Hermes pada %1$s. |
| `conn_retry_now` | Retry now | Coba sekarang |
| `conn_check_again` | Check again | Periksa lagi |
| `conn_pair_again` | Pair again | Sandingkan lagi |
| `conn_retry` (new; list failed, unknown) | Retry | Coba lagi |
| `chat_back_to_chats` (new) | Back to chats | Kembali ke daftar chat |
| `conn_details` | Details | Detail |
| `conn_retry_in` (new, `%1$d`) | Trying again in %1$d s | Mencoba lagi dalam %1$d detik |
| `conn_retrying` (new) | Trying now… | Mencoba sekarang… |
| `conn_next_try` (C only) | Next try | Coba lagi |
| `conn_next_try_value` (C only, `%1$d`) | in %1$d s | dalam %1$d detik |
| `conn_fact_pc` (C only) | PC | PC |
| `link_phone` (B only) | Phone | Ponsel |
| `link_server` (B only) | Server | Server |
| `link_hermes` (B only) | Hermes | Hermes |
| `link_chat` (B only) | Chat | Chat |
| `link_ok_connected` (B) | Connected | Tersambung |
| `link_ok_answered` (B) | Answered | Menjawab |
| `link_refused` (B, cert) | Refused | Menolak |
| `link_not_running` (B, 4503) | Not running | Tidak berjalan |
| `link_stopped` (B, 4505 server) | Stopped relaying | Berhenti |
| `link_updated` (B, 4505 Hermes) | Updated | Diperbarui |
| `link_cert_changed` (B) | Certificate changed | Sertifikat berubah |
| `link_not_reached` (B, cert) | Not reached | Belum sampai |
| `link_list_failed` (B) | List failed | Daftar gagal |
| `link_busy` (B) | Busy in Desktop | Sibuk di Desktop |
| `link_not_found` (B) | Not found | Tidak ditemukan |
| `link_not_loaded` (B) | Didn't load | Gagal dimuat |

Details strings are not translated (technical text): `close 4503 · hermes_not_running`, `close 4505 · hermes_protocol_unsupported`, `session.list failed: 5000`,
`session.resume failed: 4001 runtime_coordination_required`, `session.resume failed: 4007 session not found`, `session.resume failed: 4001 invalid_params`.
The certificate details line on the board (`cachyos-asus-1 certificate differs from the paired one`) is illustrative: the real string is whatever `LinkState` builds today (`"<address> <details>"`). The `session.list failed: 5000` line is likewise an example of the real `listProblem` shape.
Which reasons map to which page (4001 profile_mismatch, 5000, others) stays the AE2 mapping task; the unknown page covers them.

Copy rules applied: cause + the one fix, no blame, no emoji, no exclamation marks; "chat" is used in the UI copy (the session list is "your chats").
Indonesian keeps the existing formal "Anda" and the existing verbs (menjawab, sandingkan, coba, periksa).

## Slop self-audit (10 tells, 0 = clean)

- A: 0. Left-aligned, real type, no icon, no card grid; weakness is plainness, not slop.
- B: 1. The strip could read as an "icon topper"; it is product-specific (one tile per real link) and carries state words, which is why it is kept.
- C: 1. Large rounded surface; justified as the thumb-zone container and radius is the token `extraLarge`.

## Not verified

- On-device look at 393 dp and with system font scale 1.3 (board only; B's stacked fallback is a proposal, not drawn).
- TalkBack order and the countdown announcement behaviour (specified, not tested).
- Real Literata rendering on the phone (the board embeds the same Literata/Atkinson fonts as the v2 boards).
