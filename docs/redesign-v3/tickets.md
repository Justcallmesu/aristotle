# Redesign v3 — board

Spec: `docs/redesign-v3/spec.md` (Q165–Q172). Binding design today: `docs/design.md` (v2).

| Id | Ticket | Depends | Status |
|---|---|---|---|
| RD1 | Design pass: options board for Home + Chat (3 compositions each, light/dark, Tweaks for Q172 conflicts), design notes mapped to Compose slots, slop score | — | DONE (845fa8f) |
| RD2 | User picks on the phone/browser; one spec row with all picks; PM folds picks into `docs/design.md` (v3 sections) | RD1 | DONE (design.md v3 + P1–P10) |
| RD3 | Foundation: theme tokens (shapes, spacing, type slots), shared block/row/bar components, design.md | RD2 | DONE (commit below; review on the commit runs in parallel with RD4/RD5) |
| RD4 | Home restyle | RD3 | DONE (commit below; review on commit) |
| RD5 | Chat restyle (transcript, steps line, composer, top bar, status stack) | RD3 | DONE (commit below; review on commit) |
| RD3b | Fix round: RD3 review MAJOR-1 + minors, P14 model-line string, P15 Stocks bar, P16 square button colours, remove `ComposerShape` + 2 unused strings, design.md sync | RD4, RD5 | DONE (commit below) |
| RD5b | RD5 fix round from the RD45 review: BLOCKER-1 approval armed under another window, MAJOR-1 composer dead during an approval, MAJOR-2 model line 48 dp, minors + survivor tests | RD3b | DONE (commit below; focused re-review on the commit) |
| RD4b | RD4 fix round: MAJOR-3 one Switch PC sheet host, approval read minors 4–6, survivor tests | RD3b | DONE (commit below; same re-review) |
| RD5c | Approval re-arms when it moves or changes host (RD45b MAJOR-A, P17) + RD45b MINOR-1/2 tests | RD5b | DONE (commit below) |
| RD5d | Approval buttons need a still position for 600 ms, any cause (P19); then one short review of RD5c + RD5d | RD5c | DONE (commit below; review RD5cd running) |
| RD6 | On-device screenshots vs board, polish round | RD5c | DONE (first pass; findings R1–R3 below) |
| RD7 | Robolectric + Compose UI test deps (test-only, P18); first real UI tests: approval arming, FloatingBar; + F1, F4–F6 | RD5c | DONE (`800634c`) |
| RD7b | P20 still-check on the answer rows; ui-test-manifest out of the debug APK (P21); clock pin; nits | RD7 | DONE (with RD7c, commit below) |
| RD7c | RD7b review MAJOR-1: unclipped rows position; real old-position tap test; nits | RD7b | DONE (review APPROVE-WITH-FINDINGS, nits → F10) |
| W2D | Wave 2 design board (mockups + A/B questions) for Settings, sheets, Stocks, Pair, state pages, Cron; user picks | RD6 | DONE (board `docs/design/v3-redesign/wave2-mockups.html`; user: all A) |
| REL251 | Release 2.5.1 (RD6b + RD7 + RD7b/c) and install on the phone; PC untouched (no server change) | RD7c | BUILT (`dist/aristotle-2.5.1`, local tag v2.5.1); phone install waits: phone not connected to adb |
| W2a | Shared floating sheet (W2-Q4 A: 8 dp inset, 28 dp corners, no dividers) + Theme, Switch PC, Model, session View/Profile/Row actions/Rename, message actions sheets onto it | W2D | DONE (with W2a2, one commit) |
| W2a2 | W2a review fixes: tap outside the floating sheet closes it, TalkBack dismiss action, one selected-row look, session sheets look, Block reuse, test precision | W2a | DONE (PM gate GREEN, M17+M18 KILLED, review APPROVE-WITH-FINDINGS → findings carried into W2b) |
| TB1 | Chat tables readable (user 2026-12-24 "so hard to read"). Today (`ChatMarkdown.kt:227`, TU1 C6): ≤3 columns = plain grid, one header line, no row lines; 4+ columns = raw markdown source in mono. Look per user pick Q-TB1 | — | DONE (with TB1b, one commit) |
| TB1b | TB1 review fixes: no crash on tall tables, scrolling columns fit on screen, RTL, no tap-through, scroll only when needed, TalkBack, tests, design.md table entry | TB1 | DONE (PM gate GREEN, M19–M23 KILLED, review APPROVE-WITH-FINDINGS → `docs/suggestions.md` S1–S6; W2R device checklist: table drag/overscroll, RTL locale, TalkBack on tables) |
| W2b | Remaining sheets onto W2a (stock code search, watchlist actions, holding form, scoring, screener list, sudo/secret prompt — look only, approval/prompt logic untouched) + dialogs (Unpair, Delete address, Allow notifications, Delete job). Also carries W2a2 review MINOR-1..3 + NIT-1..4 (`runs/W2a2/review-report.md`: margin/TalkBack dismiss through `sheetState.hide()`, TalkBack-reachable dismiss or drop it, source pin for the moved insets, "Tutup sheet", ModelSheet uses `selectedRowContent`, KDoc vs P22) and W2a review NIT-2 (`PromptSheet.kt:308` KDoc). W2R device checklist: sheet above nav bar + keyboard (Model search), margin tap, TalkBack close | W2a | DONE (with W2b3, one commit; PM gate GREEN, M24 KILLED; review CHANGES-REQUIRED → W2b3) |
| W2b3 | W2b review fixes: Q91 contrast restored + StockColors contrast test, secret prompt FLAG_SECURE / no-dismiss tests, row ripple clip | W2b | DONE (Q91-a = A: light loss → #AF271D; PM gate GREEN, M25–M28 KILLED; review APPROVE-WITH-FINDINGS: MINOR-1 secret-prompt activity-flag test gap → W2b2; NITs → suggestions S10–S13) |
| W2b2 | All `AlertDialog`s onto one shared dialog look per board (raised block, 28 dp, text buttons, destructive action in error colour): Unpair, Delete address, Allow notifications, Delete job, session Rename, Model, stocks, screener, status, pairing, crash dialogs. Also W2b3 review MINOR-1 (secret prompt activity-flag tests) | W2b | DONE (PM gate GREEN first run, M29–M31 KILLED; review APPROVE-WITH-FINDINGS: MINOR-1 gutter tap, MINOR-2 real-dialog dismiss pin, MINOR-3 keyboard claim, NIT-1 import → W2b4; MINOR-4 spec W2-Q4 wording fixed; NIT-2..4 → S14–S16; W2R: Rename dialog with keyboard) |
| W2b4 | Q-AL1: with the app lock on, every floating sheet and dialog window is FLAG_SECURE (pre-existing Android 10–12 gap from the W2b3 review). Also W2b2 review MINOR-1..3, NIT-1 | W2b2 | DONE (scope + the Select text full-screen dialog `MessageActions.kt:280`, the only raw `Dialog(`; DropdownMenu popups out of scope; worker gate GREEN 2121 tests; PM gate GREEN, M32–M35 KILLED; review APPROVE-WITH-FINDINGS: MINOR-1 dialog window bar-icon colour, MINOR-2 provider-placement pin → W2c; NITs → S17–S20; W2R: bar icons over a dialog with forced Dark/Light, Rename with keyboard on Android 10–12) |
| W2c | Settings (W2-Q1 A): list as 4 blocks + the RowGroup sub pages (Connection & PCs, Notifications, Appearance, Language, Security, About). Also W2b4 review MINOR-1 (dialog window bar-icon colour follows the in-app theme, `runs/W2b4/review-report.md`) and MINOR-2 (pin that `AristotleApp` sits inside the `LocalAppLockOn` provider) | W2a | RUNNING (built, worker gate GREEN; PM gate GREEN, M36 KILLED, M37 SURVIVED (two-line 64 dp min unguarded), M38 SURVIVED (RowGroup Block unguarded); review CHANGES-REQUIRED: MAJOR-1 TalkBack row merge lost, MAJOR-2 dialog bar icons must be light over the 60 % dim → W2c3; DONE with W2c3, one commit) |
| W2c3 | W2c fix round: row TalkBack merge, light dialog bar icons, hero inset, fingerprint title style, title wrap at large font, tests that kill M37/M38 (`runs/W2c3/build-brief.md`) | W2c | DONE (PM gate GREEN, M37–M41 KILLED; review APPROVE-WITH-FINDINGS: MINOR-1..4 → W2c2; NITs → S21–S24) |
| W2c2 | Settings standalone pages: Stocks settings, Battery guide, Connection history, Licences, What's new (split from W2c: too many files for one reviewable run). Also W2c3 review MINOR-1 (top-bar title max 3 lines + ellipsis: cron job names are user text), MINOR-2 (title-wrap test asserts lineCount ≥ 2, no visual overflow, bar ≥ text height), MINOR-3 (`twoLine = body.isNotEmpty()` guarded: real SettingRow exactly 64 dp at fontScale 0.5), MINOR-4 (`PcSettingsUiTest.kt:56` end marker on the saved-addresses title) | W2c | DONE (built per W2-Q1a, worker gate GREEN; PM gate GREEN, M42–M47 KILLED; review APPROVE-WITH-FINDINGS: MINOR-1 fee field notch, MINOR-2 battery guide one block with inset steps, MINOR-3 history row inset 24→28 dp, MINOR-4 PcSettingsUiTest length guard + right RED → W2c4; NITs → S25–S29) |
| W2c4 | W2c2 review fixes: fee field without label notch (filled field per `StocksSheets.kt:135-143`), battery guide as one block with inset steps, history rows on the 28 dp row inset, `PcSettingsUiTest` section-length guard (`runs/W2c2/review-report.md`) | W2c2 | DONE (built, worker gate GREEN; also moved `StocksSheets.kt` fields onto the new shared `FieldFrame`; PM gate GREEN; M48, M50, M51 KILLED, M49 SURVIVED (error ring untested); review APPROVE-WITH-FINDINGS but MINOR-1 = TalkBack regression (fee error text no longer read with the field) + MINOR-2 ring/error untested → fixed in this ticket before commit (`runs/W2c4/fix-brief.md`); fix round: PM gate GREEN, M49, M52, M53 KILLED; review2 APPROVE-WITH-FINDINGS, NITs → S31–S33; FYI SessionsScreen own frame copy → S30) |
| W2d | Stocks home (W2-Q2 A, order kept; W2-Q2a look only, nothing added or removed) (`runs/W2d/build-brief.md`) | W2a | DONE (first run stopped: brief wrongly said no sparkline data; code also has Brief card, Alerts row, Screener candidates, All news, ticker chips, Holdings click the board lacks → W2-Q2a corrected: keep all, restyle; rebuilt, worker gate GREEN; PM checked holdings-loading and empty-alerts branches = HEAD; PM gate GREEN; M55, M56, M58 KILLED, M54 (sparkline deleted) + M57 (change drawn muted) SURVIVED → fix round; review APPROVE-WITH-FINDINGS: MINOR-1 empty watchlist lost its title, MINOR-2/3 insets, MINOR-4 weak pins, MINOR-5 Add button not filled → fix round in this ticket (`runs/W2d/fix-brief.md`), after the PM gate; Retry/error copy + NITs → S34–S35; fix round built, worker gate GREEN, 18 single-mutation REDs claimed; PM gate2 GREEN; M54, M57, M59 KILLED, M60 (empty watchlist Block → Column) SURVIVED → test-only fix round 2; PM gate3 GREEN, M60 KILLED; review2 APPROVE-WITH-FINDINGS, NITs → S36) |
| W2d2 | Stock detail (W2-Q3 A, chart inside a block; W2-Q3a order kept): price + chart block, key numbers, holding, not-held, news (`runs/W2d2/build-brief.md`) | W2d | DONE (built, worker gate GREEN, 10 tests; not-held `twoLine` mutation not killable (48 dp Add makes 64 dp); PM gate GREEN; M61, M62, M63, M65 KILLED, M64 (price-head change drawn muted) SURVIVED → fix round; review APPROVE-WITH-FINDINGS: MINOR-1 loading/failed headings small vs block title (jump), MINOR-2 4 mutations pass the pins, NIT-1..4 → fix round in this ticket (`runs/W2d2/fix-brief.md`) after the PM gate; NIT-5 → S37; fix round built, worker gate GREEN, 17 tests; PM gate2 GREEN, M64, M66–M68 KILLED; review2 APPROVE-WITH-FINDINGS, NIT → S37) |
| W2d3 | Stock detail AI analysis card, verdict, past calls onto blocks (split from W2d2: 460+81 lines of their own) (`runs/W2d3/build-brief.md`) | W2d2 | DONE (built, worker gate GREEN, 23 tests; PM gate GREEN; M69, M70, M71, M74 KILLED, M72 (Failed live region removed) SURVIVED → fix round, M73 did not compile (redo in gate2); review APPROVE-WITH-FINDINGS: MINOR-2 failure + older verdict = two "AI analysis" headings (HEAD one) → PM decision: one block; MINOR-3 Starting phase untested; MINOR-1 board gaps unlisted → S38 + report; NIT-2/3 → fix round (`runs/W2d3/fix-brief.md`) after the PM gate; fix round built, worker gate GREEN, 26 tests; PM gate2 GREEN; M72, M75, M76, M77 KILLED, M73 (past calls BlockSlot → Column) SURVIVED → test-only fix round 2; PM gate3 GREEN, M73 KILLED; review2 APPROVE-WITH-FINDINGS, MINOR-A/B (test names, Retry-in-live-region assertion; behaviour proven by HEAD-equal code + M72) and NITs → S39) |
| W2e1 | Alerts + AI track record onto blocks (`runs/W2e1/build-brief.md`) | W2d3 | DONE (built, worker gate GREEN, 14 tests; PM gate GREEN, M78–M83 KILLED; review APPROVE-WITH-FINDINGS: MINOR-1 new filter/How/Retry wiring unguarded, MINOR-2 board list incomplete, NIT-1/2/5 → fix round (`runs/W2e1/fix-brief.md`) after the PM gate; NIT-3/4 + FYI → S40; fix round built (test-only, 10 single-mutation REDs claimed), worker gate GREEN; PM gate2 GREEN, M84–M87 KILLED; no review2: test-only fix round proven by mutations) |
| W2e2 | Screener (+ `ScreenerParts.kt`) onto blocks (`runs/W2e2/build-brief.md`) | W2e1 | DONE (first run interrupted by the harness mid-mutation, resumed; built, worker gate GREEN, 15 tests, 28 single-mutation REDs claimed; PM gate GREEN, M88–M93 KILLED; review APPROVE-WITH-FINDINGS: MINOR-1 partial note is a pill, MINOR-2 stale notice off the 28 dp line, MINOR-3 board list, MINOR-4 untested branches, NIT-1/2/3 → fix round (`runs/W2e2/fix-brief.md`) after the PM gate; NIT-4 → S41; fix round built (stale notice rebuilt in a block, partial note → QuietBlock, StaleNoticeSourceTest updated, 13 single-mutation REDs claimed), worker gate GREEN; PM gate2 GREEN, M94–M98 KILLED; review2 APPROVE-WITH-FINDINGS: MINOR-1 rebuilt stale notice is a pill (no vertical padding), MINOR-2 live-region source pin lost scope, NIT-1..4 → fix round 2 (`runs/W2e2/fix-brief2.md`) after the PM gate; fix round 2 built (stale row vertical padding, guard scope widened, 7 single-mutation REDs claimed), worker gate GREEN; PM gate3 GREEN, M99 KILLED; no review3: one padding line + test changes, proven by M99) |
| W2e3 | 08:30 brief onto blocks (`runs/W2e3/build-brief.md`) | W2e1 | DONE (built, worker gate GREEN on rerun (one `PcStatusPollerTest > nothingIsReadUntilBothHold` failure on an unchanged rerun, timing flake suspected), 13 tests, 17 single-mutation REDs claimed; PM gate GREEN, M100–M106 KILLED; review APPROVE-WITH-FINDINGS, no regression: MINOR-1 News/Risks rows now one TalkBack stop (unlisted) → PM: keep, list + pin; MINOR-2 chip Block unguarded; MINOR-3/NIT-1 report; NIT-3/4 → test-only fix round (`runs/W2e3/fix-brief.md`) after the PM gate; NIT-2/3 look + PcStatusPoller flake → S42, S43; fix round interrupted by the harness once, resumed; built (test-only, main code anchors unchanged, 13 tests, 4 single-mutation REDs claimed), worker gate GREEN; PM gate2 GREEN, M107–M108 KILLED; no review2: test-only fix round proven by mutations) |
| W2e4 | Undrawn Holdings + News pages (`StocksPages.kt`) onto the block-and-rows pattern (`runs/W2e4/build-brief.md`; Stocks settings + Fees already done in W2c2) | W2e3 | DONE (first run interrupted by the harness mid-mutation, resumed; built, worker gate GREEN, 8 tests, 18 single-mutation REDs claimed (most wiring source-pinned only); PM gate GREEN, M109–M114 KILLED; review APPROVE-WITH-FINDINGS, no regression (holding + news row TalkBack traced unchanged): MINOR-1 row description test loose, MINOR-2 news row grouping untested, MINOR-3 render-testable wiring only pinned, NIT-1..3 → test-only fix round (`runs/W2e4/fix-brief.md`) after the PM gate; FYI day-key repeat (pre-existing) → S44; fix round built (test-only + KDoc comment, 15 tests, 10 single-mutation REDs claimed; 64 dp row min not mutation-guarded, noted), worker gate GREEN; PM gate2 GREEN, M115–M117 KILLED; no review2: test-only fix round proven by mutations) |
| W2e5 | Screener settings page (`ScreenerSettingsScreen.kt`, 443 lines; split from W2e4) onto the block-and-rows pattern (`runs/W2e5/build-brief.md`) | W2e4 | DONE (built, worker gate GREEN, 22 tests, ~15 single-mutation REDs claimed (offline vertical padding survives, noted); `QuietBlock` gained optional `title`; `NumberStepper` takes a `SettingsEdits` callback seam; PM gate GREEN, M118–M123 KILLED; review APPROVE-WITH-FINDINGS, no regression (`SettingsEdits` wiring traced to the same calls; `QuietBlock` title fine): MINOR-1 offline block pill on wide screens unguarded, MINOR-2 banner-inside test loose, MINOR-3 TalkBack grouping unpinned, NIT-1..3 → fix round (`runs/W2e5/fix-brief.md`, test-only + `private`/`remember`) after the PM gate; NIT-4 → S45; FYI outlined steppers vs filled fee fields, banner-in-block → W2R; fix round built (3 NIT edits + 3 tests, 25 tests, F1–F3 single-mutation REDs claimed), worker gate GREEN on rerun (one `PcSwitcherTest` timeout, unrelated); PM gate2 GREEN, M124–M125 KILLED; no review2: test-only + trivial NITs proven by mutations) |
| W2f1 | State pages (Offline, 4503, 4505, certificate changed, chat list failed via `ErrorPage`; can't open pairing) onto the wave-2 look (`runs/W2f1/build-brief.md`) | W2a | DONE (built, worker gate GREEN, 5 tests, 9 single-mutation REDs claimed; diff ~10 lines (title `headlineSmall` → `pcName` on `ErrorPage` + creds page, creds body `bodyLarge`, 28 dp top, full-width buttons); PM gate GREEN, M126–M128 KILLED; review (std) APPROVE-WITH-FINDINGS, no regression: MINOR-1 large-text wrap untested → W2R device check (page scrolls, action pinned, so no breakage possible); MINOR-2 family assertion loose (size/line-height assertions catch the swap) + NIT FQNs → S46; NIT weight W500→W400, line height 32→36 unlisted → recorded here; no fix round) |
| W2f2 | Pair + fingerprint (`ui/pair/PairScreen.kt`, `FingerprintCard.kt`) onto blocks | W2f1 | TODO |
| W2g | Cron: list, job page, form ("New job" in the floating bar) | W2a | TODO |
| W2R | Device check of wave 2 vs board (light/dark, large text) + one release. Includes: TalkBack on an invalid fee field (range read once or twice, S31), Settings rows read as one item, dialog bar icons light over the scrim; Screener settings: outlined steppers vs filled fee fields, expired banner inside the universe block (card-in-card?); error page titles (Literata 28, W400) at max text size in Indonesian (W2f1 review MINOR-1: wrap not rendered in tests) | W2b–W2g | TODO |
| — | Wave 3 animation (Q170): own design pass | wave 2 | LATER |

## Log
- 2026-12-08 Spec Q165–Q172 recorded; RD1 dispatched (deep, read-only on code, writes only `docs/design/v3-redesign/`).
- 2026-12-08 RD1 done (30 min). PM check: board opens, all 32 frames render. Worker's `shots/` had 3 blank PNGs and at least one
  mislabeled file (`chat-b-approval-dark` was a light frame without the approval block), despite "looked at all 32": PM regenerated all
  32 from the board at 2x + 3 `compare-*.png` sheets. VERIFIED the data gap: Home's session list has no approval state
  (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/SessionsScreen.kt:638`). PM view: Home B / Chat B are the
  real changes; Home A and Chat A are close to today. Waiting for the user's picks (9 open choices in `runs/RD1/report.md`).
- 2026-12-09 User: Home B + Chat B, rest recommended, approval on Home (Q173–Q175). RD1 committed 845fa8f. RD2 (std, 2 min) folded
  picks into design.md; 10 gaps decided by PM as P1–P10 (spec) and applied to design.md by PM (global M3 slots unchanged, new
  `pcName`/`blockTitle` styles; bar actions are buttons, not tabs; Stocks keeps the PC chip line; New chat disabled not hidden).
- 2026-12-09 RD3 built (std, 14 min). Files inside the whitelist (tree-snapshot). PM gate GREEN (android + licences). PM mutants:
  M1 dark block surface → `surfaceContainerLow` KILLED by `blockSurfacesAreColourSchemeRolesPerMode`; M2 bar mode `Role.Tab` →
  `Role.Button` KILLED by `floatingBarModesAreTabsInOneSelectableGroupAndActionsAreButtonsOutsideIt`; both restored (sha match).
  Tests are source scans + pure-function checks (project convention: no Robolectric / compose ui-test in `android/app/build.gradle.kts`);
  adding them is a user decision (install rule), asked. Builder deviations accepted and written into design.md §5: `defaultMinSize`
  instead of `height(48)` (Q67 / `TouchTargetTest`), no `.size(40)` on `FilledIconButton` (Material default), FloatingBar two
  weighted rows with explicit roles.
- 2026-12-09 RD4 (std, 48 min) + RD5 (deep, 37 min) built in parallel; RD3 review APPROVE-WITH-FINDINGS (MAJOR-1 disabled ghost
  square is grey; minors: source-scan tests, Send/Stop colours, barClearance doc, Surfaces default, FloatingBar duplication, icon
  optional). Files inside whitelists. PM gate on the combined tree GREEN. PM mutants M3 (Home approval line off) KILLED by
  HomeStatusTest, M4 (approval not docked) and M5 (withdrawn approval in the sheet) KILLED by ChatDockTest. Open questions decided
  as P11–P16. Committed RD4 and RD5 separately; deep review of both commits + RD3b fix round dispatched in parallel.
- 2026-12-09 RD45 review: RD4 APPROVE-WITH-FINDINGS (MAJOR-3 two Switch PC sheet hosts), RD5 CHANGES-REQUIRED (BLOCKER-1 the
  approval dock arms while the model sheet / message sheet / dialogs cover it, so a tap after closing them can land on Allow once —
  PM re-read `ChatScreen.kt` at 28916a3: dock drawn regardless of covering windows, confirmed; MAJOR-1 composer Stop/Queue dead while
  docked; MAJOR-2 model line ~18 dp target). RD3b (std, 33 min) GREEN in PM gate; M6 (disabled ghost grey) KILLED, M7 (Stocks bar
  without Holdings) KILLED. RD3b committed; RD5b (deep) + RD4b (std) dispatched in parallel on disjoint dirs. Ship (install on the
  phone) waits for RD5b: the blocker is on the approval path.
- 2026-12-10 RD5b (deep, 36 min) + RD4b (std, 16 min). PM gate run 1 RED: only `HomeLimitsTest."nothing is read while offline or
  hidden"` (file untouched by this wave, last changed 2119b86; `settle()` timing); alone 10/10 PASS → load flake, deferred row F1.
  Gate run 2 GREEN. PM mutants M8 (model sheet not covering) + M9 (covered approval not hidden) KILLED by ChatDockRd5bTest, M10
  (waiting set kept after link loss) KILLED by HomeApprovalViewModelTest. design.md §5 Approval dock + spec P12 amended (covered =
  disarmed, window list). Committed RD5b and RD4b; focused deep re-review on the commits (last allowed fix round).
- 2026-12-10 RD45b re-review: RD4b APPROVE; RD5b CHANGES-REQUIRED, one new MAJOR-A (pre-existing since RD5): the approval block moves
  (stack section collapse; host switch to the subagent page) without restarting the 600 ms arm, so the second tap of a double tap can
  land on Deny / Allow once / For this session. PM re-read `PromptSheetState.kt:73-80` (`track` keeps the time while the key and
  confirm step are unchanged) and `ChatScreen.kt:391-412` (approval drawn above the stack in `DockArea`): premise confirmed. Last
  allowed fix round already used → put to the user as options; install on the phone held.
- 2026-12-10 Decision form timed out (60 min, user away). Nothing dispatched; waiting for: (1) MAJOR-A handling, (2) UI test libraries.

- 2026-12-10 User: U1 "up to you" → PM took (a) fix + short focused review (P17); U2 "sure" → RD7 UI test deps (P18). RD5c dispatched.
- 2026-12-14 RD5c (deep, 71 min): layout-signature re-arm. PM gate GREEN; M11 (re-arm off) KILLED by 4 ChatDockRd5cTest cases.
  Builder found the composer path (queued row ✕, slash menu close) also moves the approval: same class a third time → P19 (position
  must be still 600 ms, any cause) as RD5d instead of adding inputs. RD5c committed; RD5d dispatched (deep).
- 2026-12-14 RD5d (deep, 54 min): position-still guard + tap-time check (accepted deviation: closes the same-frame gap). PM gate
  GREEN; M12 (599 ms accepted) KILLED by 4 ApprovalStillTest cases. Committed; short focused review RD5cd dispatched.
- 2026-12-14 RD5cd review APPROVE-WITH-FINDINGS: no BLOCKER/MAJOR; no accidental-answer or unreachable path found. Minors → F4–F6
  (into RD7). Wave 1 code complete; next RD6 on-device (needs USB).
- 2026-12-14 User: "install it". Phone has release 2.4.0 (release key), debug APK refused (INSTALL_FAILED_UPDATE_INCOMPATIBLE). User
  chose: make a real release 2.5.0 with `scripts/release.sh` and install that (over options: release-signed 2.4.0-labelled build,
  or uninstall + debug). Version bumped, CHANGELOG 2.5.0 Phone bullets written by PM; release.sh --tag 2.5.0 running; then adb install
  on the phone. Tag stays local (tags are not pushed in this repo). PC install: user "sure" → after the bundle, `install.sh --no-pair
  --no-gateway` on this PC (no-gateway: never touch Hermes, PROJECT.md hard rule).

## RESUME POINT (2026-12-10, superseded: U1/U2 answered)
1. Ask the user U1 / U2 below; do not take the recommendations as answered.
2. U1 = fix: RD5c brief (re-arm via existing `hide()` + `openSheet()` when the approval's host or position changes while waiting;
   pure rule in `ChatDock` + test; fold RD45b MINOR-1/2), PM gate + mutant, then per U1 a short focused review or none.
3. Then RD6: install on the phone (USB), screenshots light/dark vs the board.

| Id | Open question | PM recommendation |
|---|---|---|
| U1 | MAJOR-A (approval moves under a double tap, arm not restarted): fix + short focused review / fix without review / install now and fix later | Fix + short focused review |
| U2 | Add Robolectric + Compose UI test dependencies (test-only) | Yes, small step after U1 |

## Deferred
| Id | Item | Target | Status |
|---|---|---|---|
| F1 | `HomeLimitsTest` "nothing is read while offline or hidden" fails under full-suite load (`settle()` sleep-based), passes 10/10 alone | flaky-test-triage ticket before wave 2 | OPEN |
| F2 | String key `composer_model_chip` now describes the top-bar model line: rename (EN + ID) | wave 2 sweep | OPEN |
| F3 | Home "See all" duplicates `SeeAllButton` in `ui/chat/StatusStack.kt`: move to `ui/components/` | wave 2 sweep | OPEN |
| F4 | RD5cd MINOR-1: re-enable tick's two clock reads (`ApprovalDock.kt:68`, `:71`) unpinned; one shared `ApprovalStill.now()` + test | RD7 | OPEN |
| F5 | RD5cd MINOR-2: content can shift inside a height-capped approval block without the block moving (countdown unwrap at large text) | RD7 | OPEN |
| F6 | RD5cd NIT-2: first real UI test = tap a stack header, then Allow once 100 ms later → dropped | RD7 | OPEN |
| R1 | RD6 device: Claude limits row absent from the PC block | RD6b | CLOSED: not a regression; `data/HomeLimits.kt` + `data/chat/PlanUsage.kt` identical to v2.4.0 (PM-verified, 0 diff lines); row needs usage windows < 15 min old |
| R2 | RD6 device: chat status stack reads "Running" without "· step N" while the turn ran tools | RD6b | CLOSED as same-as-v2 (resume carries no step; next `agent.step` fills it). Instant step on open = optional data work, asked |
| R3 | RD6 device: Live now lists live-but-idle chats ("307 messages · 11 Dec") with no status word; looks like history | RD6b (Q176) | DONE (commit below) |
| R4 | Tray on this PC shows red "ServerStopped" while the server runs 2.5.0 (tray started by the PM from a non-session shell after the installer stopped it) | check after the user's next login | OPEN |
| F7 | RD7 review MINOR-2: `PcStatusPollerTest.nothingIsReadUntilBothHold` = same race as F1 (Default dispatcher + sleeps); same fix (StandardTestDispatcher) | next test ticket | OPEN |
| F8 | RD7 review NIT-1: Robolectric SDK jars not a declared input of the test task (stale UP-TO-DATE on a jar-only bump) | suggestions | OPEN |
| F9 | RD7 review FYI: `HomeLimits.kt:95-97` can still read once on a stale online+visible pair in production (one cancelled RPC) | suggestions | OPEN |
| F10 | RD7c review NIT-1..3: `ChatRd5dSourceTest.kt:33-34` `braced` returns "" silently (should `error()`); `:114` file-wide `boundsIn` ban is broader than needed; `ChatDock.kt:53` comment still says "block" (now answer rows). Leftover from RD7b review: stored still-position not reset per prompt (FYI, no impact today) | next approval touch | OPEN |

## User questions (wave 2 picks answered 2026-12-24: all A → spec W2-Q1..Q4; 2.5.1 release: go)
| Id | Question | Options (recommended first) |
|---|---|---|
| W2-Q1 | Settings layout | A grouped blocks + sub-pages (today's structure) · B one long page (navigation change) |
| W2-Q2 | Stocks home order | A Watchlist first · B Holdings first |
| W2-Q3 | Stock detail chart | A inside a block · B edge to edge |
| W2-Q4 | Bottom sheets | A floating, 28 dp corners · B full width + grab handle |
| — | 2.5.1 release (Live now fix + RD7) | PM plan: after RD7/RD7b commit |
| — | Step number right when a running chat opens (R2) | PM rec: leave as v2 |
