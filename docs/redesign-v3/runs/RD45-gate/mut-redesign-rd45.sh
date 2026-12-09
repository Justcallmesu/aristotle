set -u
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
cd /home/justcallmesu/project/personal/Aristotle/android
S=app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/HomeStatus.kt
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatDock.kt
H=app/src/main/java/io/github/justcallmesu/aristotle/data/HomeApproval.kt
echo "== M3 Home: approval line never shown"
timeout 600 bash "$M" "$S" 's#    row.waiting -> LiveLead.Approval#    row.waiting \&\& false /*M3*/ -> LiveLead.Approval#' 'M3' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*HomeStatusTest'
echo "== M4 Chat: pending approval not docked"
timeout 600 bash "$M" "$D" 's#        current is Prompt.Approval -> current#        current is Prompt.Approval \&\& false /*M4*/ -> current#' 'M4' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*ChatDockTest'
echo "== M5 Chat: sheet also shows a withdrawn approval"
timeout 600 bash "$M" "$D" 's#if (withdrawn != null) withdrawn !is Prompt.Approval else#if (withdrawn != null) withdrawn !is Prompt.Approval || true /*M5*/ else#' 'M5' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*ChatDockTest'
grep -c 'M3\|M4\|M5' "$S" "$D"
