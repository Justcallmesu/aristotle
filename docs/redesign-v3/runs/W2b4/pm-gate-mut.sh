set -u
cd /home/justcallmesu/project/personal/Aristotle
G=docs/redesign-v3/runs/W2b4/gate
mkdir -p $G
cd android
./gradlew --no-daemon --offline cleanTestDebugUnitTest > ../$G/clean.out 2>&1
cd ..
GATE_ONLY=android bash docs/v1-tickets/gates.sh $G > $G/gate.out 2>&1
tail -3 $G/gate.out
cd android
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
D=app/src/main/java/io/github/justcallmesu/aristotle/ui
T="--tests *FloatingSheet* --tests *FloatingDialog* --tests *PromptSheetWindowTest --tests *SelectTextWindowTest"
echo "== M32 policy ignores the app lock"
timeout 900 bash "$M" "$D/components/AppLockSecure.kt" 's#if (secure || lockOn) SecureFlagPolicy.SecureOn#if (secure) SecureFlagPolicy.SecureOn /*M32*/#' 'M32' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M32 $D/components/AppLockSecure.kt)"
echo "== M33 policy ignores the secret flag (Q51)"
timeout 900 bash "$M" "$D/components/AppLockSecure.kt" 's#if (secure || lockOn) SecureFlagPolicy.SecureOn#if (lockOn) SecureFlagPolicy.SecureOn /*M33*/#' 'M33' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M33 $D/components/AppLockSecure.kt)"
echo "== M34 dialog ignores the lock"
timeout 900 bash "$M" "$D/components/FloatingDialog.kt" 's#securePolicy = secureFlagPolicy(secure = false, lockOn = LocalAppLockOn.current),#securePolicy = secureFlagPolicy(secure = false, lockOn = false), /*M34*/#' 'M34' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M34 $D/components/FloatingDialog.kt)"
echo "== M35 Select text ignores the lock"
timeout 900 bash "$M" "$D/chat/MessageActions.kt" 's#securePolicy = secureFlagPolicy(secure = false, lockOn = LocalAppLockOn.current),#securePolicy = secureFlagPolicy(secure = false, lockOn = false), /*M35*/#' 'M35' ./gradlew --no-daemon --offline testDebugUnitTest $T
echo "marker left: $(grep -c M35 $D/chat/MessageActions.kt)"
