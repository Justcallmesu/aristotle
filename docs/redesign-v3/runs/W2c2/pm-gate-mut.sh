set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2c2/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui
T="--tests *Settings* --tests *PcSettingsUiTest"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$2")"
}
run M42 $D/settings/BatteryGuideScreen.kt 's#^    Block(modifier = Modifier.fillMaxWidth()) {#    Column(modifier = Modifier.fillMaxWidth()) { /*M42*/#'
run M43 $D/stocks/StocksSettings.kt '78s#    Block(modifier = Modifier.fillMaxWidth()) {#    Column(modifier = Modifier.fillMaxWidth()) { /*M43*/#'
run M44 $D/settings/ConnectionHistoryScreen.kt 's#BlockSlice(first = index == 0, last = index == entries.lastIndex)#BlockSlice(first = index == 0, last = true /*M44*/)#'
run M45 $D/components/SubPageTopBar.kt 's#maxLines = SUB_PAGE_TITLE_LINES,#maxLines = Int.MAX_VALUE, /*M45*/#'
run M46 $D/settings/SettingsScreen.kt 's#twoLine = body.isNotEmpty(), trailing#twoLine = false /*M46*/, trailing#'
run M47 $D/settings/WhatsNewScreen.kt 's#else -> Block(modifier = Modifier.fillMaxWidth()) {#else -> Column(modifier = Modifier.fillMaxWidth()) { /*M47*/#'
