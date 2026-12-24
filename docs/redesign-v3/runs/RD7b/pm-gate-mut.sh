set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/RD7b/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
echo "ComponentActivity in debug apk manifest: $(unzip -p android/app/build/outputs/apk/debug/app-debug.apk AndroidManifest.xml | grep -a -c ComponentActivity)"
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ApprovalDock.kt
echo "== M15 P20 undone: buttons column no longer measured"
timeout 900 bash "$M" "$F" 's#    Column(measured, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {#    Column(Modifier /*M15*/, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {#' 'M15' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*ApprovalDockFontScaleTest' --tests '*ApprovalDockUiTest'
echo "marker left: $(grep -c M15 $F)"
