# MP5 — "Add a PC" and the full carry-over on re-pair (std)

## Part A — MP4 review follow-ups (do these first; `docs/multi-pc/runs/MP4/review-report.md`)
- A1 (finding 1, MINOR but breaks Q156): persist "the PC whose stock alerts were last read as active" (one key) and run the
  "switched to = backlog seen" catch-up whenever the first PC read differs from it — covers an unreadable entry at start falling
  back to B, the Keystore page "Pair again" with two PCs, the empty-pointer start (Q159), and a process death between a switch
  and B's first answer (`A/AppContainer.kt:529-538`, `A/data/stocks/Alerts.kt:180`). The same PC as last time after a restart
  still notifies (alerts raised while the app was closed). Tests for each case.
- A2 (finding 2): move the switch-effects wiring, the notification gate and the tap routing out of `AppContainer` into a small
  class with tests (same pattern as MP2b's revoke wiring); fix `StockAlertsSwitchTest` so it does not call the catch-up for the
  first PC (the container never does).
- A3 (finding 3): the "still stored" check for a revoke runs INSIDE the removal lock, and `remove` returns early when the PC is
  already gone (no "Revoked" notice after the user's own Unpair; no banner named by a raw pc id on a double tap).
- A4 (finding 4): a removal that skips an unreadable next PC announces it (banner names it, Q157 wording) instead of deleting it
  silently; `nextAfterRemoving` returns what `remove` would actually pick.
- Finding 5 (re-pair resets Home mode) is closed by item 4 below (home mode carried).

## Part B — the ticket

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md`, spec `docs/multi-pc/spec.md` (Q153, Q154, Q160, Q162,
Q163, P12), `docs/design.md` §5 (pairing, "Replace dialog", "Rename PC", Add a PC entry points),
`docs/multi-pc/runs/MP-RT/red-team-report.md` §M7, m1, m12, board `docs/multi-pc/tickets.md` deferred MPD1, MPD4, MPD8, and the
MP3b fix report `docs/multi-pc/runs/MP3/fix-report.md` (drafts + history are already carried on re-pair). Built on MP2-MP4:
`CredentialStore.save/pcs`, `PcSwitcher` (`switchTo`, `pairAgain(pcId)`, `repairRequest`), `PcNames`, `HomeModes`, `PcRecords.replace`.
Code root `android/app/src/main/java/io/github/justcallmesu/aristotle/` (below `A/`); pairing UI `A/ui/pair/`.

## Goal
1. **Add a PC:** the pair flow can run while a PC is already paired (entry point for MP6: a function/route the Settings list and
   the switch sheet call). A plain save (no `replacing`) stores the new PC beside the others and makes it active. Back/cancel
   returns to where the user was with nothing stored.
2. **Same PC again** (Q153, red-team m1): if the scanned/typed PC's pin fingerprint equals a stored PC's (compare PARSED
   fingerprint bytes, not strings, `A/ui/pair/PairViewModel.kt:251`), it is a re-pair of THAT row: `replace(oldPcId, new)` with
   carry-over, no second row.
3. **Same name, new certificate** (Q160, Q163, P12): the pair 201 reply carries `pc.name` (MP1). If the name equals a stored PC's
   server name (do NOT compare with the mDNS instance name, MPD4) and the fingerprint differs, ask before saving: dialog per
   `docs/design.md` §5 "Replace dialog" — Replace <name> (filled) = re-pair that row with carry-over; Add as a separate PC (tonal)
   = plain save; Cancel (text) = nothing stored. EN + ID strings ("Sandingkan" stem, P10).
4. **Full carry-over on re-pair** (Q153, red-team M7): profile selection, pins, Home views, home mode (Q162), user rename
   (`pcname.user.`) move from the old pcId to the new one, on top of MP3b's drafts + history. Order: copy (durable) ->
   `save(replacing = old, commitIf)` -> delete old. Cancel/kill before the save: the copies are orphans the MP3 start sweep
   removes; old data intact. One `edit()` per file per step.
5. **Save result type** (MPD1): `save` distinguishes Saved / Cancelled / Refused(collision) so the pair form never stays busy: a
   refusal shows an error per `docs/design.md` (or a plain "This PC is already paired differently; pair again from Settings"
   line if design.md has none — add the string EN+ID, mark it in the report).
6. **PC cap** (m12): at most 8 stored PCs; Add a PC with 8 stored shows a message and does not start pairing.
7. **Keystore-page "Pair again"** (MPD8): keep the PC's id known through the pair flow so its drafts/settings carry over like any
   re-pair.

## Non-goals
No Home chip/sheet, no Settings PC list (MP6 draws them and calls your entry points). No server change.

## Acceptance tests (RED first in a scratch COPY where types allow)
Add a PC keeps the existing PC + its data; becomes active. Same fingerprint -> one row, carry-over of all 7 kinds (profile, pins,
views, home mode, rename, drafts, history). Same name + new cert -> each of the 3 dialog choices. Cancel at each step -> nothing
stored, old data intact. Kill between copy and save -> old intact, copies swept next start. Refusal -> form not busy, message.
Cap 8. Keystore-page re-pair keeps drafts. Existing pair/repair tests stay green (constructor changes only; say why each still
tests its title). Lint 0 on new files. Own classes, then ONE full `testDebugUnitTest`.

## Files you may edit
`android/app/src/main/**` (incl. `res/values*/strings.xml` for the dialog/refusal/cap strings), `android/app/src/test/**`,
`docs/multi-pc/runs/MP5/**`. A read-only reviewer may be reviewing a commit in parallel.

## Hard rules
Never git checkout/restore/stash/reset/commit/push. RED runs and mutants in a scratch COPY under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp5/` (copy CHANGELOG.md and docs/quotes.json next to it). Shell: one simple
command per call or a script with plain `bash`; no `bash -c`, heredocs, `{ }`, chained `$(...)`. One Gradle run at a time, wait with
the process tool; kill only PIDs you started (never `pkill`/`gradlew --stop`). ~3 GB RAM. No installs, no adb. Do not edit skills,
memory or agent config. The user is asleep: decide technical calls inside this brief and list them.

## Stop and ask if
A rule contradicts a spec decision in the code's reality; an existing test's EXPECTED value must change for a reason not in this
brief.

## Report
`docs/multi-pc/runs/MP5/build-report.md`: entry points for MP6 (signatures), items 1-7, tests + RED evidence, strings added,
technical calls, assumptions.
