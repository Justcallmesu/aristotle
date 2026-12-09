# RD2 report — v3 picks folded into `docs/design.md`

Only `docs/design.md` and this report were edited. No commits.

## Sections changed
- Header: source line adds v2 Q75, v3 Q165–Q175, the board and notes paths, RD3–RD5; "(v3, Q17x)" convention stated.
- §1: ten v3 contrast rows (raised block / raised-2 / primary / bar) added to the table; non-text and "avoid `tertiary` on `primaryContainer`" paragraph.
- §2: `displaySmall` 400 36/44 (−0.25), `headlineMedium` 400 28/36, `titleLarge` 400 (wordmark 600), `meterValue` 22/28 tnum; font list and the "unused" line updated. `heroTitle`, `liveCardTitle`, `promptHeadline` dropped.
- §3: Soft values with `BlockShape` 28, `LargeButtonShape` 14, `BarShape` 24, `BarItemShape` 16, `SquareIconButtonShape` 14; no Pill and no 20. Rows for live cards, notification card, `ComposerShape` and the grouped-row live block updated.
- §4: block spacing tokens, `AristotleSurfaces` block / onBlock, control sizes, elevation line.
- §5: new "Shared v3 components" (Block, SquareIconButton, FloatingBar, LargePrimaryButton); "Home (v3, Q173)"; "Chat (v3, Q173)"; Composer rewritten; "Approval dock" replaces the approval sheet; "Sheet prompts" and Clarify keep the sheet frame; "Behaviours kept in v3"; Session row, Profile chip and PC chip marked.
- §7: four v3 "Do not" lines (no dividers on Home/Chat, one 48 dp primary, bar has no shadow, no pastel blocks, motion untouched).

## v2 rules superseded (old → new)
- Home C layout, title words (Q92), Q75 bottom app bar + FAB → Home B: `displaySmall` mode name, three blocks, floating bar Chats / Stocks / Scheduled / More (v3, Q173/Q174).
- Live cards, grouped-row live block → Live now rows inside a `Block` (Q173).
- Home PC chip row (placement under `HomeModeSwitch`, 100 dp head height) → the PC block's name button, which takes over the accessibility node; the chip stays only for error pages until wave 2 (Q173).
- New chat FAB (hidden until online while connecting) → `LargePrimaryButton` in the PC block (Q173).
- Status card + limits row → meters with `meterValue` + one text row of limits (Q173).
- Session row on Home → block rows, with "Needs your approval" from `session.active_list` (Q175).
- Composer model chip → under the chat title in the top bar (Q173).
- Chat top-bar subtitle status → the first line of the status stack (Q173).
- Composer (`surfaceContainer`, `extraLarge` top corners, `ComposerShape` 24) → `Block` 28; Stop is an `errorContainer` square (Q173).
- Subagent notification card (`medium`) → a quiet line (Q173).
- Approval sheet form → approval dock above the composer, Q41 order and non-dismissibility kept; clarify / sudo / secret / on-PC stay sheets (Q173/Q174).
- Status stack's `medium` surface → `Block` (Q173).
- Elevation "composer field `surfaceContainerHigh`", "shadow on the extended FAB" → blocks, no FAB shadow, bar has no shadow (Q173).
- `SquareIconButtonShape` 12 → 14; `titleLarge` 500 → 400 (Q173).
- `display*` unused → `displaySmall` and `headlineMedium` used (Q173).

## Gaps
These values are not in the notes or spec, so I did not put them in design.md. Proposals:
1. **`headlineMedium` 400 and `titleLarge` 400 are global slots.** The v2 Settings large title (500) and the profile sheet title change with them, though Settings is not in wave 1. Proposal: apply the 400 weight only through a Home/Chat `copy()`, or accept it and let wave 2 restyle them.
2. **Waiting chip radius**: the notes' Soft column gives chips 10 dp but `shapes.small` is 12. design.md says the waiting chip is 10 dp and the PC chip stays 12. Proposal: confirm.
3. **Stocks mode with the bar on**: the notes don't say whether the PC block shows, nor what sits under the bar on Stocks. Proposal: Stocks keeps its v2 content with the same bar-clearing bottom padding, and the offline "Offline since" stays on its market line.
4. **Where the offline icon swap goes** now that there is no chip. Proposal: a leading 18 dp `ic_cloud_off` before the status line under the PC name.
5. **Live row and History row heights**: only "52 dp time column" is given. Proposal: live row min 56 dp, history row 56 dp, as v2's list row.
6. **Session row (72 dp) pages outside Home** (Running page, search results): left on v2 rules. Proposal: the Running page follows Live now rows in wave 2.
7. **New chat while connecting/offline**: v2 hid the FAB until online. design.md hides the PC block's button; proposal: disable it at 38 % instead, so the block doesn't jump.
8. **Sheet prompts' countdown**: v2's clarify sheet text never listed one. The "Sheet prompts" paragraph keeps the v2 frame, and its countdown line is my carry-over from the approval sheet. Check.
9. **Bar tab semantics**: Scheduled and More are actions, not selection. They are marked `Role.Tab` in the same `selectableGroup`, as the notes say. Proposal: confirm TalkBack reads this acceptably.
10. **When the `session.active_list` fetch fails**: not specified. Proposal: show Running only, and keep the list.

## git diff --stat (before this report was written)
```
docs/design.md | 190 ++++++++++++++++++++++++++++++++++++++++++++++-----------
1 file changed, 154 insertions(+), 36 deletions(-)
```
(The diff was taken before one one-word wording fix to the PC block line, so the final count may differ by a line.)
