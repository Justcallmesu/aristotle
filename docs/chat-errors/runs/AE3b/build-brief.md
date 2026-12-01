# AE3b — polish the error pages per the AE3 review (minors + nits)

Inputs: `docs/chat-errors/runs/AE3/review-report.md` (5 MINOR, 6 NIT), AE3 brief/report, design notes
`docs/design/chat-errors/notes.md` (Option B) and screens `docs/design/chat-errors/shots/opt-b-*.png`. AE3 is committed (`e27c406`).
Repo `/home/justcallmesu/project/personal/Aristotle`; read `PROJECT.md`; load and follow `antislop-ui`.

## Do
1. MINOR `ui/components/LinkPath.kt:87`: stack on the EFFECTIVE text scale = system font scale × the app's own text-size
   setting (find how the app applies its Small/Default/Large setting, e.g. `TextSize` in `data/AppSettings.kt` and the theme),
   threshold stays 1.15. Pure function + table test (system 1.0/app Large, 1.1/Large, 1.2/Default, ...).
2. MINOR `ui/components/ErrorPage.kt:61-76`: spacing per the board: strip -> title 28 dp, title -> body 12, body -> cue 16,
   -> details 16; remove the `Spacer`-inside-`spacedBy` double gap. Use the app's `Spacing` tokens (add none unless missing; say so).
3. MINOR `ui/components/LinkPath.kt:124-131`: status word at the bottom of the tile, as on the board.
4. MINOR body size (PM decision): use `bodyLarge` (16/24) for the paragraph on every error page; update `docs/design.md` §5 text
   that says otherwise.
5. MINOR `ui/components/RetryCue.kt:71-76`: no end stop dot (`drawStopIndicator = {}`, as the app's other bars).
6. NITs: `remember` the page's copy/tiles so the 1 s busy tick does not rebuild them (`ui/chat/ChatScreen.kt:812`); busy tile
   name colour and not-reached status weight per the board (`LinkPath.kt:162-172`); clock icon on the retry line if the app
   already ships one (`ic_schedule`), no new dependency; ID `values-in/strings.xml:95` "Segera mencoba lagi".
7. Leave as is (board rows, not now): the snackbar over the pinned button and the list page's bottom bar (review NIT), the
   `BusyRetry.kt:110` unload-during-sleep NIT.

## Tests
Effective-scale table; existing ErrorPage/LinkPath/LoadFailedCopy tests stay green (say why any changed test still tests its title).

## Acceptance
`GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE3b/gate-self` GREEN with count; lint clean, no suppressions.
A parallel worker (AE2e) edits `data/chat/ChatFeed.kt`, `data/SessionWatcher.kt` and their tests: NOT yours; iterate with your
own test classes, report full-gate failures in their files as "not mine".

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/*`, `ui/chat/ChatScreen.kt` (LoadFailed + call site),
`ui/sessions/ConnectionPage.kt`, `android/app/src/main/res/values{,-in}/strings.xml`, tests under
`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/` for these, `docs/design.md` (§5 error pages only), report
`docs/chat-errors/runs/AE3b/build-report.md`.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (pre-edit copies in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae3b/`).
Shell: one simple command per call or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
chained `$(...)`. Kill only PIDs you started; wait on Gradle with the process tool. No installs, no adb. Do not edit skills,
memory or agent config.

## Report
Per item what changed (file:line), tests, gate line + count, not verified (device look).
