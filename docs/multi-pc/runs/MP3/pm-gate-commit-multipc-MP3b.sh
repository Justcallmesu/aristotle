#!/usr/bin/env bash
# MP3b: PM android gate, mutant M23 (re-pair does not copy drafts); if GREEN + KILLED, commit + push.
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
A=$R/android/app/src/main/java/io/github/justcallmesu/aristotle
cd "$R"
mkdir -p docs/multi-pc/runs/MP3/pm-gate-b
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP3/pm-gate-b; g=$?; echo "gate exit $g"
cd "$R/android"
echo "== M23 re-pair skips the draft copy"
bash "$M" "$A/data/PcRecords.kt" '70s#withContext(io) { drafts.copy(old, paired.pcId, durable = true) }#Unit // M23#' 'Unit // M23' ./gradlew --no-daemon testDebugUnitTest --tests '*RepairTest' --tests '*PcRecords*'; m=$?; echo "M23 exit $m"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
cd "$R"
if [ "$g" != 0 ] || [ "$m" != 0 ]; then echo "NOT COMMITTING"; exit 1; fi
if git status --porcelain | grep -v ' android/\|docs/multi-pc/' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP3 | Android data: per-PC drafts.*| MP2b | android | \)COMMITTED 84fe6a9; review CHANGES-REQUIRED (MAJOR-1 re-pair loses drafts, PM-verified) -> MP3b |$/\1DONE 84fe6a9 + MP3b (re-pair carries drafts + history; gate GREEN, M23 KILLED) |/; s/^\(| MP4 | Android: switch \/ forget per PC.*| MP2b, MP3 | android | \)COMMITTED (gate GREEN, M21\/M22 KILLED); review running |$/\1DONE 8278c94 (review APPROVE, 4 MINOR -> MP5 Part A) |/; s/^\(| MP5 | Android: "Add a PC".*| MP4 | android | \)TODO |$/\1IN PROGRESS (+ Part A: MP4 review 1-4) |/' docs/multi-pc/tickets.md
grep -c 'M23 KILLED\|MP5 Part A) |\|Part A: MP4 review' docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc
git commit -q -m "android multi-pc MP3b (MP3 review MAJOR-1): a re-pair keeps the PC's drafts and connection history (ChatDrafts.copy / ConnectionLog.copy before the credentials save, old pcId cleared after; cancel/kill leaves orphans the start sweep removes); a legacy draft without a time never overwrites a held draft; RepairTest reads the new pcId again. PM gate GREEN, M23 KILLED. Also: MP4 review APPROVE, MP5 brief"
git push -q origin master
git log --oneline -1
git status --short
