#!/usr/bin/env bash
# PM gate + mutants for AE2b (chat-errors). Plain bash from anywhere.
set -u
cd /home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt
echo "== gate"
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2b/pm-gate
cat docs/chat-errors/runs/AE2b/pm-gate/gate-summary.txt
sha256sum "$F" > docs/chat-errors/runs/AE2b/premut-sha.txt
echo "== M3: cancelled attempt keeps its claim"
c=$(grep -c 'if (!settled) resumed.release(generation, sessionId, profile)' "$F"); echo "pattern count $c"
timeout 900 bash "$M" "$F" 's#if (!settled) resumed.release(generation, sessionId, profile)#if (!settled \&\& false) resumed.release(generation, sessionId, profile)#' '!settled && false' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ChatFeedTest"'
echo "M3 exit $?"
echo "== M4: the watcher's claim is released too"
c=$(grep -c 'var settled = !fresh' "$F"); echo "pattern count $c"
timeout 900 bash "$M" "$F" 's#var settled = !fresh#var settled = !fresh \&\& false#' '!fresh && false' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ChatFeedTest"'
echo "M4 exit $?"
sha256sum -c docs/chat-errors/runs/AE2b/premut-sha.txt
