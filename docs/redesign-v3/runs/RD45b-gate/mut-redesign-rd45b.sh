set -u
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
cd /home/justcallmesu/project/personal/Aristotle/android
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatDock.kt
V=app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/SessionsViewModel.kt
echo "== M8 model sheet no longer covers the dock (BLOCKER-1)"
timeout 600 bash "$M" "$D" 's#): Boolean = modelSheet || modelConfirm#): Boolean = (modelSheet \&\& false /*M8*/) || modelConfirm#' 'M8' ./gradlew --no-daemon --offline testDebugUnitTest --tests 'io.github.justcallmesu.aristotle.ui.chat.*'
echo "== M9 a covered open approval is not hidden (BLOCKER-1)"
timeout 600 bash "$M" "$D" 's#                covered -> if (open) DockStep(DockMove.Hide#                covered \&\& false /*M9*/ -> if (open) DockStep(DockMove.Hide#' 'M9' ./gradlew --no-daemon --offline testDebugUnitTest --tests 'io.github.justcallmesu.aristotle.ui.chat.*'
echo "== M10 waiting set kept after the link drops (MINOR-4)"
timeout 600 bash "$M" "$V" '521s#if (waiting.isNotEmpty()) {#if (waiting.isNotEmpty() \&\& false /*M10*/) {#' 'M10' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*HomeApprovalViewModelTest'
grep -c 'M8\|M9\|M10' "$D" "$V"
