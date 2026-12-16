# W2D — wave 2 design board (mockups only, no app code)

Repo /home/justcallmesu/project/personal/Aristotle. Goal: an HTML board the user picks from, for the wave 2 screens (Q169): Settings
(+ its sub pages), sheets (bottom sheets across the app), Stocks (home, detail, alerts, track record, screener, brief), Pair, error/state
pages, Cron (list + form). Restyle them in the **same v3 language the user approved for Home and Chat**: same palette and fonts (user:
"this colour palette and font is good"), minimal, modern, soft corners, big titles, few large blocks instead of many small cards, no
divider lines, floating bar. Content and functions stay the same: this is a look change, not a feature change.

## Read first
- `docs/design.md` (binding v3 section for Home/Chat, tokens), `docs/redesign-v3/spec.md` (Q165–Q176, P1–P19).
- `docs/design/v3-redesign/mockups.html`: the approved board. Copy its CSS tokens, phone frame and layout conventions exactly.
- Every screen's real content from the code (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/{settings,stocks,pair,cron}/*`,
  `ui/StatePages.kt`, sheets = files with `Sheet` in the name, `android/app/src/main/res/values/strings.xml` for real labels). Never
  invent a row, setting or field; mock data must look realistic (IDX tickers like BBCA, BBRI; real setting names).
- Load skills `claude-design`, `antislop-ui`, `antislop-layoutmobile`.

## Output
`docs/design/v3-redesign/wave2-mockups.html` (self-contained, light + dark side by side like the approved board), and
`docs/design/v3-redesign/wave2-notes.md`: per screen what changes vs v2, and an inventory table screen → source file.
- Where a real layout choice exists (e.g. Settings as one long page vs grouped blocks; Stocks home layout; stock detail chart block;
  sheets: full-width vs floating), show **2 options (A/B) max**, recommended first, and list each choice in the notes as an open
  question with its consequence. Everything else: one design.
- Phone frame 360×800 dp like the approved board.
- Render it with the browser tool and look at every frame (light and dark) for overflow, clipped text, low contrast; fix before done.
  Save 2–3 screenshots to `docs/redesign-v3/runs/W2D/`.

## Rules
Edit only `docs/design/v3-redesign/wave2-*` and `docs/redesign-v3/runs/W2D/*`. Another worker edits Android code at the same time:
do not run Gradle, do not touch other files. No commits, no git checkout/restore/stash/reset. Shell: simple commands or script files,
no `bash -c`, heredocs, nested `$(...)`. Do not edit skills, memory or agent config.

## Report
Paths, list of screens covered, the open A/B questions, anything in the code you could not map.
