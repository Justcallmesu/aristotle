set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2c4/gate2
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui
T="--tests *Settings* --tests *Stocks* --tests *PcSettingsUiTest"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$2")"
}
run M49 $D/components/FieldFrame.kt 's#error -> BorderStroke(FIELD_RING, colors.error)#error -> null /*M49*/#'
run M52 $D/stocks/StocksSettings.kt 's#\.semantics { if (bad) error(help) },#.semantics { /*M52*/ },#'
run M53 $D/components/FieldFrame.kt 's#focused -> BorderStroke(FIELD_RING, colors.primary)#focused -> null /*M53*/#'
