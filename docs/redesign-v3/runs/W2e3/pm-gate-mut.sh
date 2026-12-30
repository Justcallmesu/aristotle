set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2e3/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *Brief* --tests *StocksHome*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M100 BriefScreen.kt '184s#{ viewModel.pick(chip.pick) }#{ /*M100*/ }#'
run M101 BriefScreen.kt '210s#{ viewModel.runAgain(lang) }#{ /*M101*/ }#'
run M102 BriefScreen.kt '208s#state.canRerun(today)#true /*M102*/#'
run M103 BriefScreen.kt '207s#brief.date == today.toString()#true /*M103*/#'
run M104 BriefScreen.kt '231s#BlockSlot {#androidx.compose.foundation.layout.Column { /*M104*/#'
run M105 BriefScreen.kt '327s#BlockSlot { RowGroup#androidx.compose.foundation.layout.Column { /*M105*/ RowGroup#'
run M106 BriefScreen.kt '196s#QuietBlock(#androidx.compose.material3.Text(/*M106*/ #'
