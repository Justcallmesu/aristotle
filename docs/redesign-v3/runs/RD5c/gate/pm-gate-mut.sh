set -u
cd /home/justcallmesu/project/personal/Aristotle
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/redesign-v3/runs/RD5c/gate > docs/redesign-v3/runs/RD5c/gate/gate.out 2>&1
tail -4 docs/redesign-v3/runs/RD5c/gate/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatDock.kt
echo "== M11 a moved approval keeps its arm (MAJOR-A)"
timeout 600 bash "$M" "$D" 's#before != null \&\& before != now$#before != null \&\& before != now \&\& false /*M11*/#' 'M11' ./gradlew --no-daemon --offline testDebugUnitTest --tests 'io.github.justcallmesu.aristotle.ui.chat.*'
grep -c 'M11' "$D"
