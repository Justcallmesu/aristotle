set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2g1/gate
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
run M136 CronScreen.kt '115s#state.online && !state.unscoped#!state.unscoped /*M136*/#'
run M137 CronScreen.kt '163s#onToggle = { vm.toggle(job.id) }#onToggle = {} /*M137*/#'
run M138 CronScreen.kt '278s#enabled = state.online && !state.unscoped#enabled = !state.unscoped /*M138*/#'
run M139 CronScreen.kt '116s#onClick = viewModel::newJob#onClick = {} /*M139*/#'
