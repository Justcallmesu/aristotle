#!/usr/bin/env bash
# MP1f + MP2f: final-tree PM gate, mutants M15-M16, then (only if all green) two commits + push.
set -u
R=/home/justcallmesu/project/personal/Aristotle
M=/home/justcallmesu/project/personal/pm-orchestrator-skills/orchestrator/thin-orchestrator/scripts/mutate.sh
cd "$R"
mkdir -p docs/multi-pc/runs/wave1/pm-gate2
bash docs/v1-tickets/gates.sh docs/multi-pc/runs/wave1/pm-gate2; g=$?; echo "gate exit $g"

cd "$R/server"
echo "== M15 Zl/Zp kept"
bash "$M" "$R/server/internal/httpapi/pcname.go" '29s#unicode.Cf, unicode.Zl, unicode.Zp)#unicode.Cf)#' 'unicode.In(r, unicode.Cc, unicode.Cf) {' go test -count=1 -run 'TestCleanPCName' ./internal/httpapi/; m15=$?; echo "M15 exit $m15"

cd "$R/android"
echo "== M16 collision check skipped on replace"
bash "$M" "$R/android/app/src/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt" '105s#if (replacing == null || credentials.pcId != replacing) {#if (replacing == null) {#' 'if (replacing == null) {' ./gradlew --no-daemon testDebugUnitTest --tests '*CredentialStorePcListTest'; m16=$?; echo "M16 exit $m16"
grep -l '<failure' app/build/test-results/testDebugUnitTest/TEST-*CredentialStorePcListTest.xml && grep -o 'testcase name="[^"]*"' app/build/test-results/testDebugUnitTest/TEST-*CredentialStorePcListTest.xml | wc -l

cd "$R"
if [ "$g" != 0 ] || [ "$m15" != 0 ] || [ "$m16" != 0 ]; then echo "NOT COMMITTING"; exit 1; fi

A=android/app/src
SRV=( server/internal/app/serve.go server/internal/app/pcname_test.go server/internal/httpapi/auth.go server/internal/httpapi/httpapi.go
      server/internal/httpapi/pair.go server/internal/httpapi/pcname.go server/internal/httpapi/pcname_test.go docs/protocol.md CHANGELOG.md docs/multi-pc/runs/MP1 )
AND=( $A/main/java/io/github/justcallmesu/aristotle/data/CredentialCodec.kt $A/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt
      $A/main/java/io/github/justcallmesu/aristotle/data/StoredPc.kt $A/test/java/io/github/justcallmesu/aristotle/data/PcRecordsOrderTest.kt
      $A/test/java/io/github/justcallmesu/aristotle/data/CredentialStorePcListTest.kt docs/multi-pc/runs/MP2 )
git add -- "${SRV[@]}"
if git diff --cached --name-only | grep -q '^android/'; then echo "android staged in server commit"; exit 1; fi
git commit -q -m "server multi-pc MP1 + MP1f: optional pc.name (short host name, cleaned: Cc/Cf/Zl/Zp dropped, 64-byte cap, omitted when empty) in GET /v1/me and the POST /v1/pair 201 reply; additive, no protocol bump; old phones ignore unknown keys (HermesJson ignoreUnknownKeys, also at v2.3.0). PM gate GREEN, M11/M12/M15 KILLED; review APPROVE"
git add -- "${AND[@]}"
if git diff --cached --name-only | grep -q '^server/'; then echo "server staged in android commit"; exit 1; fi
git commit -q -m "android multi-pc MP2 + MP2f: credential store PC list (pcs from clear text, no Keystore), activate (decode first; Unavailable keeps the current PC; Unreadable removes only that entry), remove (pointer to the most recently used readable PC, also when its Keystore is busy), used.<pcId> last-used keys in the same single commit, id-collision refusal (also on re-pair), empty-pointer fallback. PM gate GREEN, M13/M14/M16 KILLED; deep review APPROVE"
git add -- docs/design.md docs/design/multi-pc docs/multi-pc
git commit -q -m "multi-pc design: user picked option A + defaults (Q161-Q164), binding docs/design.md §5, PM P10-P13; board, run docs, deferred MPD1-MPD4"
git push -q origin master
git log --oneline -4
git status --short
