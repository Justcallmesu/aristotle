set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/TB1/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatMarkdown.kt
echo "== M19 first column no longer pinned"
timeout 900 bash "$M" "$F" 's#val shift = if (table.scrolls) scroll.value else 0#val shift = 0 /*M19*/#' 'M19' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*ChatTableUiTest'
echo "marker left: $(grep -c M19 $F)"
echo "== M20 rows not equal height (per-cell height)"
timeout 900 bash "$M" "$F" 's#cell.measure(Constraints.fixed(widths\[i % columns\], heights\[i / columns\]))#cell.measure(Constraints(minWidth = widths[i % columns], maxWidth = widths[i % columns])) /*M20*/#' 'M20' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*ChatTableUiTest'
echo "marker left: $(grep -c M20 $F)"
