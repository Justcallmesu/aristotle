# Multi-PC — spec

Status: decisions taken (Q149-Q155); plan red-team (MP-RT) before tickets are dispatched.
Discovery (facts with cites): `docs/multi-pc/discovery.md`. Prior decision Q25 (`docs/spec.md:92`): "v1: one PC, profile switching.
Connection code keyed per PC so multi-PC is additive." It mostly holds (discovery §1-§2): pairings are already stored one entry per
PC plus an active pointer (`android/app/src/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt:55`, `:183-186`).
Supersedes the "multiple PCs (later)" out-of-scope line (`docs/spec.md:38`) for the scope below.

## 1. Why
User 2026-12-01: the phone is paired with one PC at a time; switching between little-boy and cachyos-asus-1 means unpair + re-pair,
which loses that PC's settings and every draft (`android/app/src/main/java/io/github/justcallmesu/aristotle/data/PcRecords.kt:22-36`).

## 2. What the user gets (option A, discovery "Design options")
- The phone keeps several paired PCs. One is active at a time; the others are idle (no connection, no notifications).
- Home shows the active PC's name; tapping it opens a picker to switch in one tap.
- Settings › Connection & PCs lists the PCs: add a PC, pair again, unpair one, rename.
- Each PC keeps its own profile pick, pins, Home views, drafts, connection history and stocks.

## 3. Decisions
| Id | Decision | Source | Consequence |
|---|---|---|---|
| Q148 | Start the multi-PC spec now, in parallel with the 2.3.0 phone checks; discovery first, design after. | User 2026-12-01 ("sure") | Read-only discovery (MP0) done. |
| Q149 | Switch PCs by tapping the PC name on Home (picker sheet, one tap). | User 2026-12-01 (discovery Q-A, option 1) | Settings keeps the PC list for add/rename/unpair (needed anyway), not as the switch path. |
| Q150 | No notifications from PCs you are not on: only the active PC notifies (option A). | User 2026-12-01 (Q-B, option 1) | No extra battery. With Q151: a stock alert raised on an inactive PC is never notified; after switching back it shows in that PC's list as already seen (discovery §8). Session approvals on an inactive PC wait until you switch. |
| Q151 | Stocks stay separate per PC (watchlist, holdings, alerts belong to each PC's server). | User 2026-12-01 (Q-C, option 1) | No server change; the stock alert cursor becomes per PC (MP3). |
| Q152 | "Unpair" on one PC forgets only that PC on the phone and switches to another stored PC (or the pair screen if none is left). The PC keeps the phone's device entry until revoked there, as today. | User 2026-12-01 (Q-D, option 1) | The forgotten PC still accepts the old token until `aristotle-server devices revoke` on it; the confirm text says so. No server change. |
| Q153 | Pairing a PC that is already in the list (same pin fingerprint) re-pairs that entry and keeps its profile, pins and drafts. | User 2026-12-01 (Q-E, recommended) | One row per PC; `PcRecords.replace` carries settings to the new pcId (MP5). |
| Q154 | PC name = the PC's short hostname from the server, renamable on the phone; fallback to the address. | User 2026-12-01 (Q-F, recommended) | Additive optional `pc.name` in `/v1/me` (no protocol bump; not in the pairing QR, old apps refuse unknown keys) (MP1). |
| Q155 | The app updates from whichever PC you are on, when it offers a newer version (never a downgrade), as today. | User 2026-12-01 (Q-G, recommended) | Both PCs' bundles must be signed with the same key (they are: same release key). |
| Q156 | Stock alerts a PC raised while you were on another PC stay silent on switching back: shown in that PC's list as already seen, no buzz, no "N new". Confirms Q150. | User 2026-12-01 (red-team D1, option 1) | MP3/MP4: switching to a PC first moves that PC's alert cursor to "now"/marks the backlog seen before the long-poll can notify (red-team M3). |
| Q157 | A PC revoking the phone (or an unreadable pairing) while another PC is stored: switch to another stored PC automatically, with a Home banner ("<PC> removed this phone" + Pair again). With no other PC: pair screen, as today. | User 2026-12-01 (D2, option 1) | MP4: revoke/forget carry the PC id (MP2b) so only THAT PC is removed (red-team B1); banner state on Home. |
| Q158 | On a switch, the old PC's session and stock notifications are cleared; a leftover tap opens Home and does nothing else. | User 2026-12-01 (D3, option 1) | MP4: clear on every active-PC change; a tap whose PC is not active is ignored (notification intents carry the PC id). |
| Q159 | PCs stored but none active (after an old app removed one): open the last PC used. | User 2026-12-01 (D4, option 1) | MP2: `lastUsed` per entry; MP4 picks it at start. |
| Q160 | Home's "Pair again" re-pairs THAT PC and keeps its settings, also when its certificate changed. "Add a PC" with a known PC name but a new certificate asks "Replace <name>?" (yes = re-pair that row, keep settings). | User 2026-12-01 (D5+D6, option 1) | MP5: re-pair by row (pcId), not only by fingerprint; name match prompts. All four forget paths reviewed (red-team M5). Extended by Q163. |
| Q161 | Multi-PC look = option A of `docs/design/multi-pc/options.html`: a permanent outlined PC chip (icon, name, caret) under "Chats Stocks" on every Home page incl. error pages; "Retry now" moves into the offline notice; head +~16 dp. Q92 title unchanged. | User 2026-12-06 "just follow your recommendations" (MP6-D Q1) | MP6 builds A; binding values go into `docs/design.md` (MP6-D2). |
| Q162 | Home mode (Chats/Stocks) is remembered per PC, default Chats (red-team m11). | Same reply (MP6-D Q2) | One settings key per pcId; MP4 forgets it with the PC, MP5 carries it on re-pair. |
| Q163 | "Add a PC" with a known name but a new certificate offers Replace <name> OR Add as a separate PC (duplicates get the short fingerprint suffix, board 9b). | Same reply (MP6-D Q4) | MP5 + MP6. |
| Q164 | Board defaults: ongoing notification names the PC ("Connected to little-boy via Tailscale"; Reconnecting / Hermes-down lines too); Settings PC actions behind a tap on the row; caret + sheet shown even with one PC (holds "Add a PC"); Unpair confirm names the PC Aristotle goes to next; a second removal banner replaces the first. | Same reply (MP6-D Q3, Q5-Q8) | MP6; MP4 must pick the next PC before the Unpair dialog shows. |

### PM decisions (technical / copy consistency; the user can change any)
| Id | Decision | Why |
|---|---|---|
| P10 | Indonesian "Pair again" = "Sandingkan lagi" everywhere; MP6 also renames `settings_repair`, `repair_title`, `update_failed_certificate` from "Pasangkan" to the "sandingkan" stem. | The app uses "sandingkan" ~10 times (incl. `conn_pair_again`), "pasangkan" 3 times (MP6-D2 report). One word for one action. |
| P11 | Notification lines with the PC name: EN "Reconnecting to %1$s…" / "Hermes isn't running on %1$s"; ID "Menyambung ulang ke %1$s…" / "Hermes tidak berjalan di %1$s". | Same stems as the existing `link_reconnecting` / Hermes-down strings; only the name is added. |
| P12 | "Add as a separate PC" is a `FilledTonalButton` between Replace (filled) and Cancel (text) in the Replace dialog. | Secondary action rank per design.md §5 buttons; MP6-D2 choice, PM accepted. |
| P13 | The chip's "Connecting…" status uses the existing `pair_connecting` key (VERIFIED `values/strings.xml:17`, `values-in/strings.xml:13`). | Reuse, no new key. |
| P14 | Forgetting ONE PC while another stays keeps the phone's debug log (diagnostics, not PC data; red-team m9); removing the LAST PC clears it as today. MP6 Unpair text must not promise the log is cleared in the one-of-several case. PM reading — confirm. | The log helps diagnose the remaining PC; clearing it on every single-PC removal destroys evidence the user may need. |
| P15 | A Stocks wrong-PC answer, a late stock long-poll answer and a revoke are handled per PC id (MP2b/MP4); revoke is delivered as a non-conflated event before the state (MP2b review item 2). | A StateFlow can overwrite `Revoked(A)` with a switch; an event cannot. |
| P16 | Pairing refused because the PC id collides with a stored PC under another certificate: plain line `pair_message_collision` (MP5 fallback; design.md has no refusal copy). `alerts_active` is kept when its PC is removed (harmless: another PC's first read then catches up). PM reading — confirm. | Builder additions (MP5 report), PM accepted. |
| P17 | Home head is 100 dp, not §5's 84 dp: the chip's 48 dp minimum touch target (also §5, enforced by `TouchTargetTest`) wins. design.md §5 updated. | Accessibility rule beats a visual number; both were in §5. |
| P18 | Removal banner per reason: Revoked = "<PC> removed this phone"; Unreadable = "<PC>'s pairing couldn't be read" (new string, EN+ID). A user's own Unpair shows no banner. | The old single text was false for an unreadable pairing. |
| P19 | The banner's "Pair again" opens Add a PC (the removed PC's data is already gone, Q157), not a carry-over re-pair. design.md §5 updated. | §5's "keeps its settings" cannot hold after removal. |
| P20 | New copy accepted: `pc_unpair_stays` (unpairing a non-active PC keeps the current one), `pc_unpair_log_cleared` (last PC only, P14), `pc_switch_unavailable`, `pc_switch_missing`, `pc_rename_hint_address`, `pc_row_never`. | Needed states §5 did not spell out (MP6 report). |
| P21 | An explicit "Pair again" for PC A answered by a DIFFERENT stored PC B (B's pin) is refused with "This is <B>, not <A>" (new string); A stays. A new, unknown certificate is still a re-pair of A (Q160). | MP5 review MINOR 1: today A is deleted and B gets a second row. |
| P22 | When two or more stored PCs share the offered name, the Replace dialog offers no Replace: only "Add as a separate PC" and Cancel, plus a line "Several PCs are called <name>; replace one from Settings › Connection & PCs". | MP5 review MINOR 2: a Replace aimed at one of several same-named rows can delete the wrong working pairing; Settings names each row. PM reading — confirm (narrows Q163 for this rare case). |
| P23 | MP6c design.md updates: sheet row second line wraps (max 3); Unpair text split by case (other PCs stay / last PC; revoke command hidden with no device id; scrolls; next PC shown after a progress line); Stocks offline: "Offline since" on the chip only. | MP6 review MINOR 2-5; design.md §5 updated to match the code. |

## 4. Tickets (option A)
See `docs/multi-pc/tickets.md`. Add-ons B/C (notifications from other PCs) and the self-revoke are NOT in scope (Q150, Q152).

## 5. Risks / open
- Rollback to an older app: its Unpair removes only the active PC and drops to the pair screen; other PCs stay stored but
  invisible until the new app is back (discovery §10). Acceptable for a sideloaded personal app; say so in release notes.
- Battery and radio unchanged (one link) by design (Q150); not measured.
- Red-team done (`docs/multi-pc/runs/MP-RT/red-team-report.md`): 1 BLOCKER, 8 MAJOR, 12 MINOR; all folded into the board.
  B1 PM-VERIFIED: a `Revoked` link state calls `forgetPc` -> `wipeActive()`, which removes whichever PC is active at that
  moment, no PC id (`android/app/src/main/java/io/github/justcallmesu/aristotle/AppContainer.kt:301`, `:362-375`,
  `android/app/src/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt:97-100`).
- ASSUMED: little-boy and cachyos-asus-1 have different certificate fingerprints (each install makes its own; the asus cert
  could not be read from little-boy on 2026-12-01). MP5 checks it on the real PCs.
- Rollback with app data kept is only possible with debug builds (`adb install -r -d`); release users cannot downgrade. ASSUMED
  from Android's downgrade rule; MP3 still makes migrations re-runnable (red-team M6).
