# RD3 review (deep, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Review **commit 4dc778d** (`git show 4dc778d`), not the working tree: two builders
(RD4 in `ui/sessions/`, RD5 in `ui/chat/`) are editing the tree right now. Read: `docs/redesign-v3/runs/RD3/build-brief.md`,
`docs/redesign-v3/runs/RD3/build-report.md`, `docs/design.md` §2–§5 (v3 parts), `docs/redesign-v3/spec.md` P1, P9.

PM already did: gate GREEN; mutants M1 (dark block surface → `surfaceContainerLow`) KILLED by `V3ThemeTokensTest`, M2 (bar mode
`Role.Tab` → `Role.Button`) KILLED by `V3ComponentsTest`. Hunt elsewhere.

Check:
1. Every value vs design.md (shapes, spacing, type, surfaces). P1: no global slot changed.
2. `FloatingBar` semantics for TalkBack: tab count/position for modes only, selected state, labels; a `selectable` Box clipped around a
   `Surface` — double click targets, ripple shape, nested clickable? Touch target 48 dp.
3. `SquareIconButton` / `LargePrimaryButton`: 48 dp touch from `minimumInteractiveComponentSize`, disabled behaviour, content
   description.
4. `AristotleSurfaces` default value outside `AristotleTheme` (previews, dialogs with their own windows): does it silently fall back to
   something wrong?
5. Tests: do they guard what their titles say, or only source text that a refactor could keep while breaking behaviour? Name any
   mutant that would survive, by reading (do NOT run Gradle: two builders already use this 11 GB machine; the PM runs mutants).
6. Code shape: small functions, no duplication, comments (no narration).

READ-ONLY: no edits in the repo, no commits, do not edit skills/memory/config. Shell: one simple command per call or a script file
run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Kill only PIDs you started.
Write `docs/redesign-v3/runs/RD3/review-report.md` (that one file is allowed): verdict APPROVE / APPROVE-WITH-FINDINGS /
CHANGES-REQUIRED, findings as BLOCKER / MAJOR / MINOR / NIT with `file:line` and a concrete fix.
