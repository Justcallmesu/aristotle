#!/usr/bin/env bash
# Multi-PC wave 1 (MP1 + MP2): full PM gate, then mutants M11-M14. Run with plain bash.
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
cd "$R"
mkdir -p docs/multi-pc/runs/wave1/pm-gate
echo "== gate (server + android + scripts)"
bash docs/v1-tickets/gates.sh docs/multi-pc/runs/wave1/pm-gate; echo "gate exit $?"

S=server/internal/httpapi/pcname.go
cd "$R/server"
echo "== M11 CleanPCName keeps format chars (bidi)"
bash "$M" "$R/$S" '29s#unicode.In(r, unicode.Cc, unicode.Cf)#unicode.In(r, unicode.Cc)#' 'unicode.In(r, unicode.Cc) {' go test -count=1 -run 'TestCleanPCName' ./internal/httpapi/; echo "M11 exit $?"
echo "== M12 empty name still sends pc"
bash "$M" "$R/$S" '18s#if name == "" {#if name == "_M12" {#' '"_M12"' go test -count=1 -run 'TestMeOmitsPCWhenNameEmpty|TestPairReplyOmitsPCWhenNameEmpty' ./internal/httpapi/; echo "M12 exit $?"

C=android/app/src/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt
cd "$R/android"
echo "== M13 save collision with another pin not refused"
bash "$M" "$R/$C" '107s#!samePin(held, credentials.fingerprint)) return@locked false#!samePin(held, credentials.fingerprint) \&\& false) return@locked false#' '&& false) return@locked false' ./gradlew --no-daemon testDebugUnitTest --tests '*CredentialStorePcListTest'; echo "M13 exit $?"
echo "== M14 candidates oldest-used first"
bash "$M" "$R/$C" 's#compareByDescending<String> { lastUsed(it, keys)#compareBy<String> { lastUsed(it, keys)#' 'compareBy<String> { lastUsed' ./gradlew --no-daemon testDebugUnitTest --tests '*CredentialStorePcListTest'; echo "M14 exit $?"
grep -o 'testcase name="[^"]*"[^>]*>\s*<failure' app/build/test-results/testDebugUnitTest/TEST-*CredentialStorePcListTest.xml | cut -c1-120
cd "$R"
echo "== restore check"
grep -c 'compareByDescending<String> { lastUsed' "$C"; grep -c 'unicode.Cc, unicode.Cf' "$S"; git status --short
