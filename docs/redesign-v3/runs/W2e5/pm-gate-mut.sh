set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2e5/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *ScreenerSettings* --tests *Alerts*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M118 ScreenerSettingsScreen.kt '101s#viewModel::stepField)#{ _, _ -> } /*M118*/)#'
run M119 ScreenerSettingsScreen.kt '173s#if (draft.isOn(key)) {#if (true /*M119*/) {#'
run M120 ScreenerSettingsScreen.kt '112s#viewModel::openUniverse)#{} /*M120*/)#'
run M121 ScreenerSettingsScreen.kt '100s#SettingsOfflineNotice(viewModel::retry)#SettingsOfflineNotice({} /*M121*/)#'
run M122 ScreenerSettingsScreen.kt '199s#BlockSlot {#androidx.compose.foundation.layout.Column { /*M122*/#'
run M123 ScreenerSettingsScreen.kt '337s#stocks_not_loaded), title)#stocks_not_loaded), null /*M123*/)#'
