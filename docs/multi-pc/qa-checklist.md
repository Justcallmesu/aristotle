# Multi-PC: phone check with two PCs

For the user, on the phone, with the 2.4.0 debug or release build. PCs: **little-boy** and **cachyos-asus-1**, both running
the new server (the `pc.name` field comes from the 2.4.0 server; an older server shows the address instead of a name).
Sources for each expected result are in `docs/multi-pc/runs/MP7/build-report.md`. Nothing here was run on a device by the
builders: every result below is what the reports say the app should do, so a mismatch is a finding to report.

On a PC, `aristotle-server devices list` shows the paired phones with their ids; `aristotle-server devices revoke <id>`
removes one (the command text is in `server/internal/app/app.go:22-23`).

Start: the phone paired with little-boy only, one chat draft typed in a chat there (do not send it), the Home view on Stocks.

## A. Pair the second PC

1. **Add a PC.** Home: tap the PC chip (little-boy, with a caret) under "Chats Stocks". The sheet shows little-boy as the active row and an
   "Add a PC" row. Tap Add a PC, pair cachyos-asus-1 (code or QR from that PC).
   *Expected:* the pair form opens with the title "Add a PC"; after pairing you land on cachyos-asus-1's Home, and the chip reads
   cachyos-asus-1 (its host name, not an address). Back before pairing returns to the old page with nothing added.
2. **The two fingerprints differ.** Settings › Connection & PCs, on cachyos-asus-1: note the fingerprint. Switch to little-boy (step 3), note its fingerprint.
   *Expected:* the two fingerprints are different. (The spec assumed this; if they are equal, tell the PM: the same fingerprint means the second pairing is treated as the same PC.)
3. **Switch from Home.** Tap the chip, tap little-boy.
   *Expected:* the sheet closes, Home shows little-boy's chats, the chip reads little-boy, and its Home view is still Stocks (each PC remembers its own Chats/Stocks view; a new PC starts on Chats).

## B. Switching

4. **Chats and Stocks mode.** On each PC set a different view (little-boy Stocks, cachyos-asus-1 Chats). Switch back and forth from the chip in both views.
   *Expected:* the chip is under the "Chats Stocks" switch in both views and every switch is one tap; each PC returns to its own view.
5. **From an error page.** Stop the server on the PC you are on (`aristotle-server stop`), wait for the offline page on Home.
   *Expected:* the chip is still there; "Retry now" is inside the offline notice; tapping the chip and choosing the other PC works. Start the server again afterwards.
6. **Drafts per PC.** Type a draft in a chat on little-boy, switch to cachyos-asus-1, type a different draft in one of its chats, switch back and open both chats.
   *Expected:* each chat shows its own draft; neither is lost or swapped. Close and reopen the app, check again.
7. **Pins, profile, history.** Pin a chat and pick a different profile on each PC; open Settings › Connection & PCs on each.
   *Expected:* pins and the profile are each PC's own; the connection history lists only the active PC's lines.

## C. Notifications

8. **Only the active PC notifies.** Be on little-boy. Start a chat turn on cachyos-asus-1 from its own Hermes Desktop that needs an approval (or a stock alert on it).
   *Expected:* no notification on the phone. Switch to cachyos-asus-1: a pending approval then shows in its chat.
9. **Ongoing notification names the PC.** Pull down the shade.
   *Expected:* "Connected to <PC name> via …"; after a switch it names the new PC. With the server stopped it first reads "Reconnecting to <PC name>…" (or "Hermes isn't running on <PC name>" when only Hermes is down); once the link counts as offline it reads "PC offline since HH:MM", with no PC name.
10. **Alert raised on the other PC stays silent (Q156).** On little-boy, use a stock alert (own stop/target crossed, or a test alert) while you are on cachyos-asus-1. Switch to little-boy.
    *Expected:* no buzz, no "N new" badge; the alert is in Stocks › Alerts already marked seen.
11. **Notification of the old PC.** Leave a session notification posted, switch PC, tap it.
    *Expected:* the old PC's notifications are cleared on the switch; a leftover tap opens Home only.

## D. Removing a PC

12. **Unpair one PC.** Settings › Connection & PCs, expand cachyos-asus-1, tap Unpair.
    *Expected:* the dialog names cachyos-asus-1 and the next PC ("Aristotle then switches to little-boy.", or "Aristotle stays on <PC>." when you unpair the one you are not on), shows `aristotle-server devices revoke <id>` for that PC, and does not mention a debug log (that line only comes with the last PC, step 28). After Unpair only cachyos-asus-1 is gone; its drafts and pins are gone, little-boy's are untouched.
13. **The PC keeps the phone until revoked.** On cachyos-asus-1 run `aristotle-server devices list`.
    *Expected:* the phone is still listed. Run `aristotle-server devices revoke <id>` to remove it. Pair it again with Add a PC for the next steps.
14. **Revoke on one PC while on the other (Q157).** Be on little-boy. On cachyos-asus-1 run `aristotle-server devices revoke <id>` for this phone, then switch to cachyos-asus-1 (its token is dead, so it is removed). Repeat with the roles swapped: be on cachyos-asus-1 and revoke on it.
    *Expected:* when the active PC revokes the phone, the app moves to the other PC by itself and Home shows a banner "<PC> removed this phone" with Pair again and a dismiss button. Pair again opens "Add a PC". The removed PC's data is gone. (If revoking a PC you are not on does not show up until you switch to it, that is the known limit: the app only learns of it when it connects.)
15. **Last PC.** Repeat 14 with a single PC left.
    *Expected:* the pair screen with the notice "This phone was removed from the laptop. Pair it again.", as in 2.3.0.

## E. Rename, Replace, limits

16. **Rename.** Settings › Connection & PCs, expand little-boy, Rename; type "Desk", Save.
    *Expected:* the field has a counter (max 32) and Save is off until the text changes; the chip, sheet and list show "Desk". An empty field goes back to the PC's own name.
17. **Replace dialog.** Make one PC present a new certificate under the same name (reinstall it with its data removed so it makes a new certificate), then Add a PC and pair it.
    *Expected:* "Replace <name>?" with Replace, Add as a separate PC, and Cancel. Replace keeps that PC's drafts, pins, profile, Home view and history. Add as a separate PC gives two rows with a short fingerprint suffix (for example `· 4F2A`). Cancel stores nothing.
18. **Pair the same PC again.** Settings › Connection & PCs › Pair again on the row that is not active.
    *Expected:* the app switches to that PC first, then opens its re-pair form; afterwards its drafts and settings are still there.
19. **Add a PC at 8.** This is the costly step: every row needs its own certificate. The same certificate is the same PC, so re-adding the same two PCs only re-pairs their rows silently and never adds one. Ways to get rows: pair more PCs or VMs (each has its own certificate), or make a same-named PC present a new certificate each time (reinstall it with its data removed, as in step 17) and choose "Add as a separate PC" (step 17's dialog). From two PCs that means about six reinstalls to reach 8. With fewer PCs than that, skip this step and mark it "not tried on a device" (the cap is covered by unit tests only); the sheet and Settings show "Up to 8 PCs" only when 8 are stored.
    *Expected (at 8):* the sheet and Settings show "Up to 8 PCs" and Add a PC is disabled; pairing a stored PC again at 8 still works.

## F. Look and accessibility

20. **Large text.** Settings › Appearance: text size Large and the system font at its largest. Open Home, the sheet, Settings › Connection & PCs, the Unpair and Rename dialogs.
    *Expected:* nothing is cut off on the chip's PC name beyond an ellipsis, rows may wrap, buttons stay tappable (48 dp), the list below the chip still has room on a small screen and in landscape.
21. **Dark mode.** Switch to dark: chip outline, active row, banner and dialogs stay readable.
22. **Indonesian.** Language: Bahasa Indonesia.
    *Expected:* every new text is Indonesian; pair again reads "Sandingkan lagi"; the Replace dialog reads "Ganti <nama>?".
23. **TalkBack.** Turn it on. Check: the chip is announced as a button "Switch PC" with the PC's name; the sheet rows are announced as radio buttons ("1 of 2"); Settings rows say Expanded/Collapsed and "Active"; the banner is read when it appears; the rename counter reads "6 of 32". Focus is built (MP6b): opening the sheet puts focus on the active row, and closing the sheet in any way (tap outside, Back, picking a row) returns focus to the chip.
    *Expected:* focus lands on the active row when the sheet opens and on the chip after it closes; if it lands anywhere else, note where.

## G. Older check still open

24. **Chat errors AE4 (2.3.0).** Open a chat on cachyos-asus-1 that is busy in the Hermes Desktop there.
    *Expected:* the chat page says it is busy in the Hermes Desktop and opens by itself within ~15 s once the Desktop frees it. Do it once on each PC.

## H. Rollback (debug installs only)

25. **Older app.** Only if you want to test: `adb install -r -d` a 2.3.0 debug build over this one.
    *Expected:* it shows only the active PC; the other PCs are stored but invisible until 2.4.0 is installed again, then they are back. A release build cannot be downgraded.

## I. Wrong PC, namesakes, last PC (P18, P21-P23)

26. **Pair again answered by another PC (P21).** With little-boy and cachyos-asus-1 both stored: Settings › Connection & PCs › Pair again on little-boy. When the form opens, get a code (or QR) from cachyos-asus-1 and pair with that address instead.
    *Expected:* after the fingerprint step the form goes back to the entry step with "This is cachyos-asus-1, not little-boy"; the code field is empty (the code is spent, ask for a new one); both rows and all drafts and pins are intact, no third row. Pairing little-boy correctly afterwards re-pairs its row as in step 18.
27. **Two PCs with the same name (P22).** Needs two stored rows with one server name (step 17's "Add as a separate PC" gives them) and a third new certificate under that name (reinstall again, as in step 17). Add a PC and pair it.
    *Expected:* the dialog title is "Several PCs are called <name>" (not "Replace <name>?"), the text says to replace one from Settings › Connection & PCs, the block under it has only the "This PC …" line (no "On this phone" line), and there is no Replace button: only "Add as a separate PC" and "Cancel". Add as a separate PC gives three rows with fingerprint suffixes. Names that differ only in capitals ("Desk", "desk") count as the same name.
28. **Last-PC Unpair, progress line, Stocks offline (P23).**
    a. With one PC left, Settings › Unpair. *Expected:* the text does not say "Your other PCs stay paired"; it ends with "Aristotle then opens the pair screen." and "The debug log on this phone is cleared too." (With two or more PCs it is the other way round: the line "Your other PCs stay paired." is there and the debug-log line is not.)
    b. With two PCs, open Unpair on the active one. *Expected:* a thin progress line shows where "Aristotle then switches to …" will be, and Unpair is disabled until that line appears. It may be too quick to see on a fast phone; say so if you did not see it.
    c. Home on Stocks, stop the server on that PC. *Expected:* "Offline since HH:MM" appears once, in the PC chip's line. The market line under it shows only "Prices as of …" and "Retry now".
29. **Unreadable pairing banner (P18).** Not producible on a device: it needs a stored pairing the Keystore can never open again (a damaged or invalidated key), which a normal phone cannot be put into without tools. The banner title "<PC>'s pairing couldn't be read" and the forgetting are covered by unit tests only. Skip, mark "not producible".

## Result

Record pass/fail per number, and for any fail: PC, screen, what you saw. Send to the PM.
