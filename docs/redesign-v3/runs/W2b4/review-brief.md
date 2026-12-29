# W2b4 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2b4 diff on HEAD `82d9965` (`git diff`, `git status`, new
`ui/components/AppLockSecure.kt` + tests; ignore `docs/redesign-v3/tickets.md`). Read `runs/W2b4/build-brief.md` (incl. the PM
continuation: `SelectTextScreen` in scope, DropdownMenu popups out), `W2b4/build-report.md`, `runs/W2b2/review-report.md` (MINOR-1..3,
NIT-1 this ticket closes), spec row **Q-AL1** and `docs/v2-stocks/spec.md` Q51. The PM runs Gradle now (markers `/*M32*/`..`/*M35*/` may
appear briefly; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Security first:** with the lock on, every sheet/dialog/Select-text window is `FLAG_SECURE` on every API level, including when the
   lock flips while open; the secret prompt stays secure with the lock off (Q51); lock off otherwise = HEAD behaviour. Is there any window
   (Popup, DropdownMenu, a sheet or dialog created before `MainActivity`'s provider, e.g. the crash dialog or lock screen) that escapes the
   `CompositionLocal`? Is `staticCompositionLocalOf` right for a value that flips (recomposes the whole subtree — cost acceptable?)
   Verify the live re-apply claim in compose-ui bytecode (javap `~/.gradle/caches`).
2. `FloatingDialog` is now a full-screen edge-to-edge window with the block centred: scrim colour/dim unchanged? Gutter and above/below taps
   dismiss only when `dismissOnClickOutside`; taps on the block never dismiss; Back unchanged; TalkBack still reaches the dialog content and
   the system dismiss; status/nav bar icons legible over the dialog in both themes; `safeDrawing` padding keeps the Rename field above the
   keyboard (reason it through the bytecode; the builder's own IME UI test does not prove it).
3. Tests guard what they claim (`SelectTextWindowTest`, `CrashDialogDismissTest`, toggle tests, source pins incl. the single provider and
   the one allowed raw `Dialog(`); weakened old pins?
4. NIT-1 done; no unrelated changes.

## Report → `docs/redesign-v3/runs/W2b4/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
