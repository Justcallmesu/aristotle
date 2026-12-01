# Chat errors — board

Spec: `docs/chat-errors/spec.md`. Run decisions: `docs/chat-errors/decisions.md`. Gate: `bash docs/v1-tickets/gates.sh <run-dir>`
with `GATE_ONLY=android`.

| Id | Title | Depends | Side | Status |
|---|---|---|---|---|
| AE1 | Design pass: 2-3 options for all error pages (chat: busy / not found / unknown; list: Hermes not running, Hermes updated, certificate changed, list failed), light/dark, EN/ID | — | docs/design | DONE — user picked B (Q145) |
| AE2 | Keep Hermes' reason in the chat feed; reason → plain text mapping (EN/ID); busy auto-retry 15 s while visible+online (Q140, Q143) | — | android | DONE (with AE2b + AE2c, one commit) |
| AE2b | Fix round: MAJOR-1 (release own claim on cancel; no retry while an attempt is in flight), MINOR-1 test, MINOR-2 lazy job, NIT-4 "detik" | AE2 | android | DONE (in the AE2 commit) |
| AE2c | Third fix round (Q147): shortcut only on a confirmed subscription (removes the class), join on restart, release on timeout, tests; PM gate + mutation + focused deep re-review | AE2b | android | DONE — PM gate GREEN 1529; M5/M6 KILLED; re-review APPROVED-WITH-FINDINGS, race probe 0/400 (was 74/400) |
| AE2d | Watcher refusal must not drop a confirmed subscription (AE2c review MINOR-1: sudo/secret prompts hidden, no notification) + `ownClaim = false` in the shortcut branch (NIT-1) | AE2c | android | DONE (with AE2e, one commit) |
| AE2e | AE2d fix round: chat takes the claim before `resumed.subscribed` (`ChatFeed.kt:160`), test with the refusal answered first, NIT-1 KDoc, NIT-2 assertFalse | AE2d | android | DONE — PM gate GREEN; race test 0/20 (+ reviewer 0/200); M9 KILLED; review APPROVE |
| AE3 | New error-page style B for ALL error pages (4 list + 4 chat causes), LinkPath + shared layout, design.md §5/§7, AED2/AED3 (Q141, Q145, P2) | AE1 pick, AE2 | android | DONE — PM gate GREEN 1549; M8 KILLED; review PASS (0 blocker/major) |
| AE3b | AE3 review minors: stack on system × app text size, spacing per board, status word at tile bottom, body size decision, bar without end dot; NITs: remember tiles, busy tile colours, cue clock icon, ID "Segera mencoba lagi" | AE3 | android | DONE — PM gate GREEN; M10 KILLED; review PASS (3 NIT) |
| AE4 | Device check: busy chat on cachyos-asus-1 shows the busy page and opens by itself when the Desktop is done | AE3 | device | WAITING FOR USER (2.3.0 installed on both PCs 2026-12-01; phone updates from asus via Settings › About) |

## Deferred review findings
| Id | Finding | Target | Status |
|---|---|---|---|
| AED1 | AE2 NIT-1: `ChatBusyRetry` copies the visibility-gated start/stop skeleton of `BackgroundControl`; extract a shared helper | after 2.3.0 | TODO |
| AED2 | AE2 NIT-3: busy countdown updates state every second on the banner path where it is not shown | AE3 | TODO |
| AED3 | AE2 NIT-4 rest: "obrolan"/"percakapan" and "chat"/"conversation" mixed on the chat error page | AE3 (copy per design B) | TODO |
| AED4 | PRE-EXISTING (found by AE2b): a `session.resume` that TIMES OUT (no error body, link up) keeps its claim (`ChatFeed.kt:145`, same rule in `SessionWatcher`); the next attempt on that socket shows a loaded chat live without a confirmed resume. Same class as AE2 MAJOR-1. | AE2c | IN AE2c |
| AED5 | AE2b: a load that ends without publishing (link closed while the state stays Online) leaves the busy auto-retry waiting until the link changes or a manual Retry. Not reproduced. | review AE2+AE2b | DONE (AE2b review: no hang) |
| AED6 | PRE-EXISTING (AE2c review MINOR-2): Hermes drops the subscription while an open chat sits idle after a failed load; neither watcher nor chat clears the recorded id, so a later Retry shows it live without a subscription. Very rare, not reproduced. Fix: watcher releases on a replay gap even when the chat is open, only skips the resume. | after 2.3.0 | TODO |
| AED7 | AE3 review NIT: a snackbar covers the pinned error-page button while shown; list pages put the button above the bottom app bar (board has none). | after 2.3.0 (check on device in AE4 first) | TODO |
| AED8 | AE3 review NIT: `BusyRetry.kt:110` a loaded chat that became unloaded during the 15 s banner sleep would show no countdown for up to 15 s (no code path does this today). | after 2.3.0 | TODO |
| AED9 | AE2e review MINOR-1: when the watcher's refusal is answered first, nobody holds the claim until the chat's acceptance is handled; a prompt Hermes sends in that gap gets no notification (chat still shows it via `open_requests`; a ms-window can lose it until reconnect). Very unlikely. Fix: count resumes in flight per session, claim lapses only when the last one fails. | after 2.3.0 | TODO |
| AED10 | Test/doc NITs: `ChatWatcherRaceTest.kt:107-116` asserts without messages; `ChatFeed.subscribe` KDoc lacks the re-claim rule; LinkPath theme→effectiveScale wiring untested + `BASE_LABEL_SP` duplicates `Type.kt:86`; cue icon centred on a wrapped line; `TextStyle` per tile per recomposition. | after 2.3.0 sweep | TODO |

## Log
- 2026-12-01 Board opened. AE1 dispatched (std). AE2 dispatched in parallel (std; disjoint files: android vs docs/design),
  keeping the current LoadFailed layout so AE3 does the restyle after the pick.
- 2026-12-01 AE1 board done, user picked B. AE2 review CHANGES-REQUIRED (claim kept on cancel) -> AE2b (deep) -> review
  CHANGES-REQUIRED (Retry race 74/400, timeout, watcher in-flight) -> user Q147: third round AE2c (class fix) -> PM gate GREEN
  1529, mutants M1-M6 all KILLED, focused re-review APPROVED-WITH-FINDINGS (probe 0/400). AE2+AE2b+AE2c committed together.
- 2026-12-01 AE2d + AE3 built in parallel; PM gate GREEN 1549, M7/M8 KILLED. AE3 review PASS -> committed e27c406. AE2d review
  CHANGES-REQUIRED (refusal answered first, Hermes in-order dispatch PM-verified at tui_gateway/ws.py:583-594) -> AE2e.
  AE2e + AE3b (AE3 review minors; PM decision: body = bodyLarge) dispatched in parallel.
- 2026-12-01 AE2e review APPROVE, AE3b review PASS; committed d896d3c (AE2d+AE2e) and 2a05f38 (AE3b), pushed. All chat-errors
  build tickets done; next AE4 on the phone, then the 2.3.0 release (docs/desktop/tickets.md resume point).
