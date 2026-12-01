# AE2d — a watcher refusal must not drop a confirmed subscription (AE2c review MINOR-1 + NIT-1)

Inputs: `docs/chat-errors/runs/AE2c/review-report.md` (MINOR-1, NIT-1; the reviewer's probes in
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2c-review/`, read-only). Repo `/home/justcallmesu/project/personal/Aristotle`;
read `PROJECT.md`. AE2..AE2c are committed (`3e7f689`).

## Problem
`android/app/src/main/java/io/github/justcallmesu/aristotle/data/SessionWatcher.kt:198-202` releases the shared claim when ITS
`session.resume` is refused; `data/ResumedSessions.kt:31-35` `release` also drops the recorded subscription id. When the chat's
own resume already succeeded (subscription confirmed), the chat stays live but sudo/secret requests for it are hidden
(`ResumedSessions.requestFor`) and no notification is posted until the next watcher pass or resume. Prompts the user must
answer go missing: fix it now.

## Fix
1. The watcher does not release when `ResumedSessions.isSubscribed(generation, id, profile)` is true (Hermes confirmed a
   subscription for that session on that socket). Keep the watcher's other behaviour.
2. NIT-1: in `data/chat/ChatFeed.kt` (around `:138-140`, `:163`), when the shortcut is taken on the call's OWN fresh claim, do not
   release it in `finally` (`ownClaim = false` in the shortcut branch).
3. Tests (RED first in a scratch COPY of `android/`): (a) chat resume confirmed, then the watcher's resume refused ->
   `requestFor` still true and the subscription id kept; (b) watcher refusal with NO confirmed subscription still releases (today's
   behaviour); (c) NIT-1: shortcut on own fresh claim keeps the claim and the id.

## Acceptance
`GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2d/gate-self` GREEN with count; RED evidence; lint clean.
A parallel worker (AE3) edits `ui/chat/ChatScreen.kt`, `ui/sessions/`, `ui/components/`, strings and `docs/design.md`: NOT yours.
Run only your own test classes while iterating (`--tests '*SessionWatcher*' --tests '*ChatFeed*' --tests '*ResumedSessions*'`);
if the full gate fails in AE3's files, report it as "not mine".

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/data/SessionWatcher.kt`, `.../data/chat/ChatFeed.kt`,
`.../data/ResumedSessions.kt` (only if a tiny helper is needed), their tests under `android/app/src/test/...`, report
`docs/chat-errors/runs/AE2d/build-report.md`.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (pre-edit copies in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2d/`).
Shell: one simple command per call or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
chained `$(...)`. Kill only PIDs you started; wait on Gradle with the process tool. No installs, no adb. Do not edit skills,
memory or agent config.

## Report
Change per item (file:line), tests + RED evidence, gate line + count, not verified.
