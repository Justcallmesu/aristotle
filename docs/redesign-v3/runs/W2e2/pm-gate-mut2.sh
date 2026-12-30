set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2e2/gate2
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *Screener* --tests *Stock* --tests *Stale*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M94 ScreenerScreen.kt '117s#QuietBlock(pluralStringResource#androidx.compose.material3.Text(/*M94*/ pluralStringResource#'
run M95 ScreenerScreen.kt '170s# || flags.isNotEmpty()) Footer# /*M95*/) Footer#'
run M96 ScreenerScreen.kt '332s#TextButton(onClick = onScan,#TextButton(onClick = {} /*M96*/,#'
run M97 ScreenerScreen.kt '313s#BlockSlot {#androidx.compose.foundation.layout.Column { /*M97*/#'
run M98 ScreenerScreen.kt '149s#problem?.let { stocksErrorText(it) } ?: #/*M98*/ #'
