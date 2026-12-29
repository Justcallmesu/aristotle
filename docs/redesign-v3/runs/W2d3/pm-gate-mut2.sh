set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2d3/gate2
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks
T="--tests *Stock* --tests *Verdict* --tests *Track*"
run() {
  echo "== $1"
  timeout 900 bash "$M" "$D/$2" "$3" "$1" ./gradlew --no-daemon --offline testDebugUnitTest $T
  echo "marker left: $(grep -c "$1" "$D/$2")"
}
run M72 AnalysisSection.kt '173s#Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }#Modifier.fillMaxWidth() /*M72*/#'
run M73 TrackParts.kt '182s#BlockSlot { RowGroup(#androidx.compose.foundation.layout.Column { /*M73*/ RowGroup(#'
run M75 AnalysisSection.kt '99s#if (!showCard)#if (true /*M75*/)#'
run M76 AnalysisSection.kt '137s#enabled = reachable \&\& !starting,#enabled = reachable /*M76*/,#'
run M77 AnalysisSection.kt '123s#BlockSlot { RowGroup(#Column { /*M77*/ RowGroup(#'
