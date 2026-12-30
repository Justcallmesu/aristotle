set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2f1/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui
T="--tests *StatePages* --tests *ErrorPage*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M126 components/ErrorPage.kt '63s#AristotleTextStyles.pcName#AristotleTextStyles.blockTitle /*M126*/#'
run M127 StatePages.kt '62s#onClick = onPairAgain#onClick = onRetry /*M127*/#'
run M128 StatePages.kt '51s#AristotleTextStyles.pcName#MaterialTheme.typography.headlineSmall /*M128*/#'
