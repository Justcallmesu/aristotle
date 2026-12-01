#!/usr/bin/env bash
# Commit AE2d+AE2e and AE3b as two commits (never git add -A), then push.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
J=android/app/src/main/java/io/github/justcallmesu/aristotle
T=android/app/src/test/java/io/github/justcallmesu/aristotle
runfiles() { find "$1" -type f ! -path '*/pm-gate/*' ! -path '*/gate-self/*'; }

DATA=( $J/data/SessionWatcher.kt $J/data/chat/ChatFeed.kt $T/data/SessionWatcherTest.kt $T/data/chat/ChatFeedTest.kt $T/data/chat/ChatWatcherRaceTest.kt )
UI=( $J/ui/components/LinkPath.kt $J/ui/components/ErrorPage.kt $J/ui/components/RetryCue.kt $J/ui/chat/ChatScreen.kt
     $J/ui/sessions/ConnectionPage.kt android/app/src/main/res/values-in/strings.xml $T/ui/components/ErrorPageTest.kt docs/design.md )

echo "== list check"
git status --porcelain --untracked-files=all -- android docs/design.md | awk '{print $2}' | sort > /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-status2.txt
printf '%s\n' "${DATA[@]}" "${UI[@]}" | sort > /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-list2.txt
d=$(comm -3 /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-status2.txt /home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae-list2.txt)
if [ -n "$d" ]; then echo "MISMATCH:"; echo "$d"; exit 1; fi

mapfile -t R1 < <(runfiles docs/chat-errors/runs/AE2d; runfiles docs/chat-errors/runs/AE2e)
git add -- "${DATA[@]}" "${R1[@]}"
if git diff --cached --name-only | grep -qE 'ui/|values|design.md|runs/AE3'; then echo "UI path staged in data commit: abort"; exit 1; fi
git commit -q -m "android chat-errors AE2d + AE2e: a chat's sudo/secret prompts and their notifications survive the watcher/chat resume race in both orders (Hermes answers a socket's resumes in arrival order, tui_gateway/ws.py:583-594): the watcher keeps a claim behind a confirmed subscription, the chat re-takes the claim before recording its subscription, the shortcut keeps its own fresh claim. ChatWatcherRaceTest (real SessionWatcher + ChatFeed). PM gate GREEN, race test 0/20, M7/M9 KILLED; reviews: AE2d changes-required -> AE2e approve"

mapfile -t R2 < <(runfiles docs/chat-errors/runs/AE3b)
git add -- "${UI[@]}" "${R2[@]}" docs/chat-errors/tickets.md docs/chat-errors/runs/commit-chat-errors-AE2.sh docs/chat-errors/runs/commit-chat-errors-AE3.sh docs/chat-errors/runs/commit-chat-errors-AE2d-AE3b.sh
if git diff --cached --name-only | grep -qE 'data/SessionWatcher|data/chat/ChatFeed'; then echo "data path staged in UI commit: abort"; exit 1; fi
git commit -q -m "android chat-errors AE3b: error-page polish per the AE3 review: strip stacks on phone font scale x app text size, board spacing (28/28/12/16/16), status word at the tile bottom, bodyLarge paragraph (design.md §5), bar without end dot, clock icon on the retry line, remembered page copy, ID 'Segera mencoba lagi'. PM gate GREEN, M10 KILLED; review PASS (3 NIT -> AED10)"
git push -q origin master
git log --oneline -4
git status --short | grep -v 'gate-self/\|pm-gate/' || true
