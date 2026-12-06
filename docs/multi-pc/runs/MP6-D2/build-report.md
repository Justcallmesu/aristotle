# MP6-D2 build report

## design.md changes
- §5 Components, after "Profile chip": added **PC chip**, **Switch sheet**, **Settings › Connection & PCs**, **Unpair one PC**, **Replace dialog**, **Rename PC**, **Ongoing notification**.
- §5 Banners: added "PC removed this phone" (Q157, Q164).
- §5 Error pages: one sentence that the Home head with the PC chip stays on list pages.
- §6 Icons: added `ic_computer` (fallback `ic_devices`).
- §7 unchanged (that edit was option B only). No B or C text in design.md.
- notes.md: one line added at the top. Nothing else changed.

## Indonesian pick
**"Sandingkan lagi"**. In `values-in/strings.xml` the stem "sandingkan" is used about 10 times (`conn_pair_again`, `pair_notice_*`, `pair_title`, `pair_action`, `conn_cert_body`...). "Pasangkan lagi" appears only in `settings_repair`, `repair_title` and `update_failed_certificate`. Use it for the banner and the Settings row button.

## PM to confirm
1. `settings_repair` and `repair_title` currently say "Pasangkan lagi". Aligning them to "Sandingkan lagi" is a strings change for the builder. design.md names no ID copy for it.
2. Notes call the Settings row button "Pair again", the same text as `conn_pair_again`. I wrote it as a button label and left the key choice to the builder.
3. Reconnecting / Hermes-down notification lines: notes gave no exact copy (only "carry the name"). The EN and ID wording is open.
4. Q163 (Replace with Add as a separate PC) has no board drawing. I made "Add as a separate PC" a `FilledTonalButton` between Replace and Cancel. This is my choice.
5. Status line "link not online: bare address" was kept from notes. The notes' "Connecting…" key is `pair_connecting`; I did not check it exists.
6. Q162 (Home mode per PC) is a behaviour note only, as briefed.
7. Not verified on a device: TalkBack, font scale 1.3, 393 dp (notes say the same).
