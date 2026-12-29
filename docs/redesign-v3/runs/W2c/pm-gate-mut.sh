set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2c/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui
T="--tests *SettingsBlocksUiTest --tests *DialogBarIconsTest --tests *FloatingDialog* --tests *Settings*"
echo "== M36 dialog status bar icons inverted"
timeout 900 bash "$M" "$D/components/FloatingDialog.kt" 's#controller.isAppearanceLightStatusBars = !dark#controller.isAppearanceLightStatusBars = dark /*M36*/#' 'M36' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M36 $D/components/FloatingDialog.kt)"
echo "== M37 two-line rows lose 64 dp (P22)"
timeout 900 bash "$M" "$D/settings/SettingsScreen.kt" 's#heightIn(min = if (twoLine) Sizes.twoLineRowHeight else Sizes.listRowHeight)#heightIn(min = Sizes.listRowHeight) /*M37*/#' 'M37' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M37 $D/settings/SettingsScreen.kt)"
echo "== M38 RowGroup no longer a block"
timeout 900 bash "$M" "$D/settings/SettingsScreen.kt" 's#    Block(modifier = Modifier.fillMaxWidth()) {#    Column(modifier = Modifier.fillMaxWidth()) { /*M38*/#' 'M38' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M38 $D/settings/SettingsScreen.kt)"
