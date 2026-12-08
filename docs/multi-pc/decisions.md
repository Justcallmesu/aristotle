# Run decisions (multi-PC)

- 2026-12-01 User "sure" to "start the multi-PC discovery now, while you do the phone checks" (Q148). PM reading: discovery only;
  the P3/Q146 wording calls of chat-errors stay open (the reply did not answer them).
- 2026-12-01 MP0 is read-only; it writes only `docs/multi-pc/discovery.md`.
- 2026-12-01 User clarify answers: Q-A Home picker, Q-B none, Q-C per PC, Q-D forget only that PC, Q-E/F/G recommended -> Q149-Q155. PM: red-team (MP-RT, deep) before tickets, because MP3 migrates phone data.
- 2026-12-01 Red-team D1-D6 answered (all option 1) -> Q156-Q160. PM verified B1 in code. Board: MP2b (link carries pcId) and MP6-D (design pass) added; MINORs go into the briefs of the tickets that touch their code.
- 2026-12-01 User "sure" = start MP1, MP2, MP6-D in parallel (target release 2.4.0).
- 2026-12-06 User "just follow your recommendations" after the MP6-D picks table = recommended option on every row -> Q161 (A), Q162 (mode per PC), Q163 (Replace or Add separate), Q164 (board defaults). Does not start MP2b; its go stays with the user.
- 2026-12-07 User "do all" (after the status list) = run MP2b, MP3, MP4, MP5, MP6, MP7 autonomously under decisions Q148-Q164/P10-P13; per ticket: build -> PM gate + mutant -> commit -> review on the commit (in parallel with the next build); a review MAJOR = fix round before the dependent ticket. Release 2.4.0 (version, install) is NOT covered: ask the user when MP6 starts. New design questions -> spec open table; only tickets that need them wait.
- 2026-12-07 "do all" queue finished (all tickets committed, 570a8f3). Release 2.4.0 NOT done: waits for the user.
- 2026-12-07 User "release" = go for 2.4.0 (version 2.4.0, PM runs release.sh and installs on little-boy + cachyos-asus-1 like 2.3.0).
- 2026-12-07 User: asus laptop is broken, cannot turn on -> skip the asus install. Phone gets 2.4.0 by sideloading the APK; little-boy becomes the phone's PC via Add a PC; two-PC QA steps wait until a second PC exists.
- 2026-12-07 asus came back online (Tailscale); user asked to ssh-install. 2.4.0 installed on cachyos-asus-1: server 2.4.0 (b10a6f4) active, Hermes reachable, tray started, serves app 2.4.0 (20400) to the phone. Its LAN address is now 192.168.0.144 (was .129). Supersedes the "asus broken, skipped" line above.
