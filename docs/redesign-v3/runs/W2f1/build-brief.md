# W2f1 — State pages onto the wave-2 look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `1b0571b`. Read `PROJECT.md`, `docs/design.md` §5 "Error pages"
(:453-:470) and :496 (AE3 link-strip exception), `docs/redesign-v3/spec.md` (**W2-Q1a/W2-Q2a** look only in both directions: nothing
added or removed; where the board draws something the code lacks, keep the code and list the gap), `docs/design/v3-redesign/wave2-notes.md`
:19 ("State pages: left-aligned Literata headline, reason, one filled action; strip above the headline; no icon above the headline").
Board reference only: `docs/design/v3-redesign/wave2-pair.py` `state_page` :45, pages :49-:76, notes :102-:103 ("Headline Literata
28, reason 16 sp muted, the single filled action ... left aligned from the top").

Code: `ui/components/ErrorPage.kt` (one layout for every error page; callers `ui/sessions/ConnectionPage.kt:87` list pages and
`ui/chat/ChatScreen.kt:921` chat pages — both change together, that is intended: design.md "one layout serves every page"),
`ui/StatePages.kt` `CredentialsUnavailablePage` :37 (Can't open the pairing). Page title style in wave 2 = `AristotleTextStyles.pcName`
(Literata 28/36, `theme/Type.kt:182`, used by `components/SubPageTopBar.kt:43`). Load `antislop-code`, `antislop-ui`,
`antislop-layoutmobile`.

## Scope
- `ErrorPage` title: `headlineSmall` (Literata 24) → `AristotleTextStyles.pcName` (Literata 28). Keep heading + polite live region,
  the strip-to-title 28 dp gap, body `bodyLarge` muted, cue line, details caption, the bottom-pinned full-width action.
- `CredentialsUnavailablePage`: same title style; align its layout to `ErrorPage`'s (same start/end/top padding and title→body gap,
  body `bodyLarge` muted like `ErrorPage`, Retry now full-width filled, Pair again full-width text button under it). It has no link
  strip (the board draws none) — keep none. No new shared component: if sharing code with `ErrorPage` needs one, stop and ask.
- Nothing else. Explicitly **kept** (list in the report as board gaps): 4505 "Check again" stays `FilledTonalButton` (design.md :459
  decides it; the board draws filled); list pages keep the Phone / Server / Hermes strip (board sample shows Phone / Hermes / Chat);
  board "ei" lines vs our cue/details lines; the action stays pinned at the bottom (design.md thumb zone) where the board stacks it
  under the text; `BlankPage` unchanged.

## Invariants
Every text, order, action, enabled state, `ErrorAction` mapping, cue/countdown behaviour, TalkBack (title heading + only live
region; strip one spoken node) unchanged. No string, ViewModel, navigation change. Existing tests keep passing (`ErrorPageTest`,
`ConnectionPageSpecTest`, `ChatRd5cSourceTest`, `PcChipTest`); a test pinning the old style is updated with the reason in the report.

## Tests and verify
- Extend `ErrorPageTest.kt` (or a new `StatePagesBlocksUiTest.kt` beside it under `test/.../ui/components/`): real UI tests that the
  title renders in Literata 28 (font size 28 sp at scale 1, via text layout result as in W2e4 colour tests), stays a heading and the only
  live region; `CredentialsUnavailablePage` title same size, heading, Retry/Pair again click their callbacks, both full width, Retry
  above Pair again; body muted. Each RED on a single one-line mutation in a scratch copy of `android/` refreshed from the working tree;
  record as they finish; short runs.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time waited with
  the process tool, never left running. `PcStatusPollerTest` / `PcSwitcherTest` timing flakes (S43): report the text, rerun once.

## Stop and report if
A text would wrap so the page needs a different layout, a shared component seems needed, or anything must be added or removed.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`, `docs/design.md`. Scratch `~/.hermes/profiles/pm/cache/scratch/w2f1/`
(copy `CHANGELOG.md` and `docs/quotes.json` beside it: the build reads them).

## Report → `docs/redesign-v3/runs/W2f1/build-report.md`
Change with `file:line`, deviations and kept board gaps, tests + single-mutation RED list, gate result.
