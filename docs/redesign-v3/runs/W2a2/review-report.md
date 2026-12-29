# W2a2 review report (fresh context, read-only)

Scope: the W2a2 part of the uncommitted diff on HEAD (W2a + W2a2), checked against `W2a/review-report.md`, `W2a2/build-brief.md`, `W2a2/build-report.md` and spec W2-Q4 / P22.
I did not run Gradle and ignored the PM's `/*M17*/` and `/*M18*/` markers; none were present when I read `FloatingSheet.kt`.
Material3 and foundation behaviour comes from `javap` on the cached **material3-android 1.4.0**, **foundation-android 1.11.4** and **ui-android 1.11.4** aars. I ran nothing on a device.

## Verdict: APPROVE-WITH-FINDINGS

- No BLOCKER or MAJOR findings.
- The margin-tap fix is sound. Drag-to-dismiss, nested scroll and child clicks are unaffected, and the block still sits above the nav bar and the IME.
- The selected-row look and the session-sheet look are token-only, and the sheets' content and callbacks match HEAD.
- MINOR-1 to MINOR-3 are worth fixing or recording before the device pass. NITs are optional.

## Check 1: FloatingSheet.kt (M3 1.4.0)

| Question | Answer | Evidence |
|---|---|---|
| Above the nav bar and the keyboard? | **Yes, same as before.** M3 applies `contentWindowInsets` as `Column(fillMaxWidth().windowInsetsPadding(insets).graphicsLayer{…}.verticalScaleDown(…))` inside the sheet `Surface`. The Box (`:56`) applies the same `BottomSheetDefaults.windowInsets`, which is `safeDrawing.only(Top + Bottom)` and includes the IME, one level lower. The sheet `Surface` also has `consumeWindowInsets(WindowInsets(top = sheetOffset))`, so short sheets still get no top padding: the consumption is on an ancestor of the Box too. The only difference is that the inset padding now sits inside the predictive-back counter-scale layer, which has no practical effect. | `ModalBottomSheetKt$ModalBottomSheetContent$7.invoke` bytecode 45–191; `ModalBottomSheetKt` 1959–1978; `BottomSheetDefaults.getWindowInsets` |
| Does the Box steal drag-to-dismiss? | **No.** The sheet's `draggable` is a `DragGestureNode` whose down check is `isChangedToDown(requireUnconsumed = false)`, so a down consumed by the Box or the Block still starts a drag. The tap detectors never consume moves. | `DragGestureNode.processInitialDownState` |
| Nested scroll / long list? | **No change.** Child scrollers see events first (Main pass runs child→parent) and consume moves past slop, which cancels the ancestors' taps. A down on a flinging list is consumed on the Initial pass, so it neither taps the block nor dismisses. The `nestedScroll` connection stays on the M3 sheet `Surface`. | same |
| Taps meant for content? | **Not stolen.** Clickable children consume the down first. Neither the Block's nor the Box's `detectTapGestures` then starts, because `awaitFirstDown` requires an unconsumed down. | `TapGestureDetectorKt.processTapGesture` |
| Does the Block consume taps on empty space? | **Yes, and it has to.** The Block's M3 `Surface` adds `pointerInput(Unit) {}` with an empty body (`SurfaceKt$Surface$1$3$1`), which consumes nothing. Without `:62` an empty-space tap would reach the Box and dismiss. `a tap on empty space inside the block does not dismiss` therefore guards `:62`; no RED run was shown for that mutation, but this follows from the bytecode. Since the padding comes before the `pointerInput`, the block's hit area excludes the gutters. | — |
| `dismiss` action plus the scrim node: a duplicate announcement? | **No.** A custom action is not announced as a node; TalkBack lists it only in the actions menu of a focused node. The real risk runs the other way: see MINOR-2. | — |

## Check 2: SelectedRow.kt and its uses

- There is one look, `clip(shapes.medium)` + `secondaryContainer`, matching the board's `.rw.sel` (`wave2-style.css:49-50`). It uses tokens only.
- Rows using it: Switch PC (`SwitchSheet.kt:150`), Theme/ChoiceSheet (`SettingsSheets.kt:62`), Model (`ModelSheet.kt:321`) and Profile (`SessionSheets.kt:195`).
- The content colour is applied to the title and supporting text in Switch, Choice and Profile. Model applies it inline to its text and check icon (NIT-2). Radios stay `primary`, as in the board (`.rad.on`).
- Selection keys are unchanged (`selected`, `option == selected`, `current`). Profile rows only gain the fill; nothing becomes selected that wasn't before.

## Check 3: session sheets vs HEAD

- `ViewSheet`, `ProfileSheet` and `RowActionsSheet` have the same texts, order, callbacks (`closeView`, `closeProfiles`, `closeActions`, `selectProfile`, `retryProfiles`, `startRename`, `togglePin`) and roles.
- Chips: `onBlock` container, `secondaryContainer` / `onSecondaryContainer` when selected, `onSurface` label, SemiBold, no border. This matches the board's `.chip` / `.chip.on`. The 32 dp height deviation is justified by Q67 / `TouchTargetTest`.
- `ActionRow`: 12 dp outer + 12 dp inner keeps the icon on the 24 dp line, and the ripple is now clipped. This is look only.

## Check 4: tests and strings

- **FloatingSheetUiTest.** The margin, strip and inside tap offsets land where they claim (gutter 8 dp, Column top padding 20 dp). The exact bottom check (`:100`) discriminates. The dismiss test proves the semantics tree only (MINOR-2).
- **SwitchSheetTest pin change (`:95-98`): justified.** The title `Text` gained `color = selectedRowContent(selected)`, and the new pin still asserts `maxLines = 1` and the ellipsis. The row-scoped `.selectedRow(selected)` check replaces the old file-wide `onBlock` check (NIT-4).
- **FloatingSheetSourceTest.** The "Block reused" check is good. The "no own selected fill" check is narrow (NIT-2).
- **Strings.** `sheet_dismiss` is added at the end of both files with an English comment, which follows the file's convention for late additions. On the ID wording, see NIT-1.

## Findings

### MINOR-1: margin taps and the TalkBack dismiss close the sheet without the hide animation
`ui/components/FloatingSheet.kt:55`, `:63`

- **What happens.** Both paths call `onDismissRequest()` directly. The callers then drop the sheet from composition, so the dialog vanishes at once.
- **Why it matters.** In M3 1.4.0 the scrim, Back, the drag handle's actions and drag-to-dismiss all go through `animateToDismiss`: `scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }` (`ModalBottomSheetKt` lambda `$4$3` / `$7$6$5`). The brief asks for a margin tap that closes "like a scrim tap". Today a tap 4 dp from the block snaps shut, while a tap 20 dp away slides down.
- **Fix.** Hold the `SheetState` and a `rememberCoroutineScope()` in `FloatingSheet`, and route both paths through the same hide-then-dismiss lambda. The existing tests already `waitForIdle()`.

### MINOR-2: the TalkBack `dismiss` action is probably unreachable on a device
`ui/components/FloatingSheet.kt:63`; test `FloatingSheetUiTest.kt:129-136`

- **Why it is likely unreachable.** The action sits on the Block's node. That node is a non-merging container with children, no text and no click, so Compose does not mark it screen-reader-focusable, and TalkBack will not put focus on it. TalkBack's actions menu shows the actions of the focused node (a row), not its ancestors' actions.
- **What the test proves.** It finds the node via `keyIsDefined(Dismiss)` and invokes the action directly. That proves the semantics tree, not that a TalkBack user can reach the action.
- **What is left for TalkBack users.** The scrim's "Close sheet" node and Back still work, so this is no regression.
- **Next step.** Check with TalkBack on the device. If it is unreachable, either:
  - put the action on a node TalkBack focuses (e.g. the sheet heading, or a focusable labelled node as M3's handle does); or
  - drop it and record the scrim node + Back as the accepted path.

### MINOR-3: no test guards the moved insets
`ui/components/FloatingSheet.kt:50`, `:56`

- **The gap.** Robolectric runs with zero insets. Deleting `.windowInsetsPadding(BottomSheetDefaults.windowInsets)`, or setting `contentWindowInsets` back while keeping the Box padding (double insets), passes every test.
- **Why it matters.** The block would then sit under the nav bar and the keyboard (Model search). The PM mutations M17 and M18 do not cover this either.
- **Fix.** Add a source pin in `FloatingSheetSourceTest`:
  - `contentWindowInsets = { WindowInsets(0, 0, 0, 0) }` is present, and
  - exactly one `windowInsetsPadding(BottomSheetDefaults.windowInsets)` comes after the dismiss `pointerInput`.

  Or add a UI test with a non-zero inset, if the Robolectric setup allows it.

### NIT-1: the ID label differs from the scrim's
`res/values-in/strings.xml:1575`

- "Tutup lembar" sits next to Compose's own scrim label "Tutup sheet" (`ui-android` `close_sheet`), so TalkBack users would hear two names for the same close. EN is consistent: "Close sheet" both times.
- "lembar" is defensible ("lembar berbagi" in `crash_body`), but in this app it mostly means stock shares ("1 lot = 100 lembar").
- Consider "Tutup sheet".

### NIT-2: the selected look is not fully behind the helper
- `ui/chat/ModelSheet.kt:333`, `:342` colour the selected text and check icon with an inline `colors.onSecondaryContainer` instead of `selectedRowContent(current, …)`. The look is the same, but there are two sources.
- `FloatingSheetSourceTest.kt:68` catches only two exact strings. A new inline `background(colors.secondaryContainer)` would pass.

### NIT-3: KDoc contradicts P22
`ui/components/FloatingSheet.kt:34` says "Rows inside are 48-56 dp". P22 keeps two-line rows (Switch PC) at 64 dp.

### NIT-4: the test slice falls back silently
`SwitchSheetTest.kt:95`: if `private fun SwitchRow` is renamed, `substringAfter` returns the whole file and the row-scoped check silently becomes file-wide. Assert that the start marker exists first.

## Not verified
- No device, nav-bar inset > 0, IME, landscape, predictive back or TalkBack run.
- No screenshots.
- No Gradle run. The build report states the gate passed.
- The claims above come from bytecode and source reading.
