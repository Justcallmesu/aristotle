# AE3b review brief (fresh context, READ-ONLY) — polish round

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/chat-errors/runs/AE3/review-report.md` (the findings),
`docs/chat-errors/runs/AE3b/build-brief.md` + `build-report.md`, design notes `docs/design/chat-errors/notes.md` (Option B) and
screens `docs/design/chat-errors/shots/opt-b-*.png`. Load `antislop-ui`.

## Scope
Uncommitted delta in `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/{LinkPath,ErrorPage,RetryCue}.kt`,
`ui/chat/ChatScreen.kt`, `ui/sessions/ConnectionPage.kt`, `res/values-in/strings.xml`, `ErrorPageTest.kt`, `docs/design.md` §5.
`git diff -- <those>`. AE2d/AE2e (`data/` files) are uncommitted in the same tree: ignore them.

## Check
1. Each review item is really closed (effective scale = system × app text size: is reading the app factor from
   `MaterialTheme.typography.labelMedium.fontSize / 12` correct for every app text-size setting? check the theme code);
   spacing values; status word at the bottom; `bodyLarge`; no end dot; `remember` keys correct (stale copy when the cause or
   countdown changes?); clock icon; ID string.
2. No regression in the AE3 behaviour (cue rules, semantics, pinned action, one shared layout).
3. `docs/design.md` §5 matches the code. PM mutant M10 result: `docs/chat-errors/runs/AE3b/pm-gate-mut.out`.

## Rules
READ-ONLY; write only `docs/chat-errors/runs/AE3b/review-report.md`. Experiments only in
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae3b-review/`. No git checkout/restore/stash/reset/commit. Shell: one simple
command per call or a script run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started; one Gradle
run at a time. Do not edit skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line`, evidence, fix).
