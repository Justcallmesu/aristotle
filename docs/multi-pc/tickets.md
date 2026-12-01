# Multi-PC — board

Spec: `docs/multi-pc/spec.md` (decisions Q148-Q160). Discovery: `docs/multi-pc/discovery.md`. Red-team:
`docs/multi-pc/runs/MP-RT/red-team-report.md` (B1, M1-M8, m1-m12). Run decisions: `docs/multi-pc/decisions.md`.
Gate: `GATE_ONLY=android|server bash docs/v1-tickets/gates.sh <run-dir>`.

| Id | Title | Depends | Side | Status |
|---|---|---|---|---|
| MP0 | Discovery (read-only, deep) | — | docs | DONE |
| MP-RT | Red-team of the plan | MP0 | docs | DONE (1 BLOCKER, 8 MAJOR, 12 MINOR; user D1-D6 -> Q156-Q160) |
| MP1 | Server: optional `pc.name` (short hostname, sanitised: length cap, no control chars) in `/v1/me` and the pair 201 response; protocol §11.2 row; tests. No protocol bump (Q154) | — | server | TODO |
| MP2 | Android data: `CredentialStore` PC list (clear-text fields, no Keystore), `activate(pcId)`, `remove(pcId)` (entry + pointer in one commit), per-entry wipe, `lastUsed` per entry (Q159); tests incl. kill order + empty pointer with entries | — | android | TODO |
| MP2b | Android: the link says which PC it belongs to (B1): pcId on `LinkState`, connection events, found addresses and `Revoked`; revoke/forget remove THAT pcId only; consumers (stock poll, updater, terminal, ongoing notification) ignore state for a PC that is not active | MP2 | android | TODO (deep) |
| MP3 | Android data: per-PC drafts (new key prefix, migrated before first read, no overwrite of newer text), connection history (pcId written on disk once), stock alert cursor/seen per PC; migrations idempotent and re-run each start (M6); orphan cleanup for removed PCs; tests (migration twice, kill mid-migration, rollback reads) | MP2b | android | TODO |
| MP4 | Android: switch / forget per PC. Separate "switched to" from "forget" (M2); on every active-PC change clear notifications + router + stock tray (Q158) and mark the new PC's alert backlog seen (Q156, M3); watcher keyed by PC + generation + profile (M1); LAN finds tagged by PC, searches cancelled on switch, one search after a switch (M4); all four forget paths (revoke, unreadable, Home Pair again, Keystore page) per Q157/Q160 with Home banner (M5); last-used PC at start (Q159); `ServerVersions.clear(pcId)`; notification taps for a non-active PC open Home; race tests (M1, M2, M4) | MP2b, MP3 | android | TODO (deep) |
| MP5 | Android: "Add a PC" (pair while paired); same fingerprint = re-pair that row; same name + new cert asks "Replace <name>?" (Q160); carry profile/pins/drafts/views/history to the new pcId: copy, then save, then delete; cancel deletes the copies (M7) | MP4 | android | TODO |
| MP6-D | Design pass: where the PC name sits on Home in every state (Chats/Stocks mode, status card, offline), the switch sheet, the Settings PC list, the banner (M8). Options board for the user | — | design | TODO |
| MP6 | Android UI per MP6-D: Home PC chip + switch sheet (Q149), Settings PC list (active badge, add, pair again, unpair one, rename stored apart from the server name), PC name from `/v1/me` with address fallback (Q154), ongoing notification names the PC (M8), EN/ID | MP6-D, MP4, MP5, MP1 | android | TODO |
| MP7 | Docs: Q25/Q60 amendments, CHANGELOG/What's new, release notes (rollback note), phone QA checklist (switch, unpair one, revoke with 2 PCs, fingerprints differ) | MP6 | docs | TODO |

Order: MP1, MP2 and MP6-D in parallel -> MP2b -> MP3 -> MP4 -> MP5 -> MP6 -> MP7.
Red-team MINORs (m1-m12) go into the brief of the ticket that touches their code, as acceptance items.

## Log
- 2026-12-01 Board opened (Q148). MP0 done. Decisions Q149-Q155.
- 2026-12-01 MP-RT done; B1 PM-verified (`AppContainer.kt:301`, `:362-375`; `CredentialStore.kt:97-100`); decisions Q156-Q160;
  MP2b and MP6-D added; MP3/MP4/MP5 acceptance from M1-M8. Waiting for the user's go to build.
