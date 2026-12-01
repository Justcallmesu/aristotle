# AE1 — design pass: error pages (options board)

## Goal
Produce a self-contained HTML options board with 2-3 visual directions for Aristotle's error pages, so the user can pick
one (spec `docs/chat-errors/spec.md` Q141, Q143, Q144). Nothing in the app changes in this ticket.

## Read first (real files)
- `docs/design.md` (binding tokens: §1 palette A, §2 type, §3 Soft shapes, §4 spacing/elevation/motion, §5 components incl.
  "Connection pages" and "Banners", §7 "Do not"). The current pages follow §5 "Connection pages"; the user finds them plain
  and wants them "beautiful". Your options REPLACE that §5 form, but must stay inside the palette, type and shape tokens unless
  an option explicitly proposes a token addition (then list it in the notes with light/dark contrast numbers).
- `docs/design/design-notes.md` and one earlier board for format and quality bar: `docs/design/v2/stocks.html`,
  `docs/design/v2/stocks-notes.md`, `docs/design/v2/stocks-src/` (src.html + build.py pattern).
- Current code of the pages (read only): `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/ConnectionPage.kt`
  and `LoadFailed` in `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatScreen.kt:808-818`; current
  copy in `android/app/src/main/res/values/strings.xml` and `values-in/strings.xml` (grep `conn_4503`, `conn_4505`,
  `chat_load_failed`, and the CertificateChanged / ListFailed strings used in ConnectionPage.kt).
- Load the `claude-design` skill (process and taste) and the `antislop-ui` skill; follow both.

## States the board must show (each option shows ALL of them)
Session-list pages (replace the list, top bar stays):
1. Hermes isn't running (4503) — Retry now; the app also retries quietly every 10 s.
2. Hermes was updated (4505) — Check again.
3. PC certificate changed — Pair again (read ConnectionPage.kt for its real meaning and copy).
4. Session list failed to load — Retry.
Chat page (inside the chat screen, top bar with the chat title stays):
5. Busy elsewhere (`runtime_coordination_required`): "This chat is busy in the Hermes Desktop on <PC name>." The app retries by
   itself every 15 s while the page is visible and opens the chat when it succeeds; a manual Retry stays (Q143). Show how the
   auto-retry is communicated (e.g. "Trying again in 12 s", or a calm progress cue) without endless decorative motion.
6. Chat not found (`not_found` / 4007) — the chat may have been deleted on the PC; Back to chats.
7. Unknown failure — plain sentence + the technical detail (e.g. `session.resume failed: 4001 invalid_params`) available but
   secondary (collapsed "Details" or small mono line), Retry.
Write the copy for every state in English AND Indonesian (UI copy rules: plain, cause + the one fix, no blame, no emoji, no
exclamation marks). Use a realistic PC name `cachyos-asus-1` and real-looking codes; no invented numbers beyond those.

## Board requirements
- 2 or 3 genuinely different directions (e.g. layout/hierarchy/illustration-or-icon use/where the action sits), each with a
  one-line rationale and its trade-off. Recommend one first.
- Phone frame at 393 x ~850 dp; light AND dark for each option; an EN/ID switch (or both shown).
- Accessible: text contrast >= 4.5:1, touch targets >= 48 dp, action in the thumb zone; state the numbers for any new colour.
- Self-contained file, no network fonts/CDNs (follow the v2 board approach). Verify it renders: open it in a headless browser
  (the `browser_exec` tool if you have it, otherwise any local headless chromium) and save PNG screenshots of each option
  (light + dark) under `docs/design/chat-errors/shots/`. Look at the shots and fix anything clipped or overlapping.
- Notes file: per option, how it maps to Compose Material 3 (which components, tokens, spacing), what in `docs/design.md` §5 it
  would replace (proposed replacement text for the "Connection pages" paragraph), and the strings list (key, EN, ID).

## Files you may create/edit
Only under `docs/design/chat-errors/` : `options.html`, `options-src/` (src + build script if you use one), `notes.md`, `shots/`.
Nothing else. Write your report to `docs/chat-errors/runs/AE1/build-report.md`.

## Hard rules
- Do not edit app code, `docs/design.md`, specs, boards, skills, memory or any agent config. Propose text in the notes instead.
- Never `git checkout/restore/stash/reset`, never commit or push.
- Shell: each terminal call one simple command, or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs,
  `{ ...; }` groups or chained `$(...)` one-liners (they hang on an approval prompt nobody answers). Never retry a blocked command
  in the same form.
- Never broad `pkill`/`killall`; kill only PIDs you started (e.g. a local http server).
- No installs (no npm -g, pacman, pip install). If a needed tool is missing, say so in the report.

## Stop and ask (write it in the report and stop) if
- The design tokens make a requirement impossible (e.g. contrast), or the real meaning of a page kind in ConnectionPage.kt differs
  from this brief.

## Report (`docs/chat-errors/runs/AE1/build-report.md`)
Files created; the options with one-line rationale each and your recommendation; screenshot paths; how you verified rendering;
contrast numbers for any new colour; open questions for the user.
