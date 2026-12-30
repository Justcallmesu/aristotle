set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2f2/gate2
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/pair
T="--tests *PairBlocks*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M133 PairScreen.kt '190s#ScanButton(enabled = !state.busy,#ScanButton(enabled = true /*M133*/,#'
run M134 FingerprintCard.kt '125s#color = AristotleSurfaces.onBlock,#color = AristotleSurfaces.block /*M134*/,#'
run M135 PairScreen.kt '190s#onClick = actions.onScan)#onClick = {} /*M135*/)#'
