set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2c4/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui
T="--tests *Settings* --tests *Stocks* --tests *PcSettingsUiTest"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$2")"
}
run M48 $D/components/FieldFrame.kt 's#color = AristotleSurfaces.onBlock, border = ring#color = androidx.compose.ui.graphics.Color.Transparent /*M48*/, border = ring#'
run M49 $D/components/FieldFrame.kt 's#error -> BorderStroke(FIELD_RING, colors.error)#error -> null /*M49*/#'
run M50 $D/settings/BatteryGuideScreen.kt '83s#Block(modifier = Modifier.fillMaxWidth()) {#Column(modifier = Modifier.fillMaxWidth()) { /*M50*/#'
run M51 $D/settings/ConnectionHistoryScreen.kt 's#modifier = Modifier.padding(horizontal = Spacing.xs),#modifier = Modifier /*M51*/,#'
