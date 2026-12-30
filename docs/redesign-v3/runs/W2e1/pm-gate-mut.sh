set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2e1/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *Alert* --tests *Track* --tests *Stock*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M78 AlertsScreen.kt '63s#BlockSlot { AlertsBlock(#androidx.compose.foundation.layout.Column { /*M78*/ AlertsBlock(#'
run M79 AlertsScreen.kt '84s#{ onOpen(StockOpen.of(alert)) }#{ /*M79*/ }#'
run M80 TrackRecordScreen.kt '167s#TextButton(onClick = onRetry,#TextButton(onClick = {} /*M80*/,#'
run M81 TrackRecordScreen.kt '135s#NoMatchBlock(onClear = viewModel::clearFilters)#NoMatchBlock(onClear = {} /*M81*/)#'
run M82 TrackRecordScreen.kt '204s#title = stringResource(R.string.stocks_record_section, records.size),#/*M82*/#'
run M83 TrackRecordScreen.kt '201s#BlockSlot {#androidx.compose.foundation.layout.Column { /*M83*/#'
