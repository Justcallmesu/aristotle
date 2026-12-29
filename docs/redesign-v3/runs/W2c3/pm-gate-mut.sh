set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2c3/gate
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
echo "== M37 two-line rows lose 64 dp (P22)"
timeout 900 bash "$M" "$D/settings/SettingsScreen.kt" 's#heightIn(min = if (twoLine) Sizes.twoLineRowHeight else Sizes.listRowHeight)#heightIn(min = Sizes.listRowHeight) /*M37*/#' 'M37' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M37 $D/settings/SettingsScreen.kt)"
echo "== M38 RowGroup no longer a block"
timeout 900 bash "$M" "$D/settings/SettingsScreen.kt" 's#    Block(modifier = Modifier.fillMaxWidth()) {#    Column(modifier = Modifier.fillMaxWidth()) { /*M38*/#' 'M38' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M38 $D/settings/SettingsScreen.kt)"
echo "== M39 rows no longer one TalkBack node"
timeout 900 bash "$M" "$D/settings/SettingsScreen.kt" 's#\.semantics(mergeDescendants = true) {}#/*M39*/#' 'M39' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M39 $D/settings/SettingsScreen.kt)"
echo "== M40 dialog bar icons follow the theme again"
timeout 900 bash "$M" "$D/components/FloatingDialog.kt" 's#DialogBarIcons(overScrim = true)#DialogBarIcons(overScrim = false) /*M40*/#' 'M40' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M40 $D/components/FloatingDialog.kt)"
echo "== M41 Select text bar icons always light"
timeout 900 bash "$M" "$D/chat/MessageActions.kt" 's#DialogBarIcons(overScrim = false)#DialogBarIcons(overScrim = true) /*M41*/#' 'M41' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M41 $D/chat/MessageActions.kt)"
