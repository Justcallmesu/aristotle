set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2d2/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/StockDetailScreen.kt
T="--tests *Stock*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$F" "$2" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$F")"
}
run M61 '288s#Block(modifier = Modifier.fillMaxWidth()) {#Column(modifier = Modifier.fillMaxWidth()) { /*M61*/#'
run M62 '567s#cells.chunked(2)#cells.chunked(1) /*M62*/#'
run M63 '622s#FilledTonalButton(onClick = onEdit,#FilledTonalButton(onClick = {} /*M63*/,#'
run M64 '305s#ChangeText(StockChanges.quote(it), muted = muted,#ChangeText(StockChanges.quote(it), muted = true /*M64*/,#'
run M65 '670s#Block(modifier = Modifier.fillMaxWidth()) {#Column(modifier = Modifier.fillMaxWidth()) { /*M65*/#'
