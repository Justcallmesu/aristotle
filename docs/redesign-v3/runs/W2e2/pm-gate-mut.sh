set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2e2/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *Screener* --tests *Stock*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M88 ScreenerParts.kt '213s#BlockSlot { RowGroup(#androidx.compose.foundation.layout.Column { /*M88*/ RowGroup(#'
run M89 ScreenerScreen.kt '174s#flags, flag = true,#flags, flag = false /*M89*/,#'
run M90 ScreenerScreen.kt '123s#state.filter, viewModel::setFilter)#state.filter, { /*M90*/ })#'
run M91 ScreenerScreen.kt '187s#listOfNotNull(state, settings)#listOfNotNull(state /*M91*/)#'
run M92 ScreenerScreen.kt '236s#TextButton(onClick = onOpenSettings,#TextButton(onClick = {} /*M92*/,#'
run M93 ScreenerScreen.kt '119s#OfflineLine(state.link, screen, viewModel::retry)#OfflineLine(state.link, screen, { /*M93*/ })#'
