set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2f2/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/pair
T="--tests *Pair* --tests *Repair* --tests *AddPc*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M129 PairScreen.kt '228s#onMatch = actions.onFingerprintMatches,#onMatch = actions.onFingerprintMismatch, /*M129*/#'
run M130 PairScreen.kt '192s#ScanButton(enabled = !state.busy,#ScanButton(enabled = true /*M130*/,#'
run M131 FingerprintCard.kt '54s#enabled = !busy,#enabled = true /*M131*/,#'
run M132 PairScreen.kt '222s#(state.step as? PairStep.Compare)#(null as PairStep.Compare? /*M132*/)#'
