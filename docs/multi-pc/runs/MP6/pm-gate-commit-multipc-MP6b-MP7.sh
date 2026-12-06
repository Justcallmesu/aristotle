#!/usr/bin/env bash
# MP6b + MP7: PM android gate (incl. What's new tests reading CHANGELOG), mutants M29 (P21 off) + M30 (P22 off); commit + push if all green.
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=$R/android/app/src/main/java/io/github/justcallmesu/aristotle/ui/pair/PairViewModel.kt
cd "$R"
mkdir -p docs/multi-pc/runs/MP6/pm-gate-b
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP6/pm-gate-b; g=$?; echo "gate exit $g"
cd "$R/android"
echo "== M29 re-pair answered by another stored PC is stored (P21 off)"
bash "$M" "$F" '299s#?.pcId?.takeIf { it != replacing }#?.pcId?.takeIf { it != replacing \&\& false }#' 'replacing && false }' ./gradlew --no-daemon testDebugUnitTest --tests '*Mp6bPairTest'; m1=$?; echo "M29 exit $m1"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== M30 Replace allowed with several namesakes (P22 off)"
bash "$M" "$F" '364s#if (offered?.several == true) return#if (offered?.several == true \&\& false) return#' 'several == true && false' ./gradlew --no-daemon testDebugUnitTest --tests '*Mp6bPairTest'; m2=$?; echo "M30 exit $m2"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== What's new tests"
./gradlew --no-daemon testDebugUnitTest --tests '*WhatsNew*' > /dev/null 2>&1; w=$?; echo "whatsnew exit $w"
cd "$R"
if [ "$g" != 0 ] || [ "$m1" != 0 ] || [ "$m2" != 0 ] || [ "$w" != 0 ]; then echo "NOT COMMITTING"; exit 1; fi
if git status --porcelain | grep -v ' android/\|docs/multi-pc/\|docs/design.md\|docs/spec.md\|CHANGELOG.md' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP6 | Android UI per MP6-D.*| android | \)COMMITTED (gate GREEN, M27\/M28 KILLED); UI review + MP6b fix round running |$/\1COMMITTED 0a52199 + MP6b; review APPROVE-with-changes (8 MINOR) -> MP6c sweep |/; s/^\(| MP7 | Docs: .*| MP6 | docs | \)TODO |$/\1DONE (with MP6b commit) |/' docs/multi-pc/tickets.md
grep -c 'MP6c sweep\|DONE (with MP6b commit)' docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc docs/design.md docs/spec.md CHANGELOG.md
git commit -q -m "android multi-pc MP6b + docs MP7: re-pair answered by another stored PC is refused (P21), no Replace with several same-named PCs (P22), post-commit cleanup outside the form's scope, cap counted once, Pair again on another PC row switches and requests atomically (no delay), Unreadable banner text (P18), nameless PC labelled by host, sheet focus; design.md P17/P19; docs/spec.md Q25/Q60/out-of-scope amended, CHANGELOG Unreleased Phone bullets, docs/multi-pc/qa-checklist.md. PM gate GREEN, M29/M30 KILLED, What's new tests GREEN"
git push -q origin master
git log --oneline -1
git status --short
