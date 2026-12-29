set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2d/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *Stock* --tests *Screener* --tests *Brief* --tests *Alert*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$2")"
}
run M54 $D/StocksHome.kt '313s#quote?.let { Sparkline(it.spark, it.prevClose, change.direction, muted) }#/*M54*/#'
run M55 $D/StocksHome.kt '378s#Block(modifier = Modifier.fillMaxWidth()) {#Column(modifier = Modifier.fillMaxWidth()) { /*M55*/#'
run M56 $D/StocksHome.kt '400s#Icon(painter = painterResource(R.drawable.ic_chevron_right)#Icon(painter = painterResource(R.drawable.ic_notifications) /*M56*/#'
run M57 $D/StocksHome.kt '321s#ChangeText(change, muted = muted)#ChangeText(change, muted = true /*M57*/)#'
run M58 $D/ScreenerParts.kt '221s#Block(modifier = Modifier.fillMaxWidth()) {#Column(modifier = Modifier.fillMaxWidth()) { /*M58*/#'
