# W2f2 fix round (review `runs/W2f2/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2f2/build-brief.md`. Start only when the PM says the PM gate has finished.
Append a "Fix round" section to `runs/W2f2/build-report.md` and correct the test count everywhere in the report (it says 20).

1. **MAJOR (main code, the only main-code edit allowed):** remove `heading()` from the pair title (`PairScreen.kt:179`, and its now-unused
   imports). Add a test that the pair title is **not** a heading (W2-Q2a: HEAD had none); fix the report's contradiction (line 12 vs :64).
2. **MINOR gap test (`PairBlocksUiTest.kt:192`):** sample the 8 dp gap itself (a pixel midway between the scan block's bottom and the form
   block's top, horizontally at the slot's centre) and assert page colour, not block colour; RED when the gap is removed.
3. **MINOR busy claims (:212, :228):** either assert the busy state the names promise (Continue / Pair disabled while busy) or rename.
4. **MINOR fingerprint panels (:294):** cover the typed case (`FingerprintConfirmed`) too, and assert the `onBlock` fill of both panels
   by pixel (differs from the block colour).
5. **MINOR Scan:** a test that Scan calls `onScan` and is disabled while busy.
6. **NIT:** extend the no-divider source pin to `FingerprintCard.kt`.

Each new or changed test RED on a single one-line mutation (one line only, check your `sed` pattern matches exactly one line) in the scratch
copy refreshed from the working tree; results recorded as they finish; several short runs. Full gate once at the end. Stop and report if any
other main-code change is needed.
