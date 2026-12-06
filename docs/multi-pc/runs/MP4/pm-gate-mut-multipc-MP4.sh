#!/usr/bin/env bash
# MP4: PM android gate, mutants M21 (forget one PC removes the active one) + M22 (service stops on a revoke with another PC stored).
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
A=$R/android/app/src/main/java/io/github/justcallmesu/aristotle
cd "$R"
mkdir -p docs/multi-pc/runs/MP4/pm-gate
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP4/pm-gate; echo "gate exit $?"
cd "$R/android"
echo "== M21 PcForget.forget removes the active PC"
bash "$M" "$A/data/PcForget.kt" '31s#{ credentials.remove(pcId) }#{ credentials.wipeActive() } // M21#' '// M21' ./gradlew --no-daemon testDebugUnitTest --tests '*PcSwitcherTest' --tests '*PcForgetTest'; echo "M21 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== M22 service stops on a revoke even with another PC stored"
bash "$M" "$A/data/BackgroundRules.kt" '21s#is LinkState.Revoked -> anotherPcStored#is LinkState.Revoked -> false // M22#' '// M22' ./gradlew --no-daemon testDebugUnitTest --tests '*BackgroundPerPcTest'; echo "M22 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== flake PcSwitcherTest x5"
f=0; for i in 1 2 3 4 5; do ./gradlew --no-daemon -q testDebugUnitTest --tests '*PcSwitcherTest' > /dev/null 2>&1 || f=$((f+1)); done; echo "PcSwitcherTest fails=$f/5"
cd "$R"; git diff --stat | tail -1
