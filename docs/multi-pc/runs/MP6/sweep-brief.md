# MP6c — MP6 review sweep (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP6/review-report.md` (8 MINOR, 9 NIT),
`docs/multi-pc/runs/MP6/fix-report.md` (MP6b, already committed), binding `docs/design.md` §5 and spec P10-P22. Code under
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/pcs/`, `ui/settings/SettingsPcs.kt`, `res/values*/strings.xml`.

## Do
- MINOR 1: TalkBack reads the FULL PC name (the visual cut at 32 + "…" is display only) in chip, sheet rows, Settings rows, banner.
- MINOR 2: the Unpair text says "Your other PCs stay paired" only when another PC stays; for the last PC use the last-PC wording
  (EN + ID).
- MINOR 3: sheet rows at Large text on 393 dp: the state word must not be cut (wrap the secondary line, or put the state on its own
  line); Indonesian too. Measure with the same path as `PcChipTest` (real fonts, styles, font scale incl. the app text size).
- MINOR 4: the Unpair dialog text scrolls (`verticalScroll`) so the next-PC line is reachable at Large text on ~490 dp tall.
- MINOR 5: Stocks mode while offline: "Offline since" shown and announced ONCE (decide which element keeps it; the chip keeps the
  name only in that state, or the Stocks notice drops its line — follow §5 Banners/offline notice).
- MINOR 6: ONE naming rule for a PC (user rename > server name > host[:port if not 8760]), in the data layer (`PcNames`/`PcView`),
  used by the chip, sheet, Settings, banner, Unpair text and the ongoing notification; delete the UI's own copy (`PcModel.kt:35-49`).
- MINOR 7: banner name cut at 32 for display (full for TalkBack).
- MINOR 8: Settings TalkBack labels include the fingerprint suffix when two PCs share a name.
- NIT 9 `onClickLabel` for the banner's Pair again; NIT 10 ID `pc_state_connecting` = the visible "Menghubungkan…"; NIT 11 the
  remaining "pasang" stems (`settings_fingerprint_body`, `repair_note`) -> "sandingkan" (P10); NIT 12 no revoke command when no
  device id is known (hide the line); NIT 13 Unpair confirm survives rotation (`rememberSaveable`) and shows progress while the
  next PC is looked up; NIT 14 rename counter counts code points like the cut; NIT 16 "last used" never in the future (clamp) and
  in the app language.
- Leave NIT 15 and NIT 17 (note them).

## Acceptance
RED first for MINOR 2, 3, 5, 6, 8 (scratch COPY). Own classes, then ONE full `testDebugUnitTest`; `lintDebug` 0 errors. List what
remains NOT verified on a device.

## Files you may edit
`android/app/src/main/**`, `android/app/src/test/**`, `docs/multi-pc/runs/MP6/sweep-report.md`. Not `docs/design.md` (report a
mismatch instead).

## Hard rules
Never git checkout/restore/stash/reset/commit/push. RED in a scratch COPY under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp6c/`
(copy CHANGELOG.md, docs/quotes.json, local.properties). Shell: one simple command per call or a script with plain `bash`; no
`bash -c`, heredocs, `{ }`, chained `$(...)`. One Gradle run at a time; wait with the process tool; kill only PIDs you started.
~3 GB RAM. No installs, no adb. Do not edit skills, memory or agent config.

## Report
`docs/multi-pc/runs/MP6/sweep-report.md`: each item, tests + RED, strings changed, full test result, NOT verified.
