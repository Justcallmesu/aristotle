set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2g1/gate2
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/cron
T="--tests *Cron*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M140 CronScreen.kt '176s#.heightIn(min = Sizes.sessionRowHeight)#/*M140*/#'
run M141 CronScreen.kt '351s#.heightIn(min = Sizes.listRowHeight)#/*M141*/#'
run M142 CronScreen.kt '182s#contentDescription = active#contentDescription = "x" /*M142*/#'
run M143 CronScreen.kt '234s#twoLine = true,#twoLine = false, /*M143*/#'
