# MP6-D2 — consolidate the picked multi-PC design into docs/design.md (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. The user picked option A and the board defaults (spec
`docs/multi-pc/spec.md` Q161-Q164; also Q149-Q160). Source: `docs/design/multi-pc/notes.md` (sections "Recommendation",
"Shared rules", "The sheet", "Option A", "Screens that do not depend on the option", "Copy (EN + ID)", "Accessibility and
TalkBack", "Contrast", "Proposed edits to design.md") and the board `docs/design/multi-pc/options.html`.

## Goal
Write ONLY the chosen design into the binding `docs/design.md` (§5 Components, plus §6/§7 if an icon or a "do not" is added),
with exact values (dp, type role, colour role, icon, copy keys EN + ID, TalkBack labels) so the MP6 builder never reads the
options board. No unchosen variant (B, C) appears in design.md.

Must cover: the PC chip (every Home state incl. Stocks mode, offline notice with "Retry now", style-B error pages, Large text);
the switch sheet (rows, "last used …" line, Add a PC, "Connecting to …" after a tap); Settings › Connection & PCs list (active
badge; actions behind a tap on the row: Rename, Pair again, Unpair); Unpair-one confirm naming the next PC (Q164) and the PC
keeps the phone until revoked there (Q152); the removal banner (Q157; a second one replaces the first, Q164); the Replace dialog
with Replace / Add as a separate PC / Cancel (Q163); rename (server name as hint, ~32-char ellipsis, fingerprint suffix for
duplicate names); ongoing notification copy with the PC name (Q164); Home mode remembered per PC (Q162, behaviour note only).
Resolve the board's Indonesian "Sandingkan lagi" vs "Pasangkan lagi": read `android/app/src/main/res/values-in/strings.xml`,
pick the one the app uses most for "Pair again", and say which in the report.

In `docs/design/multi-pc/notes.md`, add one line at the top: "Picked: option A + defaults (spec Q161-Q164); binding text is in
docs/design.md §5". Change nothing else there.

## Files you may edit
`docs/design.md`, `docs/design/multi-pc/notes.md` (that one line), `docs/multi-pc/runs/MP6-D2/build-report.md`. Nothing else.
Parallel read-only reviewers run on `server/` and `android/`; do not touch them.

## Hard rules
No Gradle. Never git checkout/restore/stash/reset/commit/push. Shell: one simple command per call; no `bash -c`, heredocs,
chained `$(...)`. Do not edit skills, memory or agent config.

## Report
`docs/multi-pc/runs/MP6-D2/build-report.md`: sections added/changed in design.md, the Indonesian pick, anything in notes.md that
was ambiguous and how you resolved it (each marked "PM to confirm").
