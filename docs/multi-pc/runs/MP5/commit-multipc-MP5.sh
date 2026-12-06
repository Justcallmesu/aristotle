#!/usr/bin/env bash
# Commit MP5 (android + run docs + spec/board), push.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
if git status --porcelain | grep -v ' android/\|docs/multi-pc/' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP5 | Android: "Add a PC".*| MP4 | android | \)IN PROGRESS (+ Part A: MP4 review 1-4) |$/\1COMMITTED (gate GREEN, M24-M26 KILLED); review running (also covers MP3b) |/; s/^\(| MP6 | Android UI per MP6-D.*| android | \)TODO |$/\1IN PROGRESS |/' docs/multi-pc/tickets.md
grep -c 'M24-M26 KILLED\|^| MP6 .*IN PROGRESS' docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc
git commit -q -m "android multi-pc MP5: Add a PC while paired (cap 8), same fingerprint = re-pair of that row, same name + new certificate asks Replace / Add as a separate PC / Cancel, full carry-over on re-pair (profile, pins, Home views, home mode, rename, drafts, history: copy -> save -> delete), SaveResult (Saved/Cancelled/Refused), Keystore-page Pair again keeps the PC's data; Part A (MP4 review): alerts_active makes the Q156 catch-up survive restarts, switch wiring in PcSwitchWiring (tested), removal lock checks, unreadable next PC announced. PM gate GREEN, M24/M25/M26 KILLED"
git push -q origin master
git log --oneline -1
git status --short
