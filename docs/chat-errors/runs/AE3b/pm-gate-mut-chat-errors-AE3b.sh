#!/usr/bin/env bash
# PM gate (AE2d+AE2e+AE3b final tree) + flake loop on ChatWatcherRaceTest + mutants M9 (AE2e) and M10 (AE3b). Plain bash.
set -u
cd /home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt
P=android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/LinkPath.kt
echo "== gate"
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE3b/pm-gate
cat docs/chat-errors/runs/AE3b/pm-gate/gate-summary.txt
echo "== flake loop: ChatWatcherRaceTest x20 (one Gradle run each)"
fails=0
for i in $(seq 1 20); do
  if ! (cd android && ./gradlew --no-daemon -q testDebugUnitTest --tests "*ChatWatcherRaceTest" --rerun-tasks > /dev/null 2>&1); then fails=$((fails+1)); echo "run $i FAILED"; fi
done
echo "flake loop: $fails/20 failed"
sha256sum "$F" "$P" > docs/chat-errors/runs/AE3b/premut-sha.txt
echo "== M9: chat does not re-claim before subscribed"
sed -n 162p "$F"
timeout 900 bash "$M" "$F" '162s#resumed.claim(generation, sessionId, profile)#resumed.claim(generation, sessionId + "_M9", profile)#' '"_M9"' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ChatWatcherRaceTest"'
echo "M9 exit $?"
echo "== M10: stacking ignores the app text size"
grep -c 'systemFontScale \* appTextScale' "$P"
timeout 900 bash "$M" "$P" 's#systemFontScale \* appTextScale#systemFontScale * (appTextScale / appTextScale) /*M10*/#' '/*M10*/' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ErrorPageTest"'
echo "M10 exit $?"
sha256sum -c docs/chat-errors/runs/AE3b/premut-sha.txt
