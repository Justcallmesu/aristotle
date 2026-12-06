#!/usr/bin/env bash
# MP2b: PM android gate, mutants M17 (revoke wipes the active PC) + M18 (forPc ignores the pc id), flake loop x10.
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
A=$R/android/app/src/main/java/io/github/justcallmesu/aristotle
cd "$R"
mkdir -p docs/multi-pc/runs/MP2b/pm-gate
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP2b/pm-gate; echo "gate exit $?"
cd "$R/android"
echo "== M17 revoke removes the active PC"
bash "$M" "$A/data/PcForget.kt" '18s#forget { credentials.remove(pcId) }#forget { credentials.wipeActive() } // M17#' '// M17' ./gradlew --no-daemon testDebugUnitTest --tests '*PcForgetTest'; echo "M17 exit $?"
grep -o 'testcase name="[^"]*"[^/]*>\s*<failure' app/build/test-results/testDebugUnitTest/TEST-*PcForgetTest.xml | cut -c1-110
echo "== M18 forPc ignores the pc id"
bash "$M" "$A/data/LinkState.kt" '74s#it == null || it == pcId#it == null || it == pcId || true#' 'it == pcId || true' ./gradlew --no-daemon testDebugUnitTest --tests '*LinkPcIdentityTest' --tests '*StocksViewModelTest' --tests '*TerminalAccessTest'; echo "M18 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== flake PcStatusPollerTest x10"
fails=0
for i in 1 2 3 4 5 6 7 8 9 10; do
  ./gradlew --no-daemon -q testDebugUnitTest --tests '*PcStatusPollerTest' > /dev/null 2>&1 || { fails=$((fails+1)); grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*PcStatusPollerTest.xml; }
done
echo "PcStatusPollerTest fails=$fails/10"
cd "$R"; git diff --stat | tail -1
