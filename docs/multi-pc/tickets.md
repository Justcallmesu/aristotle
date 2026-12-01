# Multi-PC — board

Spec: `docs/multi-pc/spec.md` (decisions Q148-Q155). Discovery: `docs/multi-pc/discovery.md`. Run decisions: `docs/multi-pc/decisions.md`.
Gate: `GATE_ONLY=android|server bash docs/v1-tickets/gates.sh <run-dir>`.

| Id | Title | Depends | Side | Status |
|---|---|---|---|---|
| MP0 | Discovery (read-only, deep) | — | docs | DONE (`docs/multi-pc/discovery.md`, 191 cites) |
| MP-RT | Red-team of the plan (migrations, switch races, rollback, security) before any build | MP0, Q149-Q155 | docs | IN PROGRESS |
| MP1 | Server: optional `pc.name` (short hostname) in `/v1/me` and the pair 201 response; protocol §11.2 row; tests. No protocol bump (Q154) | MP-RT | server | TODO |
| MP2 | Android data: `CredentialStore` PC list (clear-text fields, no Keystore), `activate(pcId)`, `remove(pcId)` (entry + pointer in one commit), per-entry wipe; tests incl. kill order + rollback state | MP-RT | android | TODO |
| MP3 | Android data: per-PC drafts, connection history, stock alert cursor/seen; one-time migrations; tests (migration, rollback reads) | MP2 | android | TODO |
| MP4 | Android: forget/switch per PC in `PcRecords`/`AppContainer`; clear notifications + router + stock tray on every active-PC change; `ServerVersions.clear(pcId)`; `LinkManager` resets `found` on a new PcSession; LAN search after a switch; switch-race tests | MP2, MP3 | android | TODO (deep) |
| MP5 | Android: "Add a PC" (pair while paired, plain save); same fingerprint = re-pair of that entry carrying profile/pins/drafts (Q153) | MP4 | android | TODO |
| MP6 | Android UI: Home PC chip + switch sheet (Q149), Settings PC list (active badge, add, pair again, unpair one, rename), PC name from `/v1/me` with address fallback (Q154), EN/ID | MP4, MP5, MP1 | android | TODO |
| MP7 | Docs: Q25/Q60 amendments, CHANGELOG/What's new, release notes (rollback note), phone QA checklist | MP6 | docs | TODO |

## Log
- 2026-12-01 Board opened (Q148). MP0 done. User decisions Q149-Q155 (all recommended options). Plan red-team MP-RT dispatched.
