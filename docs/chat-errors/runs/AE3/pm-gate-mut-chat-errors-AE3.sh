#!/usr/bin/env bash
# PM gate (AE2d + AE3 final tree) + mutants M7 (AE2d) and M8 (AE3). Plain bash.
set -u
cd /home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
W=android/app/src/main/java/io/github/justcallmesu/aristotle/data/SessionWatcher.kt
L=android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/LoadFailedCopy.kt
echo "== gate"
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE3/pm-gate
cat docs/chat-errors/runs/AE3/pm-gate/gate-summary.txt
grep -hoE "tests completed[^,]*|[0-9]+ tests completed" docs/chat-errors/runs/AE3/pm-gate/gate-android.log | tail -2
sha256sum "$W" "$L" > docs/chat-errors/runs/AE3/premut-sha.txt
echo "== M7: watcher refusal releases a confirmed subscription again"
grep -c '&& !resumed.isSubscribed(generation, id, profile)) resumed.release' "$W"
timeout 900 bash "$M" "$W" 's#\&\& !resumed.isSubscribed(generation, id, profile)) resumed.release#\&\& (!resumed.isSubscribed(generation, id, profile) || true)) resumed.release#' '|| true)) resumed.release' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*SessionWatcherTest"'
echo "M7 exit $?"
echo "== M8: busy chat tile shown as failing"
grep -c 'LinkTiles.chat(R.string.link_busy, TileState.Busy)' "$L"
timeout 900 bash "$M" "$L" 's#LinkTiles.chat(R.string.link_busy, TileState.Busy)#LinkTiles.chat(R.string.link_busy, TileState.Failing /*M8*/)#' '/*M8*/' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*LoadFailedCopyTest" --tests "*ErrorPageTest"'
echo "M8 exit $?"
sha256sum -c docs/chat-errors/runs/AE3/premut-sha.txt
