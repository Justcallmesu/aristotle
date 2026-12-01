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

## 4. Tickets (option A)
See `docs/multi-pc/tickets.md`. Add-ons B/C (notifications from other PCs) and the self-revoke are NOT in scope (Q150, Q152).

## 5. Risks / open
- Rollback to an older app: its Unpair removes only the active PC and drops to the pair screen; other PCs stay stored but
  invisible until the new app is back (discovery §10). Acceptable for a sideloaded personal app; say so in release notes.
- Battery and radio unchanged (one link) by design (Q150); not measured.
- Plan red-team (MP-RT) pending: data migrations (drafts, connection history, stock alert slot), switch races.
