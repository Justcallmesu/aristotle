set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2e4/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *StocksPages* --tests *StocksHome* --tests *Holding* --tests *News*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M109 StocksPages.kt '191s#BlockSlot {#androidx.compose.foundation.layout.Column { /*M109*/#'
run M110 StocksPages.kt '208s#{ onOpen(row.code) }#{ /*M110*/ }#'
run M111 StocksPages.kt '246s#viewModel::setNewsFilter)#{ _ -> } /*M111*/)#'
run M112 StocksPages.kt '304s#BlockSlot {#androidx.compose.foundation.layout.Column { /*M112*/#'
run M113 StocksPages.kt '130s#QuietBlock(#androidx.compose.material3.Text(/*M113*/ #'
run M114 StocksPages.kt '143s#viewModel::addHolding#{} /*M114*/#'
