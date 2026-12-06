#!/usr/bin/env bash
# MP5: PM android gate, mutants M24 (same fingerprint not detected), M25 (catch-up ignores alerts_active), M26 (cap off).
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
A=$R/android/app/src/main/java/io/github/justcallmesu/aristotle
cd "$R"
mkdir -p docs/multi-pc/runs/MP5/pm-gate
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP5/pm-gate; echo "gate exit $?"
cd "$R/android"
echo "== M24 same fingerprint never matches"
bash "$M" "$A/data/PairMatch.kt" '40s#?.contentEquals(pin) == true }#?.contentEquals(pin) == true \&\& false }#' 'pin) == true && false }' ./gradlew --no-daemon testDebugUnitTest --tests '*PairMatcherTest' --tests '*AddPcTest'; echo "M24 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== M25 catch-up ignores the last-read PC"
bash "$M" "$A/data/stocks/Alerts.kt" '231s#store.get(LAST_READ)?.let { it != pcId } == true#store.get(LAST_READ)?.let { it != pcId } == true \&\& false#' '== true && false' ./gradlew --no-daemon testDebugUnitTest --tests '*StockAlertsLastReadTest'; echo "M25 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== M26 PC cap off in addPc"
bash "$M" "$A/data/PcSwitcher.kt" '154s#if (credentials.pcs.value.size >= MAX_PCS)#if (credentials.pcs.value.size >= MAX_PCS \&\& false)#' 'MAX_PCS && false)' ./gradlew --no-daemon testDebugUnitTest --tests '*AddPcTest' --tests '*PcSwitcherTest'; echo "M26 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
cd "$R"; git diff --stat | tail -1
