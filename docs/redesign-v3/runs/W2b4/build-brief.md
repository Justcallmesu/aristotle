# W2b4 — sheets and dialogs secure while the app lock is on (Q-AL1)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD after the W2b2 commit. Read spec row **Q-AL1** in
`docs/redesign-v3/spec.md`, `MainActivity.kt:58-94` (recents + onPause securing), `ui/lock/WindowSecure.kt` (reference-counted
`SecureOwners`, `SecureWhileShown`), `data/AppSettings.kt:68` (`appLock` StateFlow), `ui/components/FloatingSheet.kt` (`secure` →
`SecureFlagPolicy`), the W2b2 shared dialog component, `ui/chat/PromptSheetWindowTest.kt` (pattern: reads the dialog window's flags with
`LocalActivity = null`). Load `antislop-code`.

## Goal
While `settings.appLock` is on, every `FloatingSheet` and every shared dialog window has `FLAG_SECURE`, on every Android version. Lock off:
exactly today's behaviour (secret prompt stays secure by its own `secure` flag either way). Turning the lock on/off while a sheet is open
updates it.

## Also in this ticket (W2b2 review, `runs/W2b2/review-report.md`)
- **MINOR-1** `FloatingDialog.kt:52,55`: a tap in the 20 dp side gutter of a dismissable dialog must dismiss it again (as at HEAD before
  W2b2: the gutter is padding inside the full-width content root). Put the inset outside the touch target or handle the gutter tap so it
  routes through `onDismissRequest` only when `dismissOnClickOutside`. UI test taps inside the gutter (not at -50,-50), both settings.
- **MINOR-2**: a test pins a real dialog's dismiss rules: the Crash dialog ignores outside taps (`CrashDialog.kt:50`); RED by deleting
  that argument.
- **MINOR-3** `FloatingDialog.kt:32-33`, `FloatingDialogSourceTest.kt:49`: the dialog window uses soft input mode 0, so `imePadding()` is
  likely a no-op. Find out what really keeps the Rename field above the keyboard (javap the compose dialog / Robolectric window soft
  input mode); fix the KDoc and the pin to state the truth. If the field is not kept above the keyboard, make it so (e.g. adjustResize on
  the dialog window or `decorFitsSystemWindows = false` + `imePadding()`), with a test of whatever Robolectric can observe; device check
  goes to W2R.
- **NIT-1** `PairScreen.kt:56`: unused `DialogButton` import.

## Design constraints
- One source for "lock on" reaching the components (e.g. a CompositionLocal provided once near `AristotleApp`, or a parameter) — no
  per-caller plumbing through the 20+ call sites, no singletons read from inside the component.
- Policy: `SecureOn` when `secure || lockOn`, else `Inherit` (keep the M25-guarded mapping readable).
- Do not change `MainActivity.onPause` / recents behaviour or `SecureWhileShown`.

## Tests
- Robolectric (pattern `PromptSheetWindowTest`): lock on → a plain sheet's and a plain dialog's window is `FLAG_SECURE`; lock off → not;
  toggling while open updates. RED in a scratch copy of `android/` (never via git).
- Existing secret-prompt tests stay green.
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with
  the process tool.

## Rules
- No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies. Shell: simple commands or script files with plain
  bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config. `tickets.md`, `spec.md`,
  `docs/suggestions.md` are the PM's.
- Stop and report if: a `ModalBottomSheet`/dialog window cannot change its secure policy while open (say what does happen); any sheet or
  dialog is not on the shared components.

## Report → `docs/redesign-v3/runs/W2b4/build-report.md`
Change with `file:line`, tests + RED evidence, gate result, deviations.
