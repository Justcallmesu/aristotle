set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2a2/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingSheet.kt
echo "== M17 sheet no longer floats (no inset)"
timeout 900 bash "$M" "$F" 's#\.padding(start = Spacing.blockGutter, end = Spacing.blockGutter, bottom = Spacing.blockGutter)#/*M17*/#' 'M17' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingSheetUiTest'
echo "marker left: $(grep -c M17 $F)"
echo "== M18 margin tap no longer closes"
timeout 900 bash "$M" "$F" 's#detectTapGestures { onDismissRequest() }#detectTapGestures { /*M18*/ }#' 'M18' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingSheetUiTest'
echo "marker left: $(grep -c M18 $F)"
