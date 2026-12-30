# W2g1 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2g1 diff on HEAD `deb3f5b`: `git diff android/` (`ui/cron/CronScreen.kt`,
`ui/theme/Type.kt`, `V3ThemeTokensTest.kt`) and new `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/cron/CronBlocksUiTest.kt`;
ignore `tickets.md`. Read `docs/redesign-v3/runs/W2g1/build-brief.md` (W2-Q2a look only: nothing added or removed) and `build-report.md`
(its `CronScreen.kt` line numbers were not re-checked by the worker). The PM runs Gradle now (markers `/*M136*/`..`/*M139*/` may appear
briefly in `CronScreen.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check (behaviour first, against `git show HEAD:<path>`)
1. Every list / job-page state (loading, problem, empty, offline, unscoped, warning, refreshing, legacy-unsafe, issue, busy, completed,
   paused, overdue, prompt cut): same texts, order, conditions, enabled states, callbacks; `BackHandler`, lifecycle effects, snackbar
   messages; DeleteDialog untouched.
2. The list is now **one `LazyColumn` item holding all rows** (keyed with `key(job.id)` inside a `Block`). Judge: pull-to-refresh still
   works, scroll position/state on update, performance for realistic job counts, TalkBack traversal (each row one `Role.Button`, Switch keeps
   `contentDescription = cron_active`, clickable areas/touch targets unchanged vs the old `ListItem`), recomposition when one job changes.
3. `NewJobBar` (`CronScreen.kt` ~:402): same visibility condition as the old FAB (HEAD :108), `Role.Button`, ≥ 48 dp target, label +
   decorative icon read once, bar tokens match `ui/components/FloatingBar.kt` (shape, height, colour, no elevation, insets); does it
   cover content (last row, job page) or the snackbar? Is it drawn over the form or job page by mistake? Gesture-nav and 3-button insets.
4. `BlockRow` replacing `ListItem`: semantics (merge, role), min heights (`Sizes.sessionRowHeight`, job page `listRowHeight`), padding at
   28 dp text like the pattern (`ui/stocks/StockDetailScreen.kt:266` `BlockSlot`, `ui/stocks/StocksHome.kt:210` `BlockItem`), no pills
   (`docs/design.md:126`), long names / large text at 360 dp.
5. `listTitle` in `Type.kt`: scales with app text size like its neighbours, registered where the others are; no other theme change.
6. Tests guard what they claim (20 in `CronBlocksUiTest.kt`): weak or source-only pins, untested claims (worker lists: bar/banner fill
   colours, ellipsis, quiet line padding). Report accuracy.

## Report → `docs/redesign-v3/runs/W2g1/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`, process substitution; no git checkout/restore/stash/reset.
