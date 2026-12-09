set -u
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
cd /home/justcallmesu/project/personal/Aristotle/android
Q=app/src/main/java/io/github/justcallmesu/aristotle/ui/components/SquareIconButton.kt
B=app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/HomeBar.kt
echo "== M6 disabled ghost turns grey again (MAJOR-1)"
timeout 600 bash "$M" "$Q" 's#SquareColors(Color.Transparent, scheme.onSurfaceVariant, Color.Transparent, disabledContent)#SquareColors(Color.Transparent, scheme.onSurfaceVariant, disabledContainer /*M6*/, disabledContent)#' 'M6' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*V3ComponentsTest' --tests '*ComposerButtonsAndModelLineTest'
echo "== M7 Stocks bar loses Holdings (P15)"
timeout 600 bash "$M" "$B" 's#        add(BarSlot.Holdings)#        Unit /*M7*/#' 'M7' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*HomeBarActionsTest'
grep -c 'M6\|M7' "$Q" "$B"
