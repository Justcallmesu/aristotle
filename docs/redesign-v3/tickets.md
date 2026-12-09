# Redesign v3 — board

Spec: `docs/redesign-v3/spec.md` (Q165–Q172). Binding design today: `docs/design.md` (v2).

| Id | Ticket | Depends | Status |
|---|---|---|---|
| RD1 | Design pass: options board for Home + Chat (3 compositions each, light/dark, Tweaks for Q172 conflicts), design notes mapped to Compose slots, slop score | — | DONE (uncommitted) |
| RD2 | User picks on the phone/browser; one spec row with all picks; PM folds picks into `docs/design.md` (v3 sections) | RD1 | BUILDING (picks Q173–Q175 recorded; design.md fold dispatched, std) |
| RD3 | Foundation: theme tokens (shapes, spacing, type slots), shared block/row/bar components, design.md | RD2 | TODO |
| RD4 | Home restyle | RD3 | TODO |
| RD5 | Chat restyle (transcript, steps line, composer, top bar, status stack) | RD3 | TODO |
| RD6 | On-device screenshots vs board, polish round | RD4, RD5 | TODO |
| — | Wave 2 (Settings, sheets, Stocks, pair, error pages, Cron): planned after RD6 | RD6 | LATER |
| — | Wave 3 animation (Q170): own design pass | wave 2 | LATER |

## Log
- 2026-12-08 Spec Q165–Q172 recorded; RD1 dispatched (deep, read-only on code, writes only `docs/design/v3-redesign/`).
- 2026-12-08 RD1 done (30 min). PM check: board opens, all 32 frames render. Worker's `shots/` had 3 blank PNGs and at least one
  mislabeled file (`chat-b-approval-dark` was a light frame without the approval block), despite "looked at all 32": PM regenerated all
  32 from the board at 2x + 3 `compare-*.png` sheets. VERIFIED the data gap: Home's session list has no approval state
  (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/SessionsScreen.kt:638`). PM view: Home B / Chat B are the
  real changes; Home A and Chat A are close to today. Waiting for the user's picks (9 open choices in `runs/RD1/report.md`).
