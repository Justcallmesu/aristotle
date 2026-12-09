# RD2 — fold the v3 picks into the binding `docs/design.md`

Repo: /home/justcallmesu/project/personal/Aristotle. Read: `PROJECT.md`, `docs/redesign-v3/spec.md` (Q165–Q175, the picks),
`docs/design/v3-redesign/design-notes.md` (the options; only the chosen parts go in), `docs/design.md` (binding v2 doc you edit).

## Picks (Q173–Q175)
Home **B**, Chat **B**, corners **Soft** (no pills), `BlockShape` **28 dp**, Home **floating bar on** (Chats / Stocks / Scheduled /
More as tabs; replaces Q92's title words), approval = **block docked above the composer** (Q41 order, not dismissible; clarify /
sudo / secret / on-PC prompts stay sheets), model **under the chat title**, Home order **PC block first** (with New chat), then
Live now, then History, and **"Needs your approval" on Home live rows** (data from `session.active_list`, Q175).

## Goal
`docs/design.md` describes exactly what RD3–RD5 must build, with exact values and no unchosen variants. A builder reading only
design.md must not need the notes.

## Do
- Add v3 content into the existing sections (do not append a parallel doc): §2 type slots from notes §2.2 (only rows used by Home B /
  Chat B; drop `heroTitle`, `liveCardTitle`, `promptHeadline`), §3 shapes from notes §2.1 **Soft column, BlockShape 28** (drop Pill
  and 20), §4 the spacing tokens from notes §2.3 and the `AristotleSurfaces` block / onBlock roles from notes §2 table,
  §5 components: new entries for Block, SquareIconButton, FloatingBar, LargePrimaryButton (notes §2.4), **Home (v3, Q173)** from
  notes §3 B with bar on and PC block first, **Chat (v3, Q173)** from notes §4 B, the approval dock, and the contrast pairs from
  notes §5 into §1's contrast table.
- Replace or mark superseded every v2 rule these picks change, in place: Home C layout, live cards, bottom app bar + FAB, PC chip
  placement on Home (the PC block's name button takes its job and its accessibility node; the chip stays for error pages until
  wave 2), the title words (Q92), the composer model chip, the approval sheet form (Q41 order stays), the chat top-bar subtitle
  status (moves to the status stack's first line), the notification card, cards elevation lines in §4. Write "(v3, Q17x)" on
  each changed rule. Rules for screens NOT in wave 1 (Settings, Stocks, pair, error pages, Cron, sheets) stay as they are.
- Keep notes §7 (behaviours every restyle must keep) as a §5 subsection "Behaviours kept in v3".
- §7 "Do not": keep; add the v3 rules that hold (no dividers on Home and Chat, one 48 dp primary button per screen, bar has no
  shadow). Motion untouched (Q170).
- Update the header source line (add Q165–Q175, board path).

## Do not
- Edit anything except `docs/design.md` and your report `docs/redesign-v3/runs/RD2/report.md`. No code, no other docs.
- Invent values not in the notes or the spec. If the notes are missing a value a builder needs, list it under "Gaps" in the report
  with your proposed value instead of putting it in design.md.
- Edit skills, memory or agent config; commit; push; `git checkout/restore/stash/reset`.
- Shell: one simple command per call, or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
  nested `$(...)`. Never retry a blocked command in the same form.

## Report (`docs/redesign-v3/runs/RD2/report.md`)
Sections changed (§ + one line each), every v2 rule superseded (old text → new, with Q id), gaps, and `git diff --stat`.
