set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2a/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingSheet.kt
echo "== M17 sheet no longer floats (inset 0)"
timeout 900 bash "$M" "$F" 's#padding(start = Spacing.blockGutter, end = Spacing.blockGutter, bottom = Spacing.blockGutter)#padding(start = Spacing.blockGutter * 0, end = Spacing.blockGutter * 0, bottom = Spacing.blockGutter * 0) /*M17*/#' 'M17' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingSheetUiTest'
echo "marker left: $(grep -c M17 $F)"
