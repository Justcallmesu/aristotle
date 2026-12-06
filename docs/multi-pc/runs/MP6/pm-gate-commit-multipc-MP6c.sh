#!/usr/bin/env bash
# MP6c: PM android gate, mutants M31 (last PC gets "other PCs stay paired") + M32 (PC label shows the full base URL); commit + push if green.
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
A=$R/android/app/src/main/java/io/github/justcallmesu/aristotle
cd "$R"
mkdir -p docs/multi-pc/runs/MP6/pm-gate-c
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP6/pm-gate-c; g=$?; echo "gate exit $g"
cd "$R/android"
echo "== M31 last PC gets the 'other PCs stay paired' text"
bash "$M" "$A/ui/pcs/PcModel.kt" '216s#UnpairNext.Last, null -> R.string.pc_unpair_text_last#UnpairNext.Last, null -> R.string.pc_unpair_text // M31#' '// M31' ./gradlew --no-daemon testDebugUnitTest --tests '*Mp6cSweepTest' --tests '*PcSettingsUiTest'; m1=$?; echo "M31 exit $m1"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== M32 label falls back to the full base URL"
bash "$M" "$A/data/PcNames.kt" '102s#address?.let(::hostLabel)#address?.let { it + "" }#' 'address?.let { it + "" }' ./gradlew --no-daemon testDebugUnitTest --tests '*Mp6cSweepTest' --tests '*PcSwitcherTest' --tests '*Mp6bUiSourceTest' --tests '*PcChipTest'; m2=$?; echo "M32 exit $m2"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
cd "$R"
if [ "$g" != 0 ] || [ "$m1" != 0 ] || [ "$m2" != 0 ]; then echo "NOT COMMITTING"; exit 1; fi
if git status --porcelain | grep -v ' android/\|docs/multi-pc/\|docs/design.md' ; then echo "unexpected paths"; exit 1; fi
sed -i 's/^\(| MP6 | Android UI per MP6-D.*| android | \)COMMITTED 0a52199 + MP6b; review APPROVE-with-changes (8 MINOR) -> MP6c sweep |$/\1COMMITTED 0a52199 + MP6b 4421565 + MP6c; final batch review (MP6b+MP6c) running |/' docs/multi-pc/tickets.md
grep -c 'final batch review' docs/multi-pc/tickets.md
git add -A -- android docs/multi-pc docs/design.md
git commit -q -m "android multi-pc MP6c (MP6 review sweep): TalkBack reads full PC names; Unpair text by case (last PC, revoke command hidden without a device id, scrolls, progress until the next PC is known, survives rotation); sheet rows wrap at Large text; Stocks offline says Offline since once; one PC naming rule in the data layer (rename > server name > host) used by chip, sheet, Settings, banner, Unpair and the ongoing notification; banner name cut for display; Settings labels carry the duplicate-name suffix; ID wording fixes (P10); last-used time clamped and in the app language. design.md §5 + spec P23. PM gate GREEN, M31/M32 KILLED"
git push -q origin master
git log --oneline -1
git status --short
