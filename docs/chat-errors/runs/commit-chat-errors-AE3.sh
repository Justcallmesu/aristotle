#!/usr/bin/env bash
# Commit AE3 only (AE2d stays uncommitted for its fix round). Never git add -A.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
J=android/app/src/main/java/io/github/justcallmesu/aristotle
T=android/app/src/test/java/io/github/justcallmesu/aristotle
FILES=(
  $J/ui/components/ErrorPage.kt $J/ui/components/LinkPath.kt $J/ui/components/LinkTiles.kt $J/ui/components/RetryCue.kt
  $J/ui/sessions/ConnectionPage.kt $J/ui/chat/ChatScreen.kt $J/ui/chat/LoadFailedCopy.kt $J/ui/chat/BusyRetry.kt
  android/app/src/main/res/values/strings.xml android/app/src/main/res/values-in/strings.xml
  $T/ui/components/ErrorPageTest.kt $T/ui/sessions/ConnectionPageSpecTest.kt $T/ui/chat/LoadFailedCopyTest.kt $T/ui/chat/ChatBusyRetryTest.kt
  docs/design.md
  docs/chat-errors/runs/AE3/build-brief.md docs/chat-errors/runs/AE3/build-report.md docs/chat-errors/runs/AE3/review-brief.md
  docs/chat-errors/runs/AE3/review-report.md docs/chat-errors/runs/AE3/pm-gate-mut-chat-errors-AE3.sh docs/chat-errors/runs/AE3/pm-gate-mut.out
  docs/chat-errors/runs/AE3/premut-sha.txt
  docs/chat-errors/spec.md docs/chat-errors/tickets.md
)
git add -- "${FILES[@]}"
if git diff --cached --name-only | grep -qE 'SessionWatcher|data/chat/ChatFeed|runs/AE2d'; then echo "AE2d path staged: abort"; exit 1; fi
git diff --cached --stat | tail -3
git commit -q -m "android chat-errors AE3: every error page in design B 'Link path' (Q145): LinkPath strip (Phone/Server/Hermes, in a chat Phone/Hermes/Chat; failing/busy/not-reached tiles with icon + word, one spoken node, stacked above font 1.15), one shared ErrorPage layout for the 4 list pages and the 4 chat causes, busy countdown + tertiary bar (P1), 4503 static 10 s line (P4), 'chat' in EN/ID (Q146, AED3), countdown ticks only when the page shows (AED2); design.md §5 Error pages + §7 exception. PM gate GREEN (1549), M8 KILLED; review PASS (5 minor -> AE3b)"
git push -q origin master
git log --oneline -2
git status --short | grep -v 'gate-self/\|pm-gate/'
