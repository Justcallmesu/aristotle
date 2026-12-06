#!/usr/bin/env bash
# Commit MP4 (android + run docs + board), push.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
if git status --porcelain | grep -v ' android/\|docs/multi-pc/' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP3 | Android data: per-PC drafts.*| MP2b | android | \)COMMITTED (gate GREEN, M19\/M20 KILLED); review running |$/\1COMMITTED 84fe6a9; review CHANGES-REQUIRED (MAJOR-1 re-pair loses drafts, PM-verified) -> MP3b |/; s/^\(| MP4 | Android: switch \/ forget per PC.*| MP2b, MP3 | android | \)IN PROGRESS (deep) |$/\1COMMITTED (gate GREEN, M21\/M22 KILLED); review running |/' docs/multi-pc/tickets.md
grep -c "MAJOR-1 re-pair loses drafts\|M21\/M22 KILLED" docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc
git commit -q -m "android multi-pc MP4: switch and forget per PC (PcSwitcher: switchTo/remove/nextAfterRemoving/pcs/active id, removal notice, re-pair routing), PcNames, HomeModes per PC; on every active-PC change the old PC's notifications/router/stock tray clear and the new PC's stock backlog is marked seen (Q156/Q158); revoke delivered as a non-conflated event; five forget callers remove only their PC (debug log kept unless last PC, P14); watcher keyed by PC; LAN search cancelled on switch; service survives another PC's revoke; notification taps carry pcId; ongoing notification names the PC. PM gate GREEN, M21/M22 KILLED. Also: MP3 review CHANGES-REQUIRED -> MP3b"
git push -q origin master
git log --oneline -1
git status --short
