set -u
cd /home/justcallmesu/project/personal/Aristotle
GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/redesign-v3/runs/RD5d/gate > docs/redesign-v3/runs/RD5d/gate/gate.out 2>&1
tail -4 docs/redesign-v3/runs/RD5d/gate/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
A=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ApprovalDock.kt
echo "== M12 still rule off-by-one (599 accepted)"
timeout 600 bash "$M" "$A" 's#now - lastMovedAt >= PromptSheetLogic.ARM_MS#now - lastMovedAt >= PromptSheetLogic.ARM_MS - 1 /*M12*/#' 'M12' ./gradlew --no-daemon --offline testDebugUnitTest --tests 'io.github.justcallmesu.aristotle.ui.chat.*'
echo "restored: $(grep -c M12 $A)"
