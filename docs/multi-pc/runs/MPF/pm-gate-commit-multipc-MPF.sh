#!/usr/bin/env bash
# MPF: PM android gate + What's new tests, mutant M33 (namesakes case-sensitive); commit + push if green.
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
cd "$R"
mkdir -p docs/multi-pc/runs/MPF/pm-gate
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MPF/pm-gate; g=$?; echo "gate exit $g"
cd "$R/android"
echo "== M33 namesakes compared case-sensitively"
bash "$M" "$R/android/app/src/main/java/io/github/justcallmesu/aristotle/data/PairMatch.kt" '50s#equals(name, ignoreCase = true)#equals(name, ignoreCase = false)#' 'ignoreCase = false' ./gradlew --no-daemon testDebugUnitTest --tests '*PairMatcherTest' --tests '*Mp6bPairTest'; m=$?; echo "M33 exit $m"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
./gradlew --no-daemon testDebugUnitTest --tests '*WhatsNew*' > /dev/null 2>&1; w=$?; echo "whatsnew exit $w"
cd "$R"
if [ "$g" != 0 ] || [ "$m" != 0 ] || [ "$w" != 0 ]; then echo "NOT COMMITTING"; exit 1; fi
if git status --porcelain | grep -v ' android/\|docs/multi-pc/\|docs/design.md\|CHANGELOG.md' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP6 | Android UI per MP6-D.*| android | \)COMMITTED 0a52199 + MP6b 4421565 + MP6c; final batch review (MP6b+MP6c) running |$/\1DONE 0a52199 + MP6b 4421565 + MP6c 45e2a4d + MPF (final review APPROVE) |/' docs/multi-pc/tickets.md
grep -c 'final review APPROVE' docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc docs/design.md CHANGELOG.md
git commit -q -m "android multi-pc MPF (final review polish): P22 dialog title without 'Replace', no pin row; namesakes case-insensitive; Settings Pair again on another row reports Unavailable/Missing; re-pair marker cleared in finally; spent code cleared after a P21 refusal; design.md §5 P18/P22/name rule; CHANGELOG Phone lines true to code; qa-checklist fixed (focus, 8-PC step, P21/P22/P23, P18 not producible, exact quotes). PM gate GREEN, M33 KILLED, What's new tests GREEN"
git push -q origin master
git log --oneline -1
git status --short
