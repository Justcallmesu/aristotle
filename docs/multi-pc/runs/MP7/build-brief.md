# MP7 — multi-PC docs: spec amendments, CHANGELOG, phone QA checklist (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/spec.md` (Q148-Q164, P10-P22), `docs/multi-pc/tickets.md`
(what was built, MP0-MP6b), the build/fix reports under `docs/multi-pc/runs/MP*/` (for what the user sees), `docs/design.md` §5
(multi-PC entries), `CHANGELOG.md` (format rules at the top: `Phone:` / `Server:` prefixes; the app's What's new page is built from
the `Phone:` lines, so write them for the user, plain language, no ticket ids or class names).

## Do
1. `docs/spec.md`: amend in place, never delete history — Q25 (`docs/spec.md:92`): append "Superseded for multi-PC by
   docs/multi-pc/spec.md Q148-Q164 (2.4.0)"; the Out-of-scope line (`:38`) drops "multiple PCs (later)" with a pointer to
   docs/multi-pc/spec.md; Q60 (`:128`): "Connection & PCs" now lists the paired PCs (switch, add, rename, pair again, unpair one).
2. `CHANGELOG.md` `## [Unreleased]`: add `Phone:` bullets (Added / Changed / Fixed as in earlier releases) that describe what the
   user gets: several PCs on one phone; switch from the PC name on Home; Add a PC; rename; unpair one PC (the PC keeps the phone
   until revoked there); each PC keeps its own chats' drafts, pins, profile, Home view, Chats/Stocks mode, connection history and
   stock alerts; only the PC you are on notifies; a PC that removes this phone is dropped and the app moves to another; the
   ongoing notification names the PC; the PC's name comes from the PC. Keep the existing `Server:` bullet. One rollback note line
   (`Phone:`): going back to an older app version shows only the active PC (debug installs only).
3. New `docs/multi-pc/qa-checklist.md`: the phone + two-PC checks for the user (numbered, each with expected result), covering:
   pairing a second PC (little-boy + cachyos-asus-1), the two fingerprints differ (assumption in spec §5), switch from Home in
   Chats and Stocks mode and from an error page, drafts kept per PC, notifications only from the active PC, a stock alert raised
   on the other PC stays silent after switching back (Q156), unpair one PC (next PC named, PC keeps the phone until revoked),
   revoke on one PC while on the other (Q157 banner), rename, Replace dialog (same name + new certificate), Add a PC at 8, Large
   text, dark mode, Indonesian, TalkBack spot checks, and the old AE4 busy-chat check. Use the user's PC names and the revoke
   command `aristotle-server devices revoke <id>` (check the CLI help text in `server/` for the exact command).

## Non-goals
No code, no strings, no design.md edits. Do NOT run Gradle (another worker owns the build; the PM runs the What's new tests).

## Files you may edit
`docs/spec.md` (items in 1 only), `CHANGELOG.md` (Unreleased only), `docs/multi-pc/qa-checklist.md` (new),
`docs/multi-pc/runs/MP7/build-report.md`.

## Hard rules
Never git checkout/restore/stash/reset/commit/push. Shell: one simple command per call; no `bash -c`, heredocs, chained `$(...)`.
Do not edit skills, memory or agent config. Every claim about behaviour must match the reports/code; where unsure, read the code
and cite it in the report.

## Report
`docs/multi-pc/runs/MP7/build-report.md`: edits made, CHANGELOG bullets, each claim's source (report or file:line).
