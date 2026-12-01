#!/usr/bin/env bash
# Commit chat-errors AE1 + AE2/AE2b/AE2c (PROJECT.md grant: per-ticket paths, never git add -A), then push.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
A=android/app/src
J=$A/main/java/io/github/justcallmesu/aristotle
T=$A/test/java/io/github/justcallmesu/aristotle

ANDROID_FILES=(
  $J/data/ResumedSessions.kt $J/data/chat/ChatFeed.kt $J/data/chat/ChatLoadProblem.kt
  $J/ui/chat/BusyRetry.kt $J/ui/chat/ChatScreen.kt $J/ui/chat/ChatViewModel.kt $J/ui/chat/LoadFailedCopy.kt
  $A/main/res/values/strings.xml $A/main/res/values-in/strings.xml
  $T/data/ResumedSessionsTest.kt $T/data/chat/ChatFeedTest.kt $T/data/chat/ChatLoadProblemTest.kt
  $T/ui/chat/ChatBusyRetryTest.kt $T/ui/chat/ChatViewModelBusyRetryTest.kt $T/ui/chat/LoadFailedCopyTest.kt
  $T/ui/chat/ChatTextTest.kt $T/ui/chat/StatusStackLogicTest.kt
)
RUN_FILES=()
for d in AE2 AE2b AE2c; do
  while IFS= read -r f; do RUN_FILES+=("$f"); done < <(find docs/chat-errors/runs/$d -type f ! -path '*/pm-gate/*' ! -path '*/gate-self/*')
done

echo "== list check: android changes not in the list"
git status --porcelain --untracked-files=all -- android | awk '{print $2}' | sort > /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-status.txt || true
printf '%s\n' "${ANDROID_FILES[@]}" | sort > /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-list.txt
comm -3 /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-status.txt /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-list.txt
if [ -n "$(comm -3 /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-status.txt /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-list.txt)" ]; then echo "MISMATCH: abort"; exit 1; fi

echo "== commit 1: android"
git add -- "${ANDROID_FILES[@]}" "${RUN_FILES[@]}"
if git diff --cached --name-only | grep -qvE '^(android/|docs/chat-errors/runs/AE2)'; then echo "foreign path staged: abort"; git diff --cached --name-only; exit 1; fi
git commit -q -F - <<'MSG'
android chat-errors AE2 + AE2b + AE2c: chat load failure keeps Hermes' reason (ChatLoadProblem: busy elsewhere / not found / profile unavailable / unknown) with plain EN/ID copy and the raw code as details (Q140); a chat busy in another Hermes runtime (4001 runtime_coordination_required) retries itself every 15 s while visible and online, holding "15 s" while an attempt is out (Q143, P1); a chat counts as live only once Hermes confirmed its subscription on this socket (removes the "live without resume" class: cancel, Retry race, timeout, watcher in flight), restart joins the cancelled load, any failed resume releases its own claim (Q147). PM gate GREEN (1529), mutants M1-M6 KILLED, race probe 0/400 (was 74/400); reviews: AE2 + AE2b changes-required -> fixed; AE2c approved-with-findings (AE2d next)
MSG
git log -1 --format='%h %s' | cut -c1-120

echo "== commit 2: docs (board, spec, design options AE1)"
git add -- docs/chat-errors/spec.md docs/chat-errors/tickets.md docs/chat-errors/decisions.md docs/chat-errors/runs/AE1 docs/design/chat-errors docs/desktop/decisions.md
if git diff --cached --name-only | grep -q '^android/'; then echo "android staged in docs commit: abort"; exit 1; fi
git commit -q -m "chat-errors board: spec Q140-Q147 + P1, AE1 error-page options board (user picked B, Q145), 2.3.0 waits for chat-errors (desktop decisions)"
git log -1 --format='%h %s' | cut -c1-120

echo "== push"
git push -q origin master
git status --short
git log --oneline -3
