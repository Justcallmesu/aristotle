set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2b2/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingDialog.kt
echo "== M29 destructive button no longer in error colour"
timeout 900 bash "$M" "$F" 's#contentColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,#contentColor = MaterialTheme.colorScheme.primary, /*M29*/#' 'M29' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingDialog*'
echo "marker left: $(grep -c M29 $F)"
echo "== M30 outside tap always dismisses"
timeout 900 bash "$M" "$F" 's#dismissOnClickOutside = dismissOnClickOutside,#dismissOnClickOutside = true, /*M30*/#' 'M30' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingDialog*'
echo "marker left: $(grep -c M30 $F)"
echo "== M31 no 20 dp side inset"
timeout 900 bash "$M" "$F" 's#Modifier.fillMaxWidth().padding(horizontal = Spacing.xl).imePadding()#Modifier.fillMaxWidth().imePadding() /*M31*/#' 'M31' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingDialog*'
echo "marker left: $(grep -c M31 $F)"
