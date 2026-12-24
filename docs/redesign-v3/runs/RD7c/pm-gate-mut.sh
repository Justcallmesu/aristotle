set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/RD7c/gate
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
echo "== M16 position ignored: rows can move without re-arming"
timeout 900 bash "$M" "$F" 's#IntRect(it.positionInWindow().round(), it.size)#IntRect(0, 0, it.size.width, it.size.height) /*M16*/#' 'M16' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*ApprovalDockFontScaleTest' --tests '*ApprovalDockUiTest'
echo "marker left: $(grep -c M16 $F)"
grep -E 'ApprovalDock.* FAILED$' build/../app/build/reports/tests/testDebugUnitTest/index.html > /dev/null 2>&1 || true
