# MP7 build report: multi-PC docs

Docs only; no code, no Gradle, nothing committed.

## Edits
- `docs/spec.md`: Q25 (`:92`) gains "Superseded for multi-PC by docs/multi-pc/spec.md Q148-Q164 (2.4.0)"; Out of scope (`:38-39`) drops "multiple PCs (later)" and points to docs/multi-pc/spec.md; Q60 (`:128`) now lists the PCs (add, rename, pair again, unpair one) and says switching is from the PC chip on Home. The brief listed "switch" under Settings, but Q149 and MP6 report item 3 (Settings has no Switch action) say otherwise, so I wrote the true version.
- `CHANGELOG.md` `[Unreleased]`: 5 Added + 5 Changed `Phone:` bullets, the existing `Server:` bullet kept (see below). No Fixed section: nothing user-visible was a bug fix in a release.
- New `docs/multi-pc/qa-checklist.md`: 25 numbered checks with expected results.

## CHANGELOG bullets (verbatim)
Added
- Phone: You can pair several PCs with one phone. Tap the PC name on Home to switch to another PC in one tap, or choose Add a PC there (up to 8) to pair one more. Settings › Connection & PCs lists your PCs, where you can rename one, pair it again or unpair it.
- Phone: Each PC keeps its own things: your chat drafts, pinned chats, the profile you picked, the Home view, Chats or Stocks, the connection history and the stock alerts. Switching PC never mixes them, and pairing the same PC again keeps them.
- Phone: A PC's name now comes from the PC itself (its host name). You can give it your own name, and two PCs with the same name are told apart by a short code.
- Phone: Pairing a PC you already know with a new certificate asks "Replace <name>?". You can replace it and keep its settings, or add it as a separate PC.
- Phone: When a PC removes this phone, or its pairing can no longer be read, Aristotle moves to another PC and shows a note on Home with Pair again.

Changed
- Phone: Only the PC you are on sends notifications. Stock alerts that another PC raised while you were away stay silent when you switch back and show as already seen.
- Phone: The ongoing notification names the PC, for example "Connected to little-boy via Tailscale".
- Phone: Unpair now removes only the PC you pick, and tells you which PC Aristotle goes to next. The PC keeps this phone in its list until you revoke it there with `aristotle-server devices revoke <id>`.
- Phone: Retry now moved into the offline notice on Home. Pair again on an error page now re-pairs that PC and keeps its settings.
- Phone: If you go back to an older version of the app, it shows only the active PC; the other PCs come back when you install this version again. This applies to debug installs only; the released app cannot be downgraded.

Server (kept, unchanged text)
- Server: `GET /v1/me` and the pairing reply now carry the PC's short host name (`pc.name`), so the phone can show it and spot a known PC behind a new certificate. Older phones ignore it.

## Sources per claim
- Several PCs, switch from chip, Add a PC, max 8: spec Q149; MP6 report items 1-2, `MAX_PCS = 8` (MP5 report).
- Settings list: rename / pair again / unpair: MP6 report item 3.
- Per-PC drafts, pins, profile, Home view, history, stock alerts; same PC again keeps them: spec Q151, Q153, Q162; MP3/MP5 reports (carry-over); MP4 item 7.
- PC name from the PC, own rename, suffix: Q154; MP6 item 6.
- Replace dialog: Q160, Q163; MP5 Part B item 3.
- Removed by PC / unreadable -> other PC + banner + Pair again: Q157, P18, P19; MP4 item 4; MP6 item 5.
- Only the active PC notifies; switch-back silent: Q150, Q156, Q158; MP4 items 2.
- Ongoing notification names the PC: Q164, P11; MP4 item 8.
- Unpair removes one PC, names the next one, PC keeps phone: Q152, Q164; MP6 item 4. Revoke command: `server/internal/app/app.go:22-23`.
- Retry now in the offline notice: MP6 item 1. Home Pair again re-pairs that PC: MP4 "One-PC behaviour" 4, Q160.
- Rollback line: spec §5 risks (rollback, debug-only downgrade).
- Checklist fingerprint assumption: spec §5 ASSUMED line; AE4 busy chat: CHANGELOG 2.3.0, tickets U-AE4.

## Not verified / notes
- Nothing was run on a device; all expected results come from the reports and specs. MP6b (the UI fix round) was still running, so a MP6b change could alter checklist wording (the sheet focus behaviour, the head height).
- Checklist item 17 (how to make a PC present a new certificate) and item 19 (reaching 8 PCs) are my suggestions, not from a report.
- Checklist item 14's last sentence (a revoke on a PC you are not on shows only when you connect to it) is my reading of MP2b/MP4, not something the code was read for.
- The What's new build reads `Phone:` lines only (`android/app/build.gradle.kts:34-70`); `[Unreleased]` is dropped until a release heading is added, so the PM's What's new tests are not affected by these bullets.
- Not touched: `docs/multi-pc/tickets.md` (MP7 still says TODO), `docs/design.md`.
