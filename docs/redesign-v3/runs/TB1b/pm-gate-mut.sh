set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/TB1b/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui/chat
T='*ChatTableUiTest'
L='*ChatLayoutTextTest'
echo "== M21 scrolling columns not capped to the visible room"
timeout 900 bash "$M" "$D/ChatText.kt" 's#clamped.drop(1).map { it.coerceAtMost(beside) }#clamped.drop(1) /*M21*/#' 'M21' ./gradlew --no-daemon --offline testDebugUnitTest --tests "$L" --tests "$T"
echo "marker left: $(grep -c M21 $D/ChatText.kt)"
echo "== M22 no tap sink on the fixed column"
timeout 900 bash "$M" "$D/ChatMarkdown.kt" 's#\.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }#/*M22*/#' 'M22' ./gradlew --no-daemon --offline testDebugUnitTest --tests "$T"
echo "marker left: $(grep -c M22 $D/ChatMarkdown.kt)"
echo "== M23 RTL not mirrored"
timeout 900 bash "$M" "$D/ChatMarkdown.kt" 's#if (column == 0) placeable.placeRelative(shift, y, zIndex = 1f) else placeable.placeRelative(x, y)#if (column == 0) placeable.place(shift, y, zIndex = 1f) else placeable.place(x, y) /*M23*/#' 'M23' ./gradlew --no-daemon --offline testDebugUnitTest --tests "$T"
echo "marker left: $(grep -c M23 $D/ChatMarkdown.kt)"
