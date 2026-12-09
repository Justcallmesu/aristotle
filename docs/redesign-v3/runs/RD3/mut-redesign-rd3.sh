set -u
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
cd /home/justcallmesu/project/personal/Aristotle/android
F=app/src/main/java/io/github/justcallmesu/aristotle/ui/theme/Surfaces.kt
echo "== M1 dark block surface -> surfaceContainerLow"
timeout 600 bash "$M" "$F" '16s#BlockSurfaces(scheme.surfaceContainerHigh, #BlockSurfaces(scheme.surfaceContainerLow /*M1*/, #' 'M1' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*V3ThemeTokensTest'
echo "== M2 FloatingBar mode role Tab -> Button"
F2=app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingBar.kt
timeout 600 bash "$M" "$F2" '69s#role = Role.Tab,#role = Role.Button /*M2*/,#' 'M2' ./gradlew --no-daemon --offline testDebugUnitTest --tests '*V3ComponentsTest'
grep -c 'M1\|M2' "$F" "$F2"
