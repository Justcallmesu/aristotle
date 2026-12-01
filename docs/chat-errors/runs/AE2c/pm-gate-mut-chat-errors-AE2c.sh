#!/usr/bin/env bash
# PM gate + mutants for AE2c (chat-errors). Plain bash.
set -u
cd /home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt
V=android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatViewModel.kt
echo "== gate"
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2c/pm-gate
cat docs/chat-errors/runs/AE2c/pm-gate/gate-summary.txt
sha256sum "$F" "$V" > docs/chat-errors/runs/AE2c/premut-sha.txt
echo "== M5: shortcut without a confirmed subscription"
grep -c 'caughtUp != null && resumed.isSubscribed(generation, sessionId, profile)' "$F"
timeout 900 bash "$M" "$F" 's#caughtUp != null \&\& resumed.isSubscribed(generation, sessionId, profile)#caughtUp != null \&\& (resumed.isSubscribed(generation, sessionId, profile) || true)#' '|| true)' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ChatFeedTest" --tests "*ChatViewModelBusyRetryTest"'
echo "M5 exit $?"
echo "== M6: restart does not wait for the cancelled load"
grep -c 'withContext(NonCancellable) { previous?.join() }' "$V"
timeout 900 bash "$M" "$V" 's#withContext(NonCancellable) { previous?.join() }#withContext(NonCancellable) { previous?.takeIf { false }?.join() }#' 'takeIf { false }' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ChatViewModelBusyRetryTest"'
echo "M6 exit $?"
sha256sum -c docs/chat-errors/runs/AE2c/premut-sha.txt
