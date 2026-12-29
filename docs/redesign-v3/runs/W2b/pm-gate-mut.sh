set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2b/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingSheet.kt
echo "== M24 margin tap dismisses without the hide animation"
timeout 900 bash "$M" "$F" 's#scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) dismiss() }#dismiss() /*M24*/#' 'M24' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingSheet*'
echo "marker left: $(grep -c M24 $F)"
echo "== M25 secret prompt window no longer secure (Q51)"
timeout 900 bash "$M" "$F" 's#securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit#securePolicy = SecureFlagPolicy.Inherit /*M25*/#' 'M25' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*Sheet*' --tests '*Prompt*' --tests '*Secure*'
echo "marker left: $(grep -c M25 $F)"
