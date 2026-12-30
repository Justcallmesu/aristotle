set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2e1/gate2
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
run M84 TrackRecordScreen.kt '131s#onModel = viewModel::setModel, onTrigger = viewModel::setTrigger#onModel = viewModel::setTrigger, onTrigger = viewModel::setModel /*M84*/#'
run M85 TrackRecordScreen.kt '118s#HowBlock(onClick = { viewModel.showSheet(true) })#HowBlock(onClick = { /*M85*/ })#'
run M86 TrackRecordScreen.kt '108s#onRetry = viewModel::retry#onRetry = { /*M86*/ }#'
run M87 TrackRecordScreen.kt '107s#onRetry = viewModel::retry#onRetry = { /*M87*/ }#'
