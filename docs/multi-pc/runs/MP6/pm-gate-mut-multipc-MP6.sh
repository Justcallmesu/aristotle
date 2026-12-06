#!/usr/bin/env bash
# MP6: PM android gate, mutants M27 (unpair says "switches" for a non-active PC) + M28 (log-cleared line when another PC stays).
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=$R/android/app/src/main/java/io/github/justcallmesu/aristotle/ui/pcs/PcModel.kt
cd "$R"
mkdir -p docs/multi-pc/runs/MP6/pm-gate
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP6/pm-gate; echo "gate exit $?"
cd "$R/android"
echo "== M27 unpair of a non-active PC says it switches"
bash "$M" "$F" '190s#return if (target.active)#return if (target.active || true)#' 'target.active || true' ./gradlew --no-daemon testDebugUnitTest --tests '*PcSettingsUiTest'; echo "M27 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== M28 log-cleared line also when another PC stays (P14)"
bash "$M" "$F" '196s#= next is UnpairNext.Last#= next is UnpairNext.Last || true#' 'UnpairNext.Last || true' ./gradlew --no-daemon testDebugUnitTest --tests '*PcSettingsUiTest'; echo "M28 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
cd "$R"; git diff --stat | tail -1
