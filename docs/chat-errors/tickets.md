# Chat errors — board

Spec: `docs/chat-errors/spec.md`. Run decisions: `docs/chat-errors/decisions.md`. Gate: `bash docs/v1-tickets/gates.sh <run-dir>`
with `GATE_ONLY=android`.

| Id | Title | Depends | Side | Status |
|---|---|---|---|---|
| AE1 | Design pass: 2-3 options for all error pages (chat: busy / not found / unknown; list: Hermes not running, Hermes updated, certificate changed, list failed), light/dark, EN/ID | — | docs/design | DONE — user picked B (Q145) |
| AE2 | Keep Hermes' reason in the chat feed; reason → plain text mapping (EN/ID); busy auto-retry 15 s while visible+online (Q140, Q143) | — | android | DONE (with AE2b + AE2c, one commit) |
| AE2b | Fix round: MAJOR-1 (release own claim on cancel; no retry while an attempt is in flight), MINOR-1 test, MINOR-2 lazy job, NIT-4 "detik" | AE2 | android | DONE (in the AE2 commit) |
| AE2c | Third fix round (Q147): shortcut only on a confirmed subscription (removes the class), join on restart, release on timeout, tests; PM gate + mutation + focused deep re-review | AE2b | android | DONE — PM gate GREEN 1529; M5/M6 KILLED; re-review APPROVED-WITH-FINDINGS, race probe 0/400 (was 74/400) |
| AE2d | Watcher refusal must not drop a confirmed subscription (AE2c review MINOR-1: sudo/secret prompts hidden, no notification) + `ownClaim = false` in the shortcut branch (NIT-1) | AE2c | android | CHANGES-REQUIRED (review MAJOR-1: Hermes answers resumes in arrival order, so the watcher's refusal comes FIRST and the guard misses it; fix = chat re-claims before `subscribed`) -> AE2e |
| AE2e | AE2d fix round: chat takes the claim before `resumed.subscribed` (`ChatFeed.kt:160`), test with the refusal answered first, NIT-1 KDoc, NIT-2 assertFalse | AE2d | android | IN PROGRESS |
| AE3 | New error-page style B for ALL error pages (4 list + 4 chat causes), LinkPath + shared layout, design.md §5/§7, AED2/AED3 (Q141, Q145, P2) | AE1 pick, AE2 | android | DONE — PM gate GREEN 1549; M8 KILLED; review PASS (0 blocker/major) |
| AE3b | AE3 review minors: stack on system × app text size, spacing per board, status word at tile bottom, body size decision, bar without end dot; NITs: remember tiles, busy tile colours, cue clock icon, ID "Segera mencoba lagi" | AE3 | android | IN PROGRESS |
| AE4 | Device check: busy chat on cachyos-asus-1 shows the busy page and opens by itself when the Desktop is done | AE3 | device | TODO |

## Deferred review findings
| Id | Finding | Target | Status |
|---|---|---|---|
| AED1 | AE2 NIT-1: `ChatBusyRetry` copies the visibility-gated start/stop skeleton of `BackgroundControl`; extract a shared helper | after 2.3.0 | TODO |
| AED2 | AE2 NIT-3: busy countdown updates state every second on the banner path where it is not shown | AE3 | TODO |
| AED3 | AE2 NIT-4 rest: "obrolan"/"percakapan" and "chat"/"conversation" mixed on the chat error page | AE3 (copy per design B) | TODO |
| AED4 | PRE-EXISTING (found by AE2b): a `session.resume` that TIMES OUT (no error body, link up) keeps its claim (`ChatFeed.kt:145`, same rule in `SessionWatcher`); the next attempt on that socket shows a loaded chat live without a confirmed resume. Same class as AE2 MAJOR-1. | AE2c | IN AE2c |
| AED5 | AE2b: a load that ends without publishing (link closed while the state stays Online) leaves the busy auto-retry waiting until the link changes or a manual Retry. Not reproduced. | review AE2+AE2b | DONE (AE2b review: no hang) |
| AED6 | PRE-EXISTING (AE2c review MINOR-2): Hermes drops the subscription while an open chat sits idle after a failed load; neither watcher nor chat clears the recorded id, so a later Retry shows it live without a subscription. Very rare, not reproduced. Fix: watcher releases on a replay gap even when the chat is open, only skips the resume. | after 2.3.0 | TODO |

## Log
- 2026-12-01 Board opened. AE1 dispatched (std). AE2 dispatched in parallel (std; disjoint files: android vs docs/design),
  keeping the current LoadFailed layout so AE3 does the restyle after the pick.
- 2026-12-01 AE1 board done, user picked B. AE2 review CHANGES-REQUIRED (claim kept on cancel) -> AE2b (deep) -> review
  CHANGES-REQUIRED (Retry race 74/400, timeout, watcher in-flight) -> user Q147: third round AE2c (class fix) -> PM gate GREEN
  1529, mutants M1-M6 all KILLED, focused re-review APPROVED-WITH-FINDINGS (probe 0/400). AE2+AE2b+AE2c committed together.
