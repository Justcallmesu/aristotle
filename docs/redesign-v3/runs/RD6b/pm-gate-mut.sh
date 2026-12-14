set -u
cd /home/justcallmesu/project/personal/Aristotle
ls android/app/src/main/java/io/github/justcallmesu/aristotle/data/HomeLimits.kt android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/PlanUsage.kt
echo "diff lines vs v2.4.0: $(git diff v2.4.0 HEAD -- android/app/src/main/java/io/github/justcallmesu/aristotle/data/HomeLimits.kt android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/PlanUsage.kt | wc -l)"
mkdir -p docs/redesign-v3/runs/RD6b/gate
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/redesign-v3/runs/RD6b/gate > docs/redesign-v3/runs/RD6b/gate/gate.out 2>&1
tail -4 docs/redesign-v3/runs/RD6b/gate/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/HomeStatus.kt
echo "== M13 idle live chats back in Live now (Q176)"
timeout 600 bash "$M" "$F" 's#Boolean = row.running || row.waiting$#Boolean = row.running || row.waiting || true /*M13*/#' 'M13' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*LiveNowQ176Test'
echo "marker left: $(grep -c M13 $F)"
