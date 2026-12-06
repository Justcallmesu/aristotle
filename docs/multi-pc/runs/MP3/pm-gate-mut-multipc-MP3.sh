#!/usr/bin/env bash
# MP3: PM android gate, mutants M19 (legacy draft always wins) + M20 (used.<orphan> kept by the sweep).
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
A=$R/android/app/src/main/java/io/github/justcallmesu/aristotle
cd "$R"
mkdir -p docs/multi-pc/runs/MP3/pm-gate
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP3/pm-gate; echo "gate exit $?"
cd "$R/android"
echo "== M19 legacy draft overwrites a newer per-PC draft"
bash "$M" "$A/data/chat/ChatDrafts.kt" '101s#heldTime >= legacyTime#heldTime >= legacyTime \&\& false#' 'legacyTime && false' ./gradlew --no-daemon testDebugUnitTest --tests '*ChatDrafts*' --tests '*PcDataMigrationTest'; echo "M19 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
echo "== M20 sweep keeps used.<orphan>"
bash "$M" "$A/data/PcDataMigration.kt" '51s#it.removePrefix(USED_PREFIX) !in pcIds#it.removePrefix(USED_PREFIX) !in pcIds \&\& false#' '!in pcIds && false' ./gradlew --no-daemon testDebugUnitTest --tests '*PcDataMigrationTest'; echo "M20 exit $?"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*.xml
cd "$R"; git diff --stat | tail -1
