# RD1 — design pass: Home + Chat options board (redesign v3)

Repo: /home/justcallmesu/project/personal/Aristotle (Android app in `android/`, Kotlin + Jetpack Compose M3).
Read first: `PROJECT.md`, `docs/redesign-v3/spec.md` (Q165–Q172, the user's complaint and constraints),
`docs/design.md` (binding v2 design: palette, type, shapes, components, §7 rules),
`docs/design/v2/design-notes.md` + `docs/design/v2/mockups.html` (how the last board was built and what v2 chose).

## Goal
A clickable HTML options board that lets the user choose a new look for **Home** and **Chat**. The user finds the current app
(v2) rough: too busy (too many boxes, cards and lines), dated / "Material default", spacing and hierarchy off. He wants
**minimalistic, modern, cool**. Palette A and the fonts stay exactly as they are.

Reference he likes (principles only, never copy): Dribbble "Healthcare Telemedicine Mobile App Design" by Ronas IT.
Images: https://cdn.dribbble.com/userupload/47349919/file/acec890c39964bd0a8f7cf4cd42d23ac.png?resize=1600x and
https://cdn.dribbble.com/userupload/47349921/file/64e749b27d56c2cf18a7b4b34531e3c6.png?resize=1600x (look at them).
Principles to carry: near-black dark base (light mode on parchment), few large filled blocks instead of many outlined cards,
no divider lines, tight 4–6 dp gaps between blocks, one big light/regular-weight headline per block, quiet small
secondary text, high-contrast filled primary button, floating bottom bar with the active item as a filled square.
It has no chat screen: you design how that language applies to a chat.

## Deliverables (only these paths)
- `docs/design/v3-redesign/mockups.html` — the board (self-contained except Google Fonts + Material Symbols links, as v2 did).
- `docs/design/v3-redesign/design-notes.md` — per option: what changes vs v2, exact values mapped to Compose
  (`ColorScheme` roles from palette A only, `Typography` slots incl. any new display/headline sizes, `Shapes`, spacing
  tokens, which M3 components or custom composables build each piece), what the build would delete, slop score (claude-design
  ten tells) per option, and the list of open choices for the user as a numbered list with your recommendation.
- `docs/design/v3-redesign/shots/` — PNG screenshots of each option, light and dark, at 393 dp wide.
- If you use a src + build script, keep them in `docs/design/v3-redesign/` too (scratch is pruned).

## Board content
- Phone frames at 393 × 873 dp (CSS px = dp). Light and dark for every screen (Tweak).
- **Today** column: v2 Home C and Chat, redrawn from the v2 board, so the user compares against what he has.
- **Home: 3 compositions** (conservative / strong-fit / divergent), differing in composition, not colour. Real Home content:
  title words Chats | Stocks (Q92), PC chip + status line, profile avatar (Q76), live sessions (running · step N, needs approval),
  history by time, New chat, PC status card (Q78/Q79, battery/CPU/RAM). Read `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/`
  and `ui/pcs/` to see what data actually exists; draw only fields the app has (no invented metrics; claude-design pitfall 8).
- **Chat: 3 compositions**. Real states: user message, assistant markdown with a code block, the "N steps" folded work line
  and opened step rows, a running turn (verdigris live cue), an approval request, the composer idle and busy (Stop / Queue /
  Steer), the status stack (N Subagents / N Background), top bar with title + model. Read `ui/chat/` for real content.
- **Tweaks bar**: theme (light/dark), option per screen, language EN/ID for visible copy, and one toggle per Q172 conflict:
  (a) corners Soft (v2, no pills) vs Pill (reference), (b) block radius 20 vs 28, (c) bottom bar on/off for Home.
  Default every tweak to your recommendation. The board must look final with the bar hidden.
- Primary path clickable: Home → open a chat → expand steps → back.

## Hard constraints
- Palette A only (`docs/design.md` §1 values, `android/.../ui/theme/Color.kt`). No new colours, no pastel blocks; tonal
  surfaces from the existing `surfaceContainer*` roles. Verdigris (tertiary) only for live work; red only for errors/Deny/Stop.
- Fonts: Literata (titles), Atkinson Hyperlegible Next (UI), Atkinson Hyperlegible Mono (code). Type scale and weights may change.
- Q168: no gradients, glow, blur, decorative shadows, decorative motion. Only Compose-buildable effects.
- Touch targets ≥ 48 dp; no text under 11 sp; contrast ≥ 4.5:1 for text (check any new pairing, note it in the notes).
- Fewer boxes and lines is the point: every container and divider must earn its place; say in the notes what each option removes.

## Rules for you
- Do not edit anything outside `docs/design/v3-redesign/`. No code changes, no `docs/design.md` edits (the PM does that after the pick).
- Do not edit skills, memory or agent config. No commits, no pushes.
- Never `git checkout/restore/stash/reset`. Never broad `pkill`/`killall`; kill only PIDs you started (e.g. a local http server).
- Shell: each call one simple command, or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs,
  `{ ...; }` groups or nested `$(...)` (they wait for an approval nobody gives). Never retry a blocked command in the same form.
- Verify: open the board in the browser tool, check the console has no errors, screenshot every option light + dark into `shots/`,
  and look at the shots yourself before reporting.

## Report
Write `docs/redesign-v3/runs/RD1/report.md`: files created, per option a 3-line summary, slop scores, open choices (numbered,
recommendation first), what you could not verify. Stop and ask (in the report) if a constraint above makes a reference
principle impossible.
