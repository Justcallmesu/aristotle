#!/usr/bin/env bash
# Commit MP6 (android + run docs + spec/board), push.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
if git status --porcelain | grep -v ' android/\|docs/multi-pc/' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP5 | Android: "Add a PC".*| MP4 | android | \)COMMITTED (gate GREEN, M24-M26 KILLED); review running (also covers MP3b) |$/\1DONE c41bb39 (review APPROVE incl. MP3b; MINOR 1-3 -> MP6b) |/; s/^\(| MP6 | Android UI per MP6-D.*| android | \)IN PROGRESS |$/\1COMMITTED (gate GREEN, M27\/M28 KILLED); UI review + MP6b fix round running |/' docs/multi-pc/tickets.md
grep -c 'DONE c41bb39\|M27\/M28 KILLED' docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc
git commit -q -m "android multi-pc MP6: PC chip under the mode switch on every Home page (Chats, Stocks, offline, error pages), switch sheet (one tap, last used, Add a PC), Settings > Connection & PCs list (Rename, Pair again, Unpair per row), unpair-one confirm naming the next PC (log line only for the last PC, P14), removal banner, rename dialog, Indonesian 'sandingkan' renames (P10), ic_computer (path verified against Material Symbols). PM gate GREEN, M27/M28 KILLED. Spec P17-P22, MP6b brief"
git push -q origin master
git log --oneline -1
git status --short
