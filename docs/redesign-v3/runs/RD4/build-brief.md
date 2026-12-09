# RD4 — Home restyle (v3, option B)

Read `docs/redesign-v3/runs/common-rd4-rd5.md` first (shared rules, file ownership, test rules). Then design.md §5
"Home (v3, Q173)", "Floating bar (on)", "Data (v3, Q175)", "Stocks mode (P3)", "PC chip" (its rules now apply to the PC name button),
"Session row", "Profile chip", §5 "Behaviours kept in v3", and §3/§4 tokens. Spec rows Q173–Q175, P3–P7, P9, P10.

## Goal
Home in Chats mode = head (`displaySmall` title, search `SquareIconButton`, avatar) + three `Block`s (PC block with New chat →
Live now → History) + `FloatingBar` (modes Chats/Stocks, actions Scheduled/More). Stocks mode keeps its v2 content with the bar
and the PC chip line (P3). Live rows show "Needs your approval" from `session.active_list` (Q175, P10).

## Files you may edit / create
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/*` (SessionsScreen.kt, PcStatusCard.kt, PlanLimitsRow.kt,
HomeModeSwitch.kt, HistoryView*.kt, SessionRows.kt, SessionsViewModel.kt, ProfileAvatar.kt, …), `ui/pcs/HomePcs.kt` and
`ui/pcs/PcChip.kt` only if the PC name button needs a shared piece from them (keep `PcChip` working for the error pages and Stocks),
new files under `ui/sessions/`, `data/` only for a small Home approval read (pattern: `data/RunningWork.kt` `activeList` +
`ui/running/RunningViewModel.kt`), tests under `android/app/src/test/.../ui/sessions/`, `.../ui/pcs/`, `.../data/`.
Report: `docs/redesign-v3/runs/RD4/build-report.md`.

## Data (Q175, P10)
Home reads `session.active_list` for the **current profile** together with each session-list load/refresh (not a new poll loop; reuse
the list's refresh triggers), maps session id → waiting. A failed read = no approval lines, list unaffected, no error UI, retried on
the next refresh. While offline nothing is read. Put the merge (list + active_list → row status: approval > running > messages) in a
pure function with tests, including: waiting + running → approval; active_list failed → running only; id present in active_list but
not in the list → ignored.

## Acceptance
1. Chats mode composition per design.md (order, `Block` / `BlockShape`, gaps 6, gutter 8, padding 20, no `HorizontalDivider` on Home,
   bottom padding `Sizes.barClearance`). Source-scan test for the structural rules.
2. PC name button carries the PC chip's accessibility contract unchanged (one node, `Role.Button`, `pc_switch_description`,
   `onClickLabel`, `clearAndSetSemantics`), opens the Switch PC sheet; offline icon swap + "Offline since" (P4), never red.
3. New chat = `LargePrimaryButton`, disabled (not hidden) while connecting/offline (P7); same action as today's FAB.
4. Bar: modes Chats/Stocks (switch mode exactly as `HomeModeSwitch` does today, remembered per PC, Q162), actions Scheduled (opens
   Cron as today) and More (opens today's menu). The Q92 title words go when the bar shows; head title = current mode name.
5. Stocks mode: bar with Stocks selected, head `displaySmall` "Stocks" + v2 PC chip line; content unchanged.
6. Live now rows: status line rule from the pure function; "See all" opens the Running page; no step number on Home.
7. History block: Pinned/Today/Yesterday/Earlier labels, rows min 56 dp, time column 52 dp; long-press actions, paging at the end,
   pull-to-refresh, search mode replacing the head, error pages keeping the head — all as today.
8. Deleted per design.md: `BottomAppBar` + FAB on Home, live cards, PC status card's old outer card, limits bar row (now a text row,
   ≥ 90 % in `error`), Home `HomeModeSwitch` title words when the bar shows. Remove code that becomes unused; no dead code.
9. Text size 1.15 / font scale 1.3: limits row wraps by group; nothing clips (state how you checked).

## Stop and ask (in the report) if
- the session list and active_list keys cannot be matched exactly (different id fields);
- keeping a behaviour from "Behaviours kept in v3" requires a visible change design.md does not describe.
