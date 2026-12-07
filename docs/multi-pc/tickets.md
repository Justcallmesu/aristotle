# Multi-PC — board

Spec: `docs/multi-pc/spec.md` (decisions Q148-Q160). Discovery: `docs/multi-pc/discovery.md`. Red-team:
`docs/multi-pc/runs/MP-RT/red-team-report.md` (B1, M1-M8, m1-m12). Run decisions: `docs/multi-pc/decisions.md`.
Gate: `GATE_ONLY=android|server bash docs/v1-tickets/gates.sh <run-dir>`.

| Id | Title | Depends | Side | Status |
|---|---|---|---|---|
| MP0 | Discovery (read-only, deep) | — | docs | DONE |
| MP-RT | Red-team of the plan | MP0 | docs | DONE (1 BLOCKER, 8 MAJOR, 12 MINOR; user D1-D6 -> Q156-Q160) |
| MP1 | Server: optional `pc.name` (short hostname, sanitised: length cap, no control chars) in `/v1/me` and the pair 201 response; protocol §11.2 row; tests. No protocol bump (Q154) | — | server | DONE (+MP1f; review APPROVE) |
| MP2 | Android data: `CredentialStore` PC list (clear-text fields, no Keystore), `activate(pcId)`, `remove(pcId)` (entry + pointer in one commit), per-entry wipe, `lastUsed` per entry (Q159); tests incl. kill order + empty pointer with entries | — | android | DONE (+MP2f; deep review APPROVE) |
| MP2b | Android: the link says which PC it belongs to (B1): pcId on `LinkState`, connection events, found addresses and `Revoked`; revoke/forget remove THAT pcId only; consumers (stock poll, updater, terminal, ongoing notification) ignore state for a PC that is not active | MP2 | android | DONE 2119b86 (review APPROVE, 4 MINOR -> MP4) |
| MP3 | Android data: per-PC drafts (new key prefix, migrated before first read, no overwrite of newer text), connection history (pcId written on disk once), stock alert cursor/seen per PC; migrations idempotent and re-run each start (M6); orphan cleanup for removed PCs; tests (migration twice, kill mid-migration, rollback reads) | MP2b | android | DONE 84fe6a9 + MP3b (re-pair carries drafts + history; gate GREEN, M23 KILLED) |
| MP4 | Android: switch / forget per PC. Separate "switched to" from "forget" (M2); on every active-PC change clear notifications + router + stock tray (Q158) and mark the new PC's alert backlog seen (Q156, M3); watcher keyed by PC + generation + profile (M1); LAN finds tagged by PC, searches cancelled on switch, one search after a switch (M4); all four forget paths (revoke, unreadable, Home Pair again, Keystore page) per Q157/Q160 with Home banner (M5); last-used PC at start (Q159); `ServerVersions.clear(pcId)`; notification taps for a non-active PC open Home; race tests (M1, M2, M4) | MP2b, MP3 | android | DONE 8278c94 (review APPROVE, 4 MINOR -> MP5 Part A) |
| MP5 | Android: "Add a PC" (pair while paired); same fingerprint = re-pair that row; same name + new cert asks "Replace <name>?" (Q160); carry profile/pins/drafts/views/history to the new pcId: copy, then save, then delete; cancel deletes the copies (M7) | MP4 | android | DONE c41bb39 (review APPROVE incl. MP3b; MINOR 1-3 -> MP6b) |
| MP6-D | Design pass: where the PC name sits on Home in every state (Chats/Stocks mode, status card, offline), the switch sheet, the Settings PC list, the banner (M8). Options board for the user | — | design | DONE — user picked A + defaults (Q161-Q164) |
| MP6-D2 | Consolidate option A + defaults into binding `docs/design.md` §5 | MP6-D | docs | DONE (PM-confirm items decided as spec P10-P13; commits with MP1/MP2) |
| MP6 | Android UI per MP6-D: Home PC chip + switch sheet (Q149), Settings PC list (active badge, add, pair again, unpair one, rename stored apart from the server name), PC name from `/v1/me` with address fallback (Q154), ongoing notification names the PC (M8), EN/ID | MP6-D2, MP4, MP5, MP1 | android | DONE 0a52199 + MP6b 4421565 + MP6c 45e2a4d + MPF (final review APPROVE) |
| MP7 | Docs: Q25/Q60 amendments, CHANGELOG/What's new, release notes (rollback note), phone QA checklist (switch, unpair one, revoke with 2 PCs, fingerprints differ) | MP6 | docs | DONE (with MP6b commit) |

Order: MP1, MP2 and MP6-D in parallel -> MP2b -> MP3 -> MP4 -> MP5 -> MP6 -> MP7.
Red-team MINORs (m1-m12) go into the brief of the ticket that touches their code, as acceptance items.

## Log
- 2026-12-01 Board opened (Q148). MP0 done. Decisions Q149-Q155.
- 2026-12-01 MP-RT done; B1 PM-verified (`AppContainer.kt:301`, `:362-375`; `CredentialStore.kt:97-100`); decisions Q156-Q160;
  MP2b and MP6-D added; MP3/MP4/MP5 acceptance from M1-M8. Waiting for the user's go to build.
- 2026-12-01 User "sure" = go for MP1, MP2, MP6-D in parallel. Briefs in `runs/MP1|MP2|MP6-D/build-brief.md`; tree snapshot
  `runs/pre-wave1.txt`. PM technical calls in the briefs: MP1 names the pair 201 reply too (red-team m1); MP2 stores last-used as
  a separate `used.<pcId>` key so an older app's codec never meets an unknown field; empty-pointer pick lives in MP2's `load()`.
- MP1 built (std): `pc.name` in `/v1/me` + pair 201, `CleanPCName`; old-phone decoders ignore unknown keys
  (`ServerClient.kt:188`, `:196`; `RpcFrames.kt:18-19`, builder cites). MP2 built (std): `pcs`, `activate`, `remove`, `used.`
  keys, collision refusal; builder STOPPED on 3 `PcRecordsOrderTest` literals (exact key set of the one commit). PM call: add
  the `used.` keys to those literals (same single commit, kill-safe; a second commit would break TS1b) — PM edited
  `PcRecordsOrderTest.kt:69,76,77,95`. MP6-D board built (A recommended).
- PM gate wave1 (both sides) GREEN: go 924/0, android PASS, scripts PASS. Mutants M11-M14 KILLED (named tests), restored.
  Reviews dispatched: MP1 std, MP2 deep. Design picks put to the user timed out (away 60 min): OPEN, not assumed.
- 2026-12-06 User picks Q161-Q164 (recommended). MP6-D2 done; PM P10-P13. Reviews: MP1 APPROVE (3 MINOR, 2 NIT), MP2 APPROVE
  (6 MINOR, 3 NIT). PM verified MP2 MINOR-1 (`CredentialStore.kt:105-108`: collision check skipped whenever `replacing` is set).
  Own-file minors -> MP1f (Zl/Zp, `pcNameOf` test, protocol wording) and MP2f (MINOR-1, -4, -6) dispatched in parallel;
  the rest go to later briefs (deferred table). Commit after both fixes gate + mutants.

## Waiting for the user (batched while he is away; nothing blocks on these)
| Id | What | Since |
|---|---|---|
| U-AE4 | Chat-errors AE4 on the phone with 2.3.0 (busy chat on asus shows the busy page and opens by itself) | 2026-12-01 |
| U-REL | 2.4.0 released + installed on little-boy; asus broken (skipped, user 2026-12-07); phone: sideload the APK | 2026-12-07 |
| U-P | PM readings to confirm: P14 (debug log kept when one of several PCs is removed), P16 (refusal text), P22 (two same-named PCs: no Replace in the dialog; replace from Settings) | 2026-12-07 |

## Deferred review findings
| Id | Finding | Target | Status |
|---|---|---|---|
| MPD1 | MP2 MINOR-2: `save` returns false for both a refused collision and a cancel; the pair form stays busy with no message (`PairViewModel.kt:270-281`). Needs a result type. | MP5 | TODO |
| MPD2 | MP2 MINOR-3: `load()` returns Boolean; nothing exposes the active pcId or which PC was removed/switched to (Q157 banner, Keystore page, MP6 active badge). Also NIT-2: don't leave a "pair again" notice set after a fallback switch. | MP4 | TODO |
| MPD3 | MP2 MINOR-5: `used.<id>` keys orphaned by v2.3.0 Unpair/re-pair/D28 wipe after a rollback. | MP3 orphan sweep | TODO |
| MPD4 | MP1 MINOR: `pc.name` may differ from the mDNS instance name (cut ~36 runes, "PC" fallback); MP5 must not compare them literally. | MP5 | TODO |
| MPD5 | MP2b leftovers: a `Revoked(A)` overwritten by a switch before AppContainer sees it leaves A stored with a dead token (missed, never misapplied); `BackgroundPolicy.keepRunning` stops on ANY `Revoked`; `SessionsViewModel` address/list not filtered by PC; `PcStatusPollerTest.nothingIsReadUntilBothHold` failed once in the builder's run (PM 0/10). | MP4 (flake: watch) | IN MP4 |
| MPD6 | MP2b review (APPROVE, 4 MINOR, 4 NIT): revoke wiring untested (move to a class); 5 stocks VMs lack a wrong-PC test; Settings Unpair wipes the ACTIVE PC (`PcRecords.kt:33`, 5th forget path); ongoing notification label; NIT 5 address-refresh job outside the session records `Saved` without pcId; NIT 6 `forPaired` settle untested; NIT 8 terminal after switch. Reviewer: deliver revokes as a non-conflated event. | MP4 | IN MP4 (NIT 5-7 watch) |
| MPD7 | MP3 consequence: a re-pair to a new pcId no longer keeps the old PC's drafts (they are swept at the next start) until MP5's carry-over. Do NOT release between MP3 and MP5. | MP5 | SUPERSEDED by MP3 review MAJOR-1 (PM-verified, drafts vanish at once) -> MP3b fix round now |
| MPD8 | MP3 review MINOR-2: Keystore-page "Pair again" (pairing wiped first, old pcId unknown at pairing) still loses that PC's drafts. NIT-3: `PcForget.active()` with Keystore unavailable leaves history to the sweep. NIT-5: `ChatDrafts.clear(durable)` writes under the lock. | MP5 | DONE in MP5 item 7 (NIT-3/5 watch) |
| MPD9 | Final review leftovers: P21 with two rows sharing one pin (copied state dir) refuses A-from-A (nothing written); `UnpairRules.next` treats an unknown next PC as last; TalkBack reads two lines with the cut name; nameless PC on Tailscale announced by its LAN host; P22 dialog repeats "Several PCs are called …" in title and body; MP6 NIT 15 (PC objects rebuilt each recomposition), NIT 17 (source-text tests, no Compose harness); MP2b NIT 5-7. | after 2.4.0 sweep | TODO |
- 2026-12-06 MP1f + MP2f built; PM final-tree gate + M15/M16 then commit (script runs/wave1/pm-gate-commit-multipc-wave1b.sh). Next: MP2b, waiting for the user go.
- 2026-12-07 "do all" (user asleep). MP2b 2119b86 (review APPROVE), MP3 84fe6a9 (review CHANGES-REQUIRED MAJOR-1 drafts lost on
  re-pair, PM-verified) -> MP3b b0adce0 (gate GREEN, M23 KILLED; committed without its own review: MP5's review re-checks the
  b0adce0 diff), MP4 8278c94 (review APPROVE, 4 MINOR -> MP5 Part A). MP5 building; MP6 brief written.

## RESUME POINT (2026-12-07 05:45)
1. All multi-PC tickets DONE and pushed (MP1-MP7 + fix rounds MP1f, MP2f, MP3b, MP6b, MP6c, MPF; last 570a8f3). Final batch review APPROVE.
2. Nothing is released: 2.4.0 needs the user (U-REL: version, install on little-boy + cachyos-asus-1). Run docs/multi-pc/qa-checklist.md on the phone after install.
3. Open for the user: U-AE4 (2.3.0 busy-chat check, can be folded into the 2.4.0 QA), U-P (P14, P16, P22 PM readings).
4. Deferred: MPD9 (after-2.4.0 sweep).
- 2026-12-07 Released 2.4.0 (b10a6f4, tag v2.4.0 local). Installed on little-boy (server 2.4.0, Hermes reachable, tray). NOT installed on cachyos-asus-1: offline 3 days on Tailscale and LAN (ssh timeout). Resume: when asus is online run scratch install-asus-2.4.0.sh (or recreate from install-asus-2.3.0 pattern); phone updates from asus or by sideloading dist/aristotle-2.4.0/aristotle-2.4.0.apk.
