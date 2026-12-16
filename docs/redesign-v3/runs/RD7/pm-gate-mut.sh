set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/RD7/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
grep -o 'tests completed[^"]*\|[0-9]* tests completed, [0-9]* failed' $G/gate.out | head -3
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ApprovalDock.kt
echo "== M14 tap-time guard always accepts"
timeout 900 bash "$M" "$F" 's#if (still()) actions.choose(key, choice)#if (true /*M14*/) actions.choose(key, choice)#' 'M14' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*ApprovalDockUiTest'
echo "marker left: $(grep -c M14 $F)"
