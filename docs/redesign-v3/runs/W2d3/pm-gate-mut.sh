set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2d3/gate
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
run M69 AnalysisSection.kt '118s#BlockSlot { RowGroup(#Column { /*M69*/ RowGroup(#'
run M70 AnalysisSection.kt '251s#verdictColor(model.verdict?.tone, muted)#verdictColor(model.verdict?.tone, true) /*M70*/#'
run M71 AnalysisSection.kt '291s#FilledTonalButton(onClick = it,#FilledTonalButton(onClick = {} /*M71*/,#'
run M72 AnalysisSection.kt '168s#Modifier.semantics { liveRegion = LiveRegionMode.Polite }#Modifier /*M72*/#'
run M73 TrackParts.kt '181s#BlockSlot { RowGroup(#Column { /*M73*/ RowGroup(#'
run M74 TrackParts.kt '175s#TextButton(onClick = onToggle,#TextButton(onClick = {} /*M74*/,#'
