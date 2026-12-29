set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2b3/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui
echo "== M25 secret prompt window no longer secure (Q51)"
timeout 900 bash "$M" "$D/components/FloatingSheet.kt" 's#securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit#securePolicy = SecureFlagPolicy.Inherit /*M25*/#' 'M25' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*PromptSheetWindowTest' --tests '*FloatingSheet*'
echo "marker left: $(grep -c M25 $D/components/FloatingSheet.kt)"
echo "== M26 margin tap ignores dismissOnOutsideTap"
timeout 900 bash "$M" "$D/components/FloatingSheet.kt" 's#if (dismissOnOutsideTap) detectTapGestures { hideThenDismiss() }#detectTapGestures { hideThenDismiss() } /*M26*/#' 'M26' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*FloatingSheet*'
echo "marker left: $(grep -c M26 $D/components/FloatingSheet.kt)"
echo "== M27 light loss back to the old red (Q91-a)"
timeout 900 bash "$M" "$D/theme/StockColors.kt" 's#loss = Color(0xFFAF271D),#loss = Color(0xFFB0281E), /*M27*/#' 'M27' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*StockContrastTest'
echo "marker left: $(grep -c M27 $D/theme/StockColors.kt)"
echo "== M28 holding preview back on onBlock (Q91)"
timeout 900 bash "$M" "$D/stocks/StocksSheets.kt" 's#color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()#color = AristotleSurfaces.onBlock, modifier = Modifier.fillMaxWidth() /*M28*/#' 'M28' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*StockContrastTest'
echo "marker left: $(grep -c M28 $D/stocks/StocksSheets.kt)"
