# MP6-D — design pass: multi-PC on the phone (options board)

Repo `/home/justcallmesu/project/personal/Aristotle`. Nothing in the app changes in this ticket. Produce a self-contained HTML
options board so the user can pick how multi-PC looks (spec `docs/multi-pc/spec.md` Q149-Q160; red-team M8, m3, m11 in
`docs/multi-pc/runs/MP-RT/red-team-report.md`).

## Read first
- `docs/design.md` (binding tokens §1-§5, §7 "Do not"; §5 now includes the style-B "Link path" error pages).
- Format and quality bar: `docs/design/chat-errors/options.html`, `notes.md`, `options-src/` (src + build pattern), `shots/`,
  and how AE1 made the screenshots: `docs/chat-errors/runs/AE1/build-report.md`.
- Real screens (read only): Home `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/` (the PC line,
  status card, Chats/Stocks mode switch, offline/connection pages), Settings › Connection
  (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/settings/`), pairing `ui/pair/`, strings in
  `android/app/src/main/res/values/strings.xml` and `values-in/strings.xml`.
- Load the `claude-design` and `antislop-ui` skills; follow both.

## The problem to solve (M8)
Q149 says "tap the PC name on Home to switch". Today the PC line is hidden in Stocks mode, sits behind the status card, and is
replaced while offline; error pages have no way to switch. Find ONE stable place that works in every Home state.

## States every option must show (light + dark; EN for all, ID for at least the switch sheet and the banner)
1. Home, Chats mode, online, 2 PCs paired — where the active PC name sits and that it is tappable.
2. Home, Stocks mode — the same control.
3. Home while the active PC is offline / an error page (style B) — the user can still switch PCs from here.
4. The switch sheet: 3 PCs (little-boy active, cachyos-asus-1, a third one), each with name + a small address/last-seen line,
   "Add a PC" at the bottom. Switching is one tap (Q149). Show what happens right after a tap (brief "Connecting to …").
5. Settings › Connection & PCs: the PC list (active badge), per PC: Rename, Pair again, Unpair (Q152), plus Add a PC.
6. Unpair-one confirm: says only this PC is forgotten on the phone and the PC keeps the phone until revoked there (Q152;
   show the revoke hint the current Unpair text uses).
7. Banner after an automatic switch (Q157): "<PC> removed this phone" + Pair again + dismiss.
8. "Replace little-boy?" dialog on Add a PC with a known name but a new certificate (Q160).
9. Rename: the server name stays visible as a hint; long names ellipsize at ~32 chars; two equal names get a short fingerprint
   suffix (red-team m3).
10. App text size Large (stacking/ellipsis behaviour of the PC control).

## Options
2-3 directions, e.g. A: PC chip in the top app bar (all modes); B: PC name as the top bar title with a dropdown caret;
C: your own. For each: where it lives, how it survives every state above, its cost (which current composables move), risks.
Mark your recommendation and why.

Also list for the user (as open questions in `notes.md`, not decided by you):
- m11: Home mode (Chats/Stocks) global as today, or remembered per PC?
- Whether the ongoing "Connected" notification shows the PC name (recommended yes).

## Output
`docs/design/multi-pc/options.html` (self-contained), `docs/design/multi-pc/notes.md` (per option: mapping to Compose
components/tokens, copy EN+ID, a11y notes incl. TalkBack labels, contrast numbers for any new token), source in
`docs/design/multi-pc/options-src/`, screenshots `docs/design/multi-pc/shots/opt-<x>-<light|dark>[-id].png` plus a
`board-top.png`. Report: `docs/multi-pc/runs/MP6-D/build-report.md`.

## Files you may create/edit
`docs/design/multi-pc/**`, `docs/multi-pc/runs/MP6-D/**`. Nothing else. NOT yours (parallel workers): `server/**`,
`android/**`, `docs/protocol.md`, `CHANGELOG.md`.

## Hard rules
No Gradle runs (another worker owns the Android build). Never git checkout/restore/stash/reset/commit/push. Shell: one simple
command per call or a script file run with plain `bash /abs/path.sh`; no `bash -c`, heredocs, `{ }` groups, chained `$(...)`.
Kill only PIDs you started (e.g. a local http server for screenshots). No installs (use what AE1 used; if it is missing, stop and
say so). Do not edit skills, memory or agent config. Scratch: `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp6d/`.
