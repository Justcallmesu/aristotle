# W2f2 — Pair + fingerprint onto wave-2 blocks (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `3f48ad9`. Read `PROJECT.md`, `docs/design.md` :344-:349 ("Pairing
code + fingerprint") and §5 "Replace dialog" (:325-:334), `docs/redesign-v3/spec.md` (**W2-Q1a/W2-Q2a** look only both ways: nothing
added or removed; where the board draws something the code lacks or differs in role, keep the code and list the gap; P1 = page
titles `AristotleTextStyles.pcName`), `docs/design.md:126` ("no pills"). Board reference only: `docs/design/v3-redesign/wave2-pair.py`
:8-:43 and notes :93-:95 ("Title ... here Literata 28 like other wave 2 pages"; fingerprint grid "the same facts as `FingerprintGrid`").
Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

Code: `ui/pair/PairScreen.kt` (`PairForm` :152-:211, fields :213-:274, `StepArea` :276, `ScanButton` :308, `OrTypeItIn` :322,
`PrimaryRow` :335, `NoticeBanner` :350), `ui/pair/FingerprintCard.kt` (`FingerprintCard` :32, `FingerprintFromQr` / `FingerprintConfirmed`
~:96/:129; `FingerprintGrid` :73 is shared with `ui/settings/SettingsConnection.kt:151` — **do not change the grid**). Pattern files:
`ui/components/Block.kt` (`Block`), `ui/stocks/StockDetailScreen.kt:266` (`BlockSlot`, 8 dp slot, text at 28 dp), W2f1's
`ui/StatePages.kt` `CredentialsUnavailablePage` (full-width filled + text buttons stacked).

## Scope
- Page title `pair_title`: `headlineSmall` → `AristotleTextStyles.pcName` (keep it plain text; check whether it should be a heading —
  if HEAD has no `heading()` do not add one, list it).
- Wordmark / repair `NoticeBanner` / pair notice: keep as they are (list the board's removed-by-PC block as a gap: the board adds a title
  line and Dismiss the code lacks).
- Lead text stays outside blocks, as the board.
- **Scan block**: `ScanButton` (stays tonal: design.md :347 decides it; the board draws filled — gap) + the scan error line + "or type it
  in", in one `Block` on the 8 dp slot. "or type it in" becomes a centred caption (same string, same muted colour, `labelMedium` or the
  caption style other wave-2 blocks use) without the two divider lines (wave 2 draws no dividers).
- **Form block**: address, code (+ its help line), device name and the step area in one `Block`. The outlined fields keep their type,
  labels, supporting text, errors, keyboard options and enabled states. Step buttons: `Continue` / `Pair` / `Try again` filled, full width
  (was end-aligned) — role kept (board draws Continue tonal: gap).
- **Fingerprint compare**: `FingerprintCard` becomes a block look (`Block` shape and colour, or explain why the existing `surfaceContainerLow`
  medium card already is one); actions stacked full width: "They match, pair" filled on top, "They don't match" text under it (was one
  row, text left / filled right). `FingerprintFromQr` / `FingerprintConfirmed`: inside the form block if they are on the same surface, or
  their own block; keep their content.
- The pair `message` error line stays under the step area, polite live region, unchanged.
- `ReplaceDialog` (W2b2 already did dialogs), `PairScreen`/`PairContent`/ViewModel, strings, focus logic, `BackHandler`: unchanged.

## Invariants
Every text, order of controls, action, enabled/busy state, error mapping (401 → code field error + help line; 403 → address error;
`pair_message_wrong_pc`), live regions (scan error, message, notice), focus request on `ScanError.Unavailable`, repair mode top bar.
Existing tests keep passing (`AddPcTest`, `Mp6bPairTest`, `PairViewModelTest`, `RepairTest`, any `FingerprintCard`/Settings tests); a test
pinning the old look is updated with the reason in the report. Outlined field borders stay readable on the block colour (contrast ≥ 3:1
for the field outline per design.md §1; if not, stop and ask).

## Tests and verify
New `test/.../ui/pair/PairBlocksUiTest.kt`: real UI tests (render `PairContent` with states) — title is 28 sp `pcName`; scan button +
"or type it in" inside the scan block, the three fields + Continue inside the form block (block colour by pixel at 10 dp in from the
slot's left edge, as in W2e5); no `HorizontalDivider` in the pair screen; Continue / Pair full width and still call their action and are
disabled while busy; fingerprint actions stacked match-over-no-match, full width, each calls its own callback, disabled while busy;
401 state still shows the code error + help line; scan error still a polite live region. Each RED on a single one-line mutation in a scratch
copy of `android/` refreshed from the working tree; record results as they finish; several short runs.
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time waited with the
process tool, never left running. `PcStatusPollerTest` / `PcSwitcherTest` timing flakes (S43): report the text, rerun once.

## Stop and report if
The field contrast fails on the block colour, a text or control would have to be added/removed/reordered (other than the fingerprint
buttons stacking above), a shared component beyond `Block`/`BlockSlot` seems needed, or `FingerprintGrid` would have to change.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`, `docs/design.md`. Scratch `~/.hermes/profiles/pm/cache/scratch/w2f2/`
(copy `CHANGELOG.md` and `docs/quotes.json` beside it: the build reads them).

## Report → `docs/redesign-v3/runs/W2f2/build-report.md`
Change with `file:line`, deviations and kept board gaps, tests + single-mutation RED list, gate result.
