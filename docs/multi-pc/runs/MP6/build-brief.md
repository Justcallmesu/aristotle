# MP6 — multi-PC screens (std; UI review after)

Repo `/home/justcallmesu/project/personal/Aristotle`. BINDING: `docs/design.md` §5 entries "PC chip", "Switch sheet",
"Settings › Connection & PCs", "Unpair one PC", "Replace dialog" (if MP5 already drew it, check it against §5), "Rename PC",
"Ongoing notification", Banners "PC removed this phone", the Error-pages note on the Home head, §6 icon `ic_computer`. Spec
`docs/multi-pc/spec.md` Q149-Q164, P10-P15. Do NOT read the options board for values (`docs/design/multi-pc/` is history; §5 wins).
APIs you call (read their reports): MP4 `docs/multi-pc/runs/MP4/build-report.md` (`container.pcSwitcher`: `pcs`, `activePcId`,
`switchTo`, `remove`, `nextAfterRemoving`, `removed`/`removedShown`, `pairScreen`, `pairAgain`, `repairRequest`;
`container.pcNames` with `rename`; `container.homeModes`), MP5 `docs/multi-pc/runs/MP5/build-report.md` (Add a PC entry point,
Replace dialog, save result). Code root `android/app/src/main/java/io/github/justcallmesu/aristotle/` (`ui/sessions/` Home head,
`ui/settings/`, `ui/AristotleApp.kt`).
MP5 final entry points (from its report): `AppContainer.addPc(): AddPcResult` (`Started` / `LimitReached` -> show
`R.string.pc_limit_reached`); `MAX_PCS = 8` (`data/StoredPc.kt`); `PcSwitcher.nextAfterRemoving(pcId)` is now `suspend` (call it
from a coroutine before showing the Unpair confirm); `pairAgain(pcId)` works on the ACTIVE PC only, so a non-active Settings
row's "Pair again" switches to that PC first, then calls `pairAgain`.
Load the `antislop-ui` and `frontend-ui-layout-bugs` skills (skill_view) and follow them.

## Build (all from §5; one shared composable per element, no duplicated layout)
1. `PcChip` under `HomeModeSwitch` on EVERY Home page: Chats, Stocks, offline notice ("Retry now" moves into the offline notice
   per §5), style-B error pages (the Home head stays). Shows the PC name (user rename > server name > address; P13 "Connecting…"
   while switching), caret, opens the Switch sheet. Shown even with one PC (Q164).
2. Switch sheet: rows per PC (name, "last used …" line from `lastUsed`, active marked), tap = `switchTo` (one tap, Q149), result
   handling for Unavailable/Unreadable/Missing per §5; "Add a PC" at the bottom (MP5 entry point; cap message from MP5).
3. Settings › "Connection & PCs": PCs list (active badge; tap a row -> its actions: Rename, Pair again, Unpair; Q164), Add a PC.
   Existing connection rows (addresses, history) stay below for the ACTIVE PC; history shows that PC's lines (MP3 `entries(pcId)`).
4. Unpair-one confirm naming the next PC (`nextAfterRemoving`, Q164) and the "PC keeps this phone until revoked there" line
   (Q152); the text must not promise the debug log is cleared when another PC stays (P14).
5. Removal banner (Q157; replaces a previous one, Q164) under the Home head; Pair again + dismiss (`removedShown`).
6. Rename dialog (§5: 32 max, counter, server name hint, empty = server name); stored via `pcNames.rename` (never overwritten by
   the server, m3). Duplicate names in the sheet/list get the short fingerprint suffix (§5).
7. Indonesian: P10 — rename `settings_repair`, `repair_title`, `update_failed_certificate` to the "sandingkan" stem. All new
   strings EN + ID.
8. TalkBack labels per §5; touch targets ≥ 48 dp; Large text (app text size Large × phone font scale) keeps the chip readable
   (ellipsis, no overlap) — test at the smallest real screen: 393 dp wide and a phone in landscape (~ 490 dp tall); measure with
   the real text measurer and the app's text-size setting, not a recomputed formula.

## Non-goals
No data-layer behaviour change (MP2-MP5 own it; if the UI needs a missing read, add a thin read-only accessor and say so). No
server change. No new design: anything §5 does not specify -> follow the nearest §5 pattern and list it as "PM to confirm".

## Acceptance
Compose UI tests (the project's existing style, e.g. `ui/components/ErrorPageTest.kt`): chip present on each Home state; sheet
switch calls `switchTo` with the tapped id; Settings row actions; Unpair text names the next PC and omits the log promise when
another PC stays; banner replace; rename limits; ID strings present for every new key; layout at 393 dp and 490 dp tall at Large
text (chip and sheet rows: no clipping). Lint 0 on new files. Own classes, then ONE full `testDebugUnitTest`.
Not verifiable here (list as NOT verified): on-device look, TalkBack order, real switch on the phone (the PM batches these as
device checks for the user).

## Files you may edit
`android/app/src/main/**` (UI, `res/**` incl. strings and `ic_computer.xml`), `android/app/src/test/**`,
`docs/multi-pc/runs/MP6/**`. Not `docs/design.md` (binding; report mismatches instead).

## Hard rules
Never git checkout/restore/stash/reset/commit/push. Mutants/RED in a scratch COPY under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp6/` (copy CHANGELOG.md and docs/quotes.json next to it). Shell: one simple
command per call or a script with plain `bash`; no `bash -c`, heredocs, `{ }`, chained `$(...)`. One Gradle run at a time, wait with
the process tool; kill only PIDs you started. ~3 GB RAM. No installs, no adb. Do not edit skills, memory or agent config. The user
is asleep: decide inside §5 and list every "PM to confirm".

## Report
`docs/multi-pc/runs/MP6/build-report.md`: what was built per item, files, tests, strings added/renamed, "PM to confirm" list,
NOT verified list.
