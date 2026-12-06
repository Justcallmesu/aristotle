#!/usr/bin/env bash
# Commit MP3 (android + run docs + spec/board), push.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
if git status --porcelain | grep -v ' android/\|docs/multi-pc/' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP2b | Android: the link says which PC.*| MP2 | android | \)COMMITTED (gate GREEN, M17\/M18 KILLED); review on the commit running |$/\1DONE 2119b86 (review APPROVE, 4 MINOR -> MP4) |/; s/^\(| MP3 | Android data: per-PC drafts.*| MP2b | android | \)IN PROGRESS |$/\1COMMITTED (gate GREEN, M19\/M20 KILLED); review running |/; s/^\(| MP4 | Android: switch \/ forget per PC.*| MP2b, MP3 | android | \)TODO (deep) |$/\1IN PROGRESS (deep) |/' docs/multi-pc/tickets.md
grep -c "DONE 2119b86\|COMMITTED (gate GREEN, M19\|IN PROGRESS (deep)" docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc
git commit -q -m "android multi-pc MP3: drafts (pcdraft:<pc>:<sid>), connection history (pc stamped once on disk, per-PC view/clear/caps) and stock alerts (alerts_after/seen.<pc>) kept per PC; idempotent flag-less migrations in one edit per file at start before any reader (PcDataMigration), lazy draft migration under a lock, newer draft wins; orphan sweep of removed PCs' keys incl. used.<id>; v2.3.0 ConnectionLog reads the new lines. PM gate GREEN, M19/M20 KILLED. Also: MP2b review APPROVE, MP4 brief, spec P14/P15"
git push -q origin master
git log --oneline -1
git status --short
