# Redesign v3 — board

Spec: `docs/redesign-v3/spec.md` (Q165–Q172). Binding design today: `docs/design.md` (v2).

| Id | Ticket | Depends | Status |
|---|---|---|---|
| RD1 | Design pass: options board for Home + Chat (3 compositions each, light/dark, Tweaks for Q172 conflicts), design notes mapped to Compose slots, slop score | — | DONE (845fa8f) |
| RD2 | User picks on the phone/browser; one spec row with all picks; PM folds picks into `docs/design.md` (v3 sections) | RD1 | DONE (design.md v3 + P1–P10) |
| RD3 | Foundation: theme tokens (shapes, spacing, type slots), shared block/row/bar components, design.md | RD2 | DONE (commit below; review on the commit runs in parallel with RD4/RD5) |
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
- 2026-12-09 User: Home B + Chat B, rest recommended, approval on Home (Q173–Q175). RD1 committed 845fa8f. RD2 (std, 2 min) folded
  picks into design.md; 10 gaps decided by PM as P1–P10 (spec) and applied to design.md by PM (global M3 slots unchanged, new
  `pcName`/`blockTitle` styles; bar actions are buttons, not tabs; Stocks keeps the PC chip line; New chat disabled not hidden).
- 2026-12-09 RD3 built (std, 14 min). Files inside the whitelist (tree-snapshot). PM gate GREEN (android + licences). PM mutants:
  M1 dark block surface → `surfaceContainerLow` KILLED by `blockSurfacesAreColourSchemeRolesPerMode`; M2 bar mode `Role.Tab` →
  `Role.Button` KILLED by `floatingBarModesAreTabsInOneSelectableGroupAndActionsAreButtonsOutsideIt`; both restored (sha match).
  Tests are source scans + pure-function checks (project convention: no Robolectric / compose ui-test in `android/app/build.gradle.kts`);
  adding them is a user decision (install rule), asked. Builder deviations accepted and written into design.md §5: `defaultMinSize`
  instead of `height(48)` (Q67 / `TouchTargetTest`), no `.size(40)` on `FilledIconButton` (Material default), FloatingBar two
  weighted rows with explicit roles.
