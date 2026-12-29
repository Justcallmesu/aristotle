set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2d/gate3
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
echo "== M60"
timeout 900 bash "$M" $D/StocksHome.kt '334s#Block(modifier = Modifier.fillMaxWidth()) {#Column(modifier = Modifier.fillMaxWidth()) { /*M60*/#' M60 ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M60 $D/StocksHome.kt)"
