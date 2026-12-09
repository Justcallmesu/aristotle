# Common rules for RD4 + RD5 (two builders run in parallel in one tree)

Repo /home/justcallmesu/project/personal/Aristotle, Android app in `android/` (Kotlin, Jetpack Compose M3). Base commit `4dc778d`
(RD3 foundation: `ui/theme/Shape.kt`, `Spacing.kt`, `Type.kt`, `Surfaces.kt`, `ui/components/Block.kt`, `SquareIconButton.kt`,
`FloatingBar.kt`, `LargePrimaryButton.kt`). Read first: `PROJECT.md`, `docs/redesign-v3/spec.md` (Q165–Q175, P1–P10),
`docs/design.md` (binding; copy values from it, never from a brief or the board). The board `docs/design/v3-redesign/mockups.html`
and `docs/design/v3-redesign/shots/` show the picked look (option **B**); design.md wins where they differ.

- **Parallel worker**: RD4 owns `ui/sessions/`, `ui/pcs/`, `ui/running/` read-only use, `data/` additions for Home; RD5 owns `ui/chat/`.
  Never edit the other's files. A failure in the other's paths is "not mine": report it, do not fix it.
- **Shared files you must NOT edit**: `res/values*/strings.xml`, `ui/theme/*`, `ui/components/*` (RD3, reviewed separately),
  `docs/*`. design.md notes say the v3 screens reuse existing string keys; if you truly need a new string, stop that part and list
  key + EN + ID text in the report. If a shared component needs a change, list it in the report instead.
- **Behaviour is the highest stake**: design.md §5 "Behaviours kept in v3" must all still hold. You restyle and move; you do not change
  what any button does, when it is enabled, or what is sent to the server.
- **Existing tests**: a test that pins a v2 *layout* design.md v3 now supersedes (e.g. a source scan for `BottomAppBar`, the model chip
  in the composer) may be updated or removed: list each one in the report as old assertion → new assertion with the design.md line.
  A test that pins *behaviour* must not change; if one fails, stop and report.
- **Tests**: project convention is JVM unit tests (source scans + pure functions; no Robolectric). Put decision logic (which status line
  a row shows, whether a dock shows, which items the bar gets) in small pure functions and test those; scan sources for the structural
  rules. Show each new test RED first in a scratch copy of `android/` (copy the dir, put the old file back there with
  `git show 4dc778d:<path> > <scratch path>`), never by git in the shared tree, and never by swapping files in the shared tree.
- **Gradle**: two builders share the tree. Run only your own test classes while iterating (`./gradlew --no-daemon --offline
  testDebugUnitTest --tests '<your pkg>.*'`), and `lintDebug assembleDebug` once at the end. The PM runs the full gate.
  Wait on Gradle with the process tool's wait, never a long `sleep`. Lint clean on every new file, tests included; no suppressions.
- Snapshot your files before editing: copy every file you will edit into `docs/redesign-v3/runs/<ticket>/pre/` (same relative
  paths), and at the end write `docs/redesign-v3/runs/<ticket>/<ticket>.diff` (diff of pre/ vs tree, your files only).
- Never `git checkout/restore/stash/reset`, never commit or push. Never broad `pkill`/`killall`/`pkill -f`; kill only PIDs you
  started. No installs, no SDK downloads.
- Shell: one simple command per call, or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
  nested `$(...)`. Never retry a blocked command in the same form.
- Do not edit skills, memory or agent config; put tips in the report.
- Comments: load the `antislop-code` skill; no narration comments.
