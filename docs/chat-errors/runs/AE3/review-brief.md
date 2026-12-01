# AE3 review brief (deep, fresh context, READ-ONLY) — UI + copy + design doc

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md`, `docs/chat-errors/spec.md` (Q141, Q143, Q145, Q146, P1-P4),
the design notes `docs/design/chat-errors/notes.md` (Shared rules, Contrast, Option B, Strings) and the B screenshots
`docs/design/chat-errors/shots/opt-b-*.png`, then the AE3 brief and report (`docs/chat-errors/runs/AE3/build-brief.md`,
`build-report.md`). Load and apply the `antislop-ui` skill.

## Scope
AE3's delta: new `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/{ErrorPage,LinkPath,LinkTiles,RetryCue}.kt`;
edited `ui/sessions/ConnectionPage.kt`, `ui/chat/ChatScreen.kt` (LoadFailed + call site), `ui/chat/LoadFailedCopy.kt`,
`ui/chat/BusyRetry.kt` (AED2), both `strings.xml`, tests `ErrorPageTest`, `ConnectionPageSpecTest`, `LoadFailedCopyTest`,
`ChatBusyRetryTest`; `docs/design.md` (§5 Error pages, §7 exception). Another ticket (AE2d: `data/SessionWatcher.kt`,
`data/chat/ChatFeed.kt`) is uncommitted in the same tree: ignore it.

## Check
1. Fidelity to option B: per page the tiles/words/cuts match the board's `STATES` (`docs/design/chat-errors/options-src/src.html`),
   the action, pinned full-width button, the cue rules (busy countdown + bar, 4503 static line P4, others none), heading +
   liveRegion only on the title, the countdown not a live region, reduced-motion bar drop, stacking above 1.15.
2. Compose correctness: recomposition cost of a 1 s countdown, no state held in composables that should be in the ViewModel,
   insets (nav bar) for the pinned button, touch targets >= 48 dp, no hard-coded colours (only theme tokens), dark theme.
3. Copy: EN/ID strings natural and consistent ("chat" everywhere, Q146), placeholders line up with every `stringResource`
   call (crash risk), no unused keys left, P3 wording. Indonesian: formal "Anda" as the rest of the app.
4. AED2 change in `BusyRetry.kt`: retries still happen under the reattach banner at 15 s; no regression of AE2c behaviour
   (`ChatBusyRetryTest`, `ChatViewModelBusyRetryTest`).
5. `docs/design.md` §5/§7 text matches what the code does.
6. Duplication / code shape per PROJECT.md (one shared layout, pure mapping functions).
7. PM mutant M8 (busy tile state) result: `docs/chat-errors/runs/AE3/pm-gate-mut.out`.
If you can render Compose without a device (e.g. a JVM screenshot tool ALREADY in the project), do so in a scratch copy;
otherwise say the look is unverified. No installs.

## Rules
READ-ONLY; write only `docs/chat-errors/runs/AE3/review-report.md`. Experiments only in
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae3-review/`. No git checkout/restore/stash/reset/commit. Shell: one simple
command per call or a script run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started. Do not
edit skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line`, evidence, fix).
