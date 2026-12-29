# W2c4 fix round (review `runs/W2c4/review-report.md`) — same uncommitted tree

1. **MINOR-1 (TalkBack regression, must fix):** the fee field's help/error text is read with the field again, as on HEAD. Preferred:
   `BasicTextField` + `TextFieldDefaults.DecorationBox` with `FieldFrame` as the container and the help text in `supportingText`. If that
   is not workable, set the field's `error(...)` semantics to the range text and hide the sibling text from TalkBack. Test: the fee field's
   own semantics node carries the range text when the value is invalid (must fail on the current tree).
2. **MINOR-2:** a `FeesBlock` test types an invalid value (e.g. `5`) and asserts the range text and the error colour on the frame edge;
   a second asserts the primary ring on focus (covers the stock search field's shared ring). RED: delete `FieldFrame.kt:20` (error ring)
   and, separately, the focus-ring line, in a scratch copy.
3. **NIT-1:** a disabled fee field with an invalid value shows no error look (`error = bad && enabled`), as on HEAD. Test optional.
4. **NIT-2:** rename the fee-notch test so it claims what it guards (the filled top band under the label).

Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0. Same rules as the W2c4 brief.
Append a "Fix round" section to `runs/W2c4/build-report.md` (change, tests, single-mutation RED, gate).
