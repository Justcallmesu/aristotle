set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2d3/gate3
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
echo "== M73"
timeout 900 bash "$M" "$D/TrackParts.kt" '182s#BlockSlot { RowGroup(#androidx.compose.foundation.layout.Column { /*M73*/ RowGroup(#' M73 ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M73 "$D/TrackParts.kt")"
