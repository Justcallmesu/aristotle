#!/usr/bin/env bash
# PM mutations for AE2 (chat-errors). Run from repo root with plain bash.
set -u
cd /home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F1=android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/BusyRetry.kt
F2=android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatLoadProblem.kt
echo "== M1: retry runs while not visible"
timeout 900 bash "$M" "$F1" 's#visible \&\& feed.problem is ChatLoadProblem.BusyElsewhere#(visible || true) \&\& feed.problem is ChatLoadProblem.BusyElsewhere#' '(visible || true)' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ChatBusyRetryTest" --tests "*ChatViewModelBusyRetryTest"'
echo "M1 exit $?"
echo "== M2: busy reason maps to Unknown"
timeout 900 bash "$M" "$F2" 's#error.reason == RUNTIME_COORDINATION_REQUIRED -> BusyElsewhere(details)#error.reason == RUNTIME_COORDINATION_REQUIRED + "_M2" -> BusyElsewhere(details)#' '"_M2"' \
  bash -c 'cd android && ./gradlew --no-daemon testDebugUnitTest --tests "*ChatLoadProblemTest" --tests "*ChatFeedTest"'
echo "M2 exit $?"
sha256sum "$F1" "$F2"
grep -c "_M2\|visible || true" "$F1" "$F2"
